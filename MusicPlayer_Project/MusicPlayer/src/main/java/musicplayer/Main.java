package musicplayer;

import musicplayer.model.Song;
import musicplayer.service.MusicApp;
import musicplayer.service.MusicPlayerException;
import musicplayer.service.Player;
import musicplayer.service.Playlist;
import musicplayer.storage.CsvStore;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

/**
 * Music Player - DSA project #77
 *   java -cp out musicplayer.Main          interactive menu
 *   java -cp out musicplayer.Main --demo   scripted walkthrough
 */
public class Main {
    private static final Path DATA_DIR = Path.of("data");
    private static final Set<String> MUTATING = Set.of("1", "2", "6", "7", "8", "9", "10", "11", "12");

    private final MusicApp app = new MusicApp();
    private final Scanner in = new Scanner(System.in);

    public static void main(String[] args) throws IOException {
        Main m = new Main();
        if (args.length > 0 && args[0].equals("--demo")) { new Demo().run(); return; }
        CsvStore.load(m.app, DATA_DIR);
        m.menu();
    }

    private void menu() {
        System.out.println("==============================================");
        System.out.println("   MUSIC PLAYER  (DSA Project #77)");
        System.out.println("==============================================");
        boolean running = true;
        while (running) {
            System.out.println("""

                     LIBRARY (BST)                     PLAYLISTS (doubly linked list)
                     1. Add song                       6. Create playlist
                     2. Delete song                    7. Add song to playlist
                     3. Browse A-Z                     8. Remove song from playlist
                     4. Search title (autocomplete)    9. Move song in playlist
                     5. Songs by artist               10. Reverse playlist
                                                      11. Undo last playlist edit
                     PLAYER                           12. Show playlist
                    13. Play playlist                 20. Library statistics
                    14. Next      15. Previous         0. Save & exit
                    16. Pause / resume
                    17. Repeat mode (off/all/one)
                    18. Shuffle on/off
                    19. Simulate time passing  |  now playing  |  history""");
            String choice = ask("Choose");
            try {
                switch (choice) {
                    case "1" -> addSong();
                    case "2" -> System.out.println("Deleted " + app.deleteSong(ask("Song id")).title());
                    case "3" -> print(app.library().allByTitle());
                    case "4" -> print(app.library().searchTitlePrefix(ask("Title starts with")));
                    case "5" -> print(app.library().songsByArtist(ask("Artist")));
                    case "6" -> System.out.println("Created playlist " + app.createPlaylist(ask("Name")).name());
                    case "7" -> {
                        String pl = ask("Playlist"), id = ask("Song id"), pos = ask("Position (blank = end)");
                        app.addToPlaylist(pl, id, pos.isBlank() ? null : Integer.parseInt(pos));
                        System.out.println("Added.");
                    }
                    case "8" -> { app.removeFromPlaylist(ask("Playlist"), ask("Song id")); System.out.println("Removed."); }
                    case "9" -> { app.movePlaylistSong(ask("Playlist"), askInt("From position"), askInt("To position")); System.out.println("Moved."); }
                    case "10" -> { app.reversePlaylist(ask("Playlist")); System.out.println("Reversed."); }
                    case "11" -> System.out.println(app.undoPlaylist(ask("Playlist")));
                    case "12" -> showPlaylist(app.playlist(ask("Playlist")));
                    case "13" -> { app.player().play(app.playlist(ask("Playlist"))); System.out.println(app.player().nowPlaying()); }
                    case "14" -> { Song s = app.player().next(); System.out.println(s == null ? "End of playlist." : app.player().nowPlaying()); }
                    case "15" -> { app.player().previous(); System.out.println(app.player().nowPlaying()); }
                    case "16" -> {
                        if (app.player().isPlaying()) app.player().pause(); else app.player().resume();
                        System.out.println(app.player().nowPlaying());
                    }
                    case "17" -> { app.player().setRepeat(Player.RepeatMode.valueOf(ask("off / all / one").toUpperCase())); System.out.println(app.player().nowPlaying()); }
                    case "18" -> { app.player().setShuffle(!app.player().isShuffle()); System.out.println(app.player().nowPlaying()); }
                    case "19" -> playerTime();
                    case "20" -> stats();
                    case "0" -> running = false;
                    default -> System.out.println("Please choose a number from the menu.");
                }
                if (MUTATING.contains(choice)) CsvStore.save(app, DATA_DIR);
            } catch (MusicPlayerException | IllegalArgumentException e) {
                System.out.println("! " + e.getMessage());
            } catch (IOException e) {
                System.out.println("! Could not save: " + e.getMessage());
            }
        }
        try { CsvStore.save(app, DATA_DIR); System.out.println("Saved. Goodbye!"); }
        catch (IOException e) { System.out.println("! Could not save: " + e.getMessage()); }
    }

    private void addSong() {
        Song s = app.library().addSong(ask("Title"), ask("Artist"), ask("Album (blank = Single)"),
                askInt("Duration in seconds"), ask("Genre"), askInt("Year"));
        System.out.println("Added " + s);
    }

    private void showPlaylist(Playlist p) {
        System.out.printf("%s  (%d songs, %s)%n", p.name(), p.size(), Song.format(p.totalSeconds()));
        int i = 0;
        for (Song s : p.songs()) System.out.printf("%2d. %s - %s  [%s]%n", i++, s.title(), s.artist(), s.duration());
    }

    private void playerTime() {
        String sec = ask("Seconds to simulate (blank = just show status)");
        if (!sec.isBlank()) app.player().tick(Integer.parseInt(sec));
        System.out.println(app.player().nowPlaying());
        List<Song> h = app.player().recentlyPlayed(5);
        if (!h.isEmpty()) { System.out.println("Recently played:"); h.forEach(s -> System.out.println("  " + s.title() + " - " + s.artist())); }
    }

    private void stats() {
        System.out.printf("%d songs, total %s, title-tree height %d%n", app.library().size(),
                Song.format((int) Math.min(app.library().totalSeconds(), Integer.MAX_VALUE)), app.library().treeHeight());
    }

    private void print(List<Song> songs) {
        if (songs.isEmpty()) System.out.println("No songs found.");
        songs.forEach(System.out::println);
    }

    private String ask(String prompt) { System.out.print(prompt + ": "); return in.hasNextLine() ? in.nextLine().trim() : "0"; }

    private int askInt(String prompt) {
        while (true) {
            try { return Integer.parseInt(ask(prompt)); }
            catch (NumberFormatException e) { System.out.println("Enter a whole number."); }
        }
    }
}
