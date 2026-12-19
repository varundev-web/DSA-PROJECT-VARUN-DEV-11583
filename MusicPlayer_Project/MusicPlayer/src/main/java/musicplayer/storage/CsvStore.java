package musicplayer.storage;

import musicplayer.model.Song;
import musicplayer.service.MusicApp;
import musicplayer.service.Playlist;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** songs.csv and playlists.csv; written to a temp file first so a crash cannot corrupt the saved library. */
public final class CsvStore {
    private CsvStore() {}

    public static void save(MusicApp app, Path dir) throws IOException {
        Files.createDirectories(dir);
        List<String> songs = new ArrayList<>();
        songs.add("id,title,artist,album,durationSec,genre,year");
        for (Song s : app.library().allByTitle())
            songs.add(String.join(",", s.id(), s.title(), s.artist(), s.album(), String.valueOf(s.durationSec()), s.genre(), String.valueOf(s.year())));
        write(dir.resolve("songs.csv"), songs);

        List<String> lists = new ArrayList<>();
        lists.add("name,songIds");
        for (Playlist p : app.playlists()) {
            List<String> ids = new ArrayList<>();
            for (Song s : p.songs()) ids.add(s.id());
            lists.add(p.name() + "," + String.join(";", ids));
        }
        write(dir.resolve("playlists.csv"), lists);
    }

    public static void load(MusicApp app, Path dir) throws IOException {
        Path sp = dir.resolve("songs.csv"), pp = dir.resolve("playlists.csv");
        if (Files.exists(sp)) {
            List<Song> songs = new ArrayList<>();
            List<String> lines = Files.readAllLines(sp);
            for (String line : lines.subList(Math.min(1, lines.size()), lines.size())) {
                if (line.isBlank()) continue;
                String[] f = line.split(",", -1);
                songs.add(new Song(f[0], f[1], f[2], f[3], Integer.parseInt(f[4]), f[5], Integer.parseInt(f[6])));
            }
            app.library().restore(songs);
        }
        if (Files.exists(pp)) {
            List<String> lines = Files.readAllLines(pp);
            for (String line : lines.subList(Math.min(1, lines.size()), lines.size())) {
                if (line.isBlank()) continue;
                String[] f = line.split(",", -1);
                app.restorePlaylist(f[0], f.length > 1 && !f[1].isEmpty() ? List.of(f[1].split(";")) : List.of());
            }
        }
    }

    private static void write(Path target, List<String> lines) throws IOException {
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.write(tmp, lines);
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
    }
}
