package musicplayer;

import musicplayer.model.Song;
import musicplayer.service.MusicApp;
import musicplayer.service.MusicPlayerException;
import musicplayer.service.Player;
import musicplayer.service.Playlist;

import java.util.Random;

/** Scripted walkthrough for the viva / presentation. In-memory only; saved data is never touched. */
class Demo {
    private final MusicApp app = new MusicApp(new Player(new Random(7)));

    void run() {
        var lib = app.library();
        System.out.println("--- 1. Library stored in two binary search trees (by title, by artist) ---");
        Object[][] data = {
                {"Midnight Rain", "Aria Vale", "Night Drive", 214, "Pop", 2021}, {"Mountain Echo", "The Northern Lights", "Peaks", 268, "Rock", 2019},
                {"Moonlit Road", "Aria Vale", "Night Drive", 195, "Pop", 2021}, {"Paper Boats", "June Harbor", "Small Wonders", 181, "Folk", 2018},
                {"Golden Hour", "Aria Vale", "Single", 203, "Pop", 2022}, {"Static Hearts", "The Northern Lights", "Peaks", 240, "Rock", 2019},
                {"Slow River", "June Harbor", "Small Wonders", 229, "Folk", 2018}, {"Neon Streets", "Kairo", "City Pulse", 187, "Electronic", 2020},
                {"Mirage", "Kairo", "City Pulse", 252, "Electronic", 2020}, {"Autumn Letters", "June Harbor", "Small Wonders", 210, "Folk", 2018}};
        for (Object[] d : data) lib.addSong((String) d[0], (String) d[1], (String) d[2], (int) d[3], (String) d[4], (int) d[5]);
        System.out.println("  " + lib.size() + " songs, tree height " + lib.treeHeight());

        System.out.println("\n--- 2. Autocomplete: titles starting with \"mi\" (one range query on the BST) ---");
        lib.searchTitlePrefix("mi").forEach(s -> System.out.println("  " + s));

        System.out.println("\n--- 3. All songs by Aria Vale (range query on the artist tree) ---");
        lib.songsByArtist("aria vale").forEach(s -> System.out.println("  " + s));

        System.out.println("\n--- 4. Playlist (doubly linked list) with undo stack ---");
        Playlist road = app.createPlaylist("Road Trip");
        for (String id : new String[]{"S0001", "S0002", "S0004", "S0008", "S0006"}) app.addToPlaylist("Road Trip", id, null);
        show(road);
        app.movePlaylistSong("Road Trip", 4, 0);
        System.out.println("  after moving last song to the top:");
        show(road);
        System.out.println("  " + app.undoPlaylist("Road Trip"));
        show(road);

        System.out.println("\n--- 5. Playing: next / previous use the history stack ---");
        Player p = app.player();
        p.play(road);
        System.out.println("  " + p.nowPlaying());
        p.next(); p.next();
        System.out.println("  after 2x next:   " + p.nowPlaying());
        p.previous();
        System.out.println("  after previous:  " + p.nowPlaying());

        System.out.println("\n--- 6. Simulated time: 10 minutes pass, songs auto-advance ---");
        p.tick(600);
        System.out.println("  " + p.nowPlaying());

        System.out.println("\n--- 7. Repeat-all uses the circular list: it never runs off the end ---");
        p.setRepeat(Player.RepeatMode.ALL);
        p.tick(3600);
        System.out.println("  an hour later: " + p.nowPlaying());

        System.out.println("\n--- 8. Shuffle: Fisher-Yates order stored in a circular list ---");
        p.setShuffle(true);
        StringBuilder sb = new StringBuilder("  order: ");
        for (int i = 0; i < road.size(); i++) { sb.append(p.current().title()).append(i < road.size() - 1 ? " > " : ""); p.next(); }
        System.out.println(sb);

        System.out.println("\n--- 9. Safety: deleting a song removes it from every playlist ---");
        app.deleteSong("S0001");
        show(road);
        try { lib.getSong("S0001"); } catch (MusicPlayerException e) { System.out.println("  lookup now fails: " + e.getMessage()); }
    }

    private void show(Playlist p) {
        int i = 0;
        for (Song s : p.songs()) System.out.printf("    %d. %s - %s%n", i++, s.title(), s.artist());
    }
}
