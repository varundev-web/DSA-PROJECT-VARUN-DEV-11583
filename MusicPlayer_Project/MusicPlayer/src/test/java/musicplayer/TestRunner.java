package musicplayer;

import musicplayer.ds.ArrayStack;
import musicplayer.ds.BinarySearchTree;
import musicplayer.ds.CircularLinkedList;
import musicplayer.ds.DoublyLinkedList;
import musicplayer.model.Song;
import musicplayer.service.MusicApp;
import musicplayer.service.MusicLibrary;
import musicplayer.service.MusicPlayerException;
import musicplayer.service.Player;
import musicplayer.service.Playlist;
import musicplayer.storage.CsvStore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EmptyStackException;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Dependency-free tests:  javac ... && java -cp out musicplayer.TestRunner */
public class TestRunner {
    private static int passed, failed;

    public static void main(String[] args) {
        run("BST insert / find / duplicate", TestRunner::bstBasics);
        run("BST remove: leaf, one child, two children, root", TestRunner::bstRemove);
        run("BST in-order sorted + range query", TestRunner::bstRange);
        run("BST rebalance cuts height of a degenerate tree", TestRunner::bstRebalance);
        run("doubly linked list insert / remove / nodeAt both ends", TestRunner::dllBasics);
        run("doubly linked list move and reverse keep links valid", TestRunner::dllMoveReverse);
        run("circular list wraps and rotateTo", TestRunner::circular);
        run("stack is LIFO, grows, throws when empty", TestRunner::stack);
        run("library prefix search and artist search", TestRunner::librarySearch);
        run("library validation and duplicates", TestRunner::libraryValidation);
        run("library stays fast on sorted input (auto-rebalance)", TestRunner::librarySortedInput);
        run("playlist undo: add / remove / move / reverse", TestRunner::playlistUndo);
        run("player: linear play ends, next/previous with history", TestRunner::playerLinear);
        run("player: repeat all wraps via circular list", TestRunner::playerRepeatAll);
        run("player: repeat one and time-based auto advance", TestRunner::playerRepeatOneTick);
        run("player: shuffle visits every song once per lap", TestRunner::playerShuffle);
        run("deleting a song cleans playlists and player", TestRunner::deleteCascade);
        run("CSV save/load round trip", TestRunner::persistence);
        System.out.printf("%n%d passed, %d failed%n", passed, failed);
        if (failed > 0) System.exit(1);
    }

    // ---------------------------------------------------------------- data structures

    static void bstBasics() {
        BinarySearchTree<Integer> t = new BinarySearchTree<>(Comparator.naturalOrder());
        for (int x : new int[]{50, 30, 70, 20, 40, 60, 80}) check(t.insert(x), "insert " + x);
        check(!t.insert(40) && t.size() == 7, "duplicate rejected");
        check(t.find(60) == 60 && t.find(65) == null, "find");
        check(t.min() == 20 && t.max() == 80, "min/max");
        check(t.height() == 3, "height " + t.height());
    }

    static void bstRemove() {
        BinarySearchTree<Integer> t = new BinarySearchTree<>(Comparator.naturalOrder());
        for (int x : new int[]{50, 30, 70, 20, 40, 60, 80, 65}) t.insert(x);
        check(t.remove(20), "leaf");
        check(t.remove(60), "one child (65)");
        check(t.remove(30), "node whose remaining child is 40");
        check(t.remove(50), "root with two children");
        check(!t.remove(999), "absent");
        check(t.inOrder().equals(List.of(40, 65, 70, 80)), "left " + t.inOrder());
        check(t.size() == 4, "size");
        while (!t.isEmpty()) t.remove(t.min());
        check(t.inOrder().isEmpty() && t.height() == 0, "emptied");
    }

    static void bstRange() {
        BinarySearchTree<Integer> t = new BinarySearchTree<>(Comparator.naturalOrder());
        Random r = new Random(1);
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < 500; i++) { int v = r.nextInt(10000); if (t.insert(v)) all.add(v); }
        java.util.Collections.sort(all);
        check(t.inOrder().equals(all), "in-order sorted");
        List<Integer> expect = new ArrayList<>();
        for (int v : all) if (v >= 2500 && v <= 7500) expect.add(v);
        check(t.range(2500, 7500).equals(expect), "range matches brute force");
        check(t.range(20000, 30000).isEmpty() && t.range(-5, -1).isEmpty(), "empty ranges");
    }

    static void bstRebalance() {
        BinarySearchTree<Integer> t = new BinarySearchTree<>(Comparator.naturalOrder());
        for (int i = 0; i < 1000; i++) t.insert(i);
        check(t.height() == 1000, "degenerate chain");
        t.rebalance();
        check(t.height() <= 10, "balanced height " + t.height());
        check(t.size() == 1000 && t.find(777) == 777, "contents preserved");
    }

    static void dllBasics() {
        DoublyLinkedList<Integer> l = new DoublyLinkedList<>();
        l.addLast(2); l.addFirst(1); l.addLast(4); l.insertAt(2, 3);
        check(l.toList().equals(List.of(1, 2, 3, 4)), "build " + l.toList());
        check(l.nodeAt(3).getData() == 4 && l.nodeAt(0).getData() == 1, "nodeAt both ends");
        check(l.removeAt(0) == 1 && l.removeAt(2) == 4 && l.removeAt(0) == 2, "remove head, tail, middle");
        check(l.size() == 1 && l.head() == l.tail(), "single node");
        l.removeAt(0);
        check(l.isEmpty() && l.head() == null && l.tail() == null, "empty");
        try { l.removeAt(0); throw new AssertionError("should fail"); } catch (IndexOutOfBoundsException expected) { }
        check(l.indexOf(x -> x == 9) == -1, "indexOf missing");
    }

    static void dllMoveReverse() {
        DoublyLinkedList<Integer> l = new DoublyLinkedList<>();
        for (int i = 1; i <= 5; i++) l.addLast(i);
        l.move(4, 0);
        check(l.toList().equals(List.of(5, 1, 2, 3, 4)), "move to front " + l.toList());
        l.move(0, 4);
        check(l.toList().equals(List.of(1, 2, 3, 4, 5)), "move back");
        l.reverse();
        check(l.toList().equals(List.of(5, 4, 3, 2, 1)), "reverse");
        List<Integer> backwards = new ArrayList<>();
        for (var n = l.tail(); n != null; n = n.getPrev()) backwards.add(n.getData());
        check(backwards.equals(List.of(1, 2, 3, 4, 5)), "prev links valid after reverse " + backwards);
    }

    static void circular() {
        CircularLinkedList<String> c = new CircularLinkedList<>();
        for (String s : new String[]{"a", "b", "c"}) c.add(s);
        check(c.current().equals("a"), "starts at first");
        check(c.advance().equals("b") && c.advance().equals("c") && c.advance().equals("a"), "wraps");
        check(c.rotateTo(x -> x.equals("c")) && c.current().equals("c"), "rotateTo");
        check(c.toList().equals(List.of("c", "a", "b")), "lap from cursor " + c.toList());
        check(!c.rotateTo(x -> x.equals("zzz")), "no match");
        check(new CircularLinkedList<String>().current() == null, "empty ring");
    }

    static void stack() {
        ArrayStack<Integer> s = new ArrayStack<>();
        for (int i = 0; i < 100; i++) s.push(i);
        check(s.size() == 100 && s.peek() == 99, "grows");
        check(s.topFirst(3).equals(List.of(99, 98, 97)), "topFirst");
        for (int i = 99; i >= 0; i--) check(s.pop() == i, "LIFO " + i);
        try { s.pop(); throw new AssertionError("should throw"); } catch (EmptyStackException expected) { }
    }

    // ---------------------------------------------------------------- library / playlist / player

    static MusicLibrary sampleLibrary() {
        MusicLibrary l = new MusicLibrary();
        l.addSong("Midnight Rain", "Aria Vale", "A", 200, "Pop", 2021);
        l.addSong("Mirage", "Kairo", "B", 180, "Electronic", 2020);
        l.addSong("Mountain Echo", "The Northern Lights", "C", 240, "Rock", 2019);
        l.addSong("Golden Hour", "Aria Vale", "A", 210, "Pop", 2022);
        l.addSong("Slow River", "June Harbor", "D", 220, "Folk", 2018);
        return l;
    }

    static void librarySearch() {
        MusicLibrary l = sampleLibrary();
        List<Song> mi = l.searchTitlePrefix("MI");
        check(mi.size() == 2 && mi.get(0).title().equals("Midnight Rain") && mi.get(1).title().equals("Mirage"), "prefix, case-insensitive, sorted");
        check(l.searchTitlePrefix("mo").size() == 1, "mo");
        check(l.searchTitlePrefix("zzz").isEmpty(), "no match");
        check(l.searchTitlePrefix("").size() == 5, "empty prefix = everything");
        List<Song> aria = l.songsByArtist("aria vale");
        check(aria.size() == 2 && aria.get(0).title().equals("Golden Hour"), "artist, ordered by title");
        check(l.songsByArtist("Nobody").isEmpty(), "unknown artist");
        check(l.allByTitle().get(0).title().equals("Golden Hour"), "A-Z");
    }

    static void libraryValidation() {
        MusicLibrary l = sampleLibrary();
        expectError(() -> l.addSong("", "X", "", 100, "", 2020), "Title");
        expectError(() -> l.addSong("T", "", "", 100, "", 2020), "Artist");
        expectError(() -> l.addSong("T", "X", "", 0, "", 2020), "Duration");
        expectError(() -> l.addSong("T", "X", "", 100, "", 1800), "Year");
        expectError(() -> l.addSong("mirage", "KAIRO", "", 100, "", 2020), "Already");
        expectError(() -> l.getSong("S9999"), "No song");
        check(l.addSong("Mirage", "Someone Else", "", 100, "", 2020).id().equals("S0006"), "same title, different artist is allowed");
    }

    static void librarySortedInput() {
        MusicLibrary l = new MusicLibrary();
        for (int i = 0; i < 2000; i++) l.addSong(String.format("Song %05d", i), "Artist", "", 100, "", 2020);
        check(l.treeHeight() < 60, "height " + l.treeHeight());
        check(l.searchTitlePrefix("Song 0019").size() == 10, "search still correct");
    }

    static void playlistUndo() {
        MusicLibrary lib = sampleLibrary();
        Playlist p = new Playlist("P");
        for (String id : new String[]{"S0001", "S0002", "S0003"}) p.add(lib.getSong(id));
        expectError(() -> p.add(lib.getSong("S0001")), "already");
        p.remove("S0002");
        p.move(1, 0);
        p.reverse();
        check(p.undo().startsWith("Undid reverse"), "undo reverse");
        check(ids(p).equals("S0003,S0001"), "after undo reverse " + ids(p));
        p.undo();
        check(ids(p).equals("S0001,S0003"), "after undo move " + ids(p));
        p.undo();
        check(ids(p).equals("S0001,S0002,S0003"), "after undo remove " + ids(p));
        p.undo();
        check(ids(p).equals("S0001,S0002"), "after undo add " + ids(p));
        p.undo(); p.undo();
        check(p.size() == 0 && !p.canUndo(), "all undone");
        expectError(p::undo, "Nothing to undo");
        expectError(() -> p.add(lib.getSong("S0001"), 5), "Position");
    }

    static Playlist three(MusicApp app) {
        for (String[] s : new String[][]{{"One", "30"}, {"Two", "40"}, {"Three", "50"}})
            app.library().addSong(s[0], "Artist", "", Integer.parseInt(s[1]), "", 2020);
        app.createPlaylist("Mix");
        for (String id : new String[]{"S0001", "S0002", "S0003"}) app.addToPlaylist("Mix", id, null);
        return app.playlist("Mix");
    }

    static void playerLinear() {
        MusicApp app = new MusicApp(new Player(new Random(1)));
        Player p = app.player();
        expectError(p::next, "Nothing is loaded");
        p.play(three(app));
        check(p.current().title().equals("One"), "starts at head");
        p.next(); p.next();
        check(p.current().title().equals("Three"), "advanced twice");
        check(p.next() == null && !p.isPlaying(), "ends after last song");
        p.resume();
        p.previous();
        check(p.current().title().equals("Three"), "restart current when far in / ended");
        p.tick(0);
        p.playSong("S0001");
        p.next();
        p.previous();
        check(p.current().title().equals("One"), "previous returns via history stack");
        p.tick(5);
        p.next();
        p.tick(10);
        p.previous();
        check(p.current().title().equals("Two") && p.elapsed() == 0, "after >3s previous restarts current");
        expectError(() -> p.playSong("S0099"), "not in the active");
    }

    static void playerRepeatAll() {
        MusicApp app = new MusicApp(new Player(new Random(1)));
        Player p = app.player();
        p.play(three(app));
        p.setRepeat(Player.RepeatMode.ALL);
        p.next(); p.next();
        check(p.current().title().equals("Three"), "at last");
        p.next();
        check(p.current().title().equals("One"), "wrapped to first");
        p.setRepeat(Player.RepeatMode.OFF);
        p.next(); p.next();
        check(p.next() == null, "repeat off stops again");
    }

    static void playerRepeatOneTick() {
        MusicApp app = new MusicApp(new Player(new Random(1)));
        Player p = app.player();
        p.play(three(app));
        p.tick(29);
        check(p.current().title().equals("One") && p.elapsed() == 29, "still first");
        p.tick(1);
        check(p.current().title().equals("Two") && p.elapsed() == 0, "auto-advanced exactly at end");
        p.tick(45);                                          // 40s song + 5s into the next
        check(p.current().title().equals("Three") && p.elapsed() == 5, "carries leftover time");
        p.pause();
        p.tick(1000);
        check(p.elapsed() == 5, "paused: no progress");
        p.resume();
        p.setRepeat(Player.RepeatMode.ONE);
        p.tick(500);
        check(p.current().title().equals("Three"), "repeat one keeps the song");
        p.setRepeat(Player.RepeatMode.OFF);
        p.tick(500);
        check(!p.isPlaying(), "ends at the end");
        expectError(() -> p.tick(-1), "Seconds");
    }

    static void playerShuffle() {
        MusicApp app = new MusicApp(new Player(new Random(42)));
        Player p = app.player();
        Playlist mix = three(app);
        for (int i = 4; i <= 8; i++) { app.library().addSong("Extra " + i, "Artist", "", 60, "", 2020); app.addToPlaylist("Mix", String.format("S%04d", i), null); }
        p.play(mix);
        p.setShuffle(true);
        for (int lap = 0; lap < 3; lap++) {
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < mix.size(); i++) { seen.add(p.current().id()); p.next(); }
            check(seen.size() == mix.size(), "lap " + lap + " saw " + seen.size() + " of " + mix.size());
        }
        p.setShuffle(false);
        p.setRepeat(Player.RepeatMode.OFF);
        check(p.nowPlaying().contains("shuffle=off"), "toggle off");
    }

    static void deleteCascade() {
        MusicApp app = new MusicApp(new Player(new Random(1)));
        Playlist mix = three(app);
        app.player().play(mix);
        app.player().next();                                   // playing Two
        app.deleteSong("S0002");
        check(!mix.contains("S0002") && mix.size() == 2, "removed from playlist");
        check(!mix.canUndo(), "undo history cleared");
        expectError(() -> app.library().getSong("S0002"), "No song");
        app.player().next();                                   // current song vanished; must not crash
        check(app.player().current() != null, "player survives deletion of the playing song");
        expectError(() -> app.createPlaylist("MIX"), "exists");
    }

    static void persistence() throws Exception {
        Path dir = Files.createTempDirectory("musicplayer-test");
        MusicApp a = new MusicApp(new Player(new Random(1)));
        Playlist mix = three(a);
        a.createPlaylist("Empty");
        CsvStore.save(a, dir);
        MusicApp b = new MusicApp(new Player(new Random(1)));
        CsvStore.load(b, dir);
        check(b.library().size() == 3 && b.playlists().size() == 2, "restored");
        check(ids(b.playlist("mix")).equals("S0001,S0002,S0003"), "order kept " + ids(b.playlist("mix")));
        check(b.playlist("Empty").size() == 0, "empty playlist");
        check(b.library().addSong("New", "Artist", "", 90, "", 2020).id().equals("S0004"), "id sequence continues");
        check(b.library().searchTitlePrefix("T").size() == 2, "indexes rebuilt");
    }

    // ---------------------------------------------------------------- helpers

    private static String ids(Playlist p) {
        List<String> out = new ArrayList<>();
        for (Song s : p.songs()) out.add(s.id());
        return String.join(",", out);
    }

    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    private static void expectError(Runnable r, String fragment) {
        try { r.run(); }
        catch (MusicPlayerException e) {
            if (e.getMessage().toLowerCase().contains(fragment.toLowerCase())) return;
            throw new AssertionError("wrong message: " + e.getMessage() + " (expected '" + fragment + "')");
        }
        throw new AssertionError("expected error containing '" + fragment + "'");
    }

    private interface Body { void run() throws Exception; }

    private static void run(String name, Body body) {
        try { body.run(); passed++; System.out.println("  PASS  " + name); }
        catch (Throwable t) { failed++; System.out.println("  FAIL  " + name + " -> " + t); }
    }
}
