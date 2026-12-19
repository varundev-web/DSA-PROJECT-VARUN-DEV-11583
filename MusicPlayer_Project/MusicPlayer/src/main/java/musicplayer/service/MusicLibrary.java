package musicplayer.service;

import musicplayer.ds.BinarySearchTree;
import musicplayer.model.Song;

import java.time.Year;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The song catalogue. Two binary search trees index the same songs:
 *   byTitle  - sorted by title  -> A-Z browsing and prefix autocomplete (range query)
 *   byArtist - sorted by artist, then title -> "all songs by this artist" (range query)
 */
public class MusicLibrary {
    private static final String MAX = "\uffff";
    static final Comparator<Song> TITLE_ORDER = Comparator
            .comparing((Song s) -> s.title().toLowerCase()).thenComparing(Song::id);
    static final Comparator<Song> ARTIST_ORDER = Comparator
            .comparing((Song s) -> s.artist().toLowerCase())
            .thenComparing(s -> s.title().toLowerCase()).thenComparing(Song::id);

    private final BinarySearchTree<Song> byTitle = new BinarySearchTree<>(TITLE_ORDER);
    private final BinarySearchTree<Song> byArtist = new BinarySearchTree<>(ARTIST_ORDER);
    private final Map<String, Song> byId = new HashMap<>();
    private int nextSeq = 1;

    public Song addSong(String title, String artist, String album, int durationSec, String genre, int year) {
        title = clean(title); artist = clean(artist); album = clean(album); genre = clean(genre);
        if (title.isEmpty()) throw new MusicPlayerException("Title is required");
        if (artist.isEmpty()) throw new MusicPlayerException("Artist is required");
        if (durationSec < 1 || durationSec > 7200) throw new MusicPlayerException("Duration must be 1 to 7200 seconds");
        if (year < 1900 || year > Year.now().getValue() + 1) throw new MusicPlayerException("Year looks wrong: " + year);
        for (Song s : songsByArtist(artist))
            if (s.title().equalsIgnoreCase(title)) throw new MusicPlayerException("Already in library: " + s.title() + " by " + s.artist());
        Song song = new Song(String.format("S%04d", nextSeq++), title, artist, album.isEmpty() ? "Single" : album,
                durationSec, genre.isEmpty() ? "Unknown" : genre, year);
        index(song);
        return song;
    }

    private void index(Song song) {
        byId.put(song.id(), song);
        byTitle.insert(song);
        byArtist.insert(song);
        // A tree fed sorted data degenerates into a list; rebuild when it gets much deeper than log2(n).
        int limit = 2 * (32 - Integer.numberOfLeadingZeros(byTitle.size())) + 4;
        if (byTitle.lastInsertDepth() > limit) byTitle.rebalance();
        if (byArtist.lastInsertDepth() > limit) byArtist.rebalance();
    }

    public Song removeSong(String id) {
        Song s = getSong(id);
        byTitle.remove(s);
        byArtist.remove(s);
        byId.remove(s.id());
        return s;
    }

    public Song getSong(String id) {
        Song s = id == null ? null : byId.get(id.trim().toUpperCase());
        if (s == null) throw new MusicPlayerException("No song with id " + id);
        return s;
    }

    /** Autocomplete: every title starting with the prefix, A-Z. One range query on the title tree. */
    public List<Song> searchTitlePrefix(String prefix) {
        String p = clean(prefix).toLowerCase();
        return byTitle.range(Song.probe("", p, ""), Song.probe(MAX, p + MAX, ""));
    }

    /** Every song by one artist (case-insensitive), ordered by title. One range query on the artist tree. */
    public List<Song> songsByArtist(String artist) {
        String a = clean(artist);
        return byArtist.range(Song.probe("", "", a), Song.probe(MAX, MAX, a));
    }

    public List<Song> allByTitle() { return byTitle.inOrder(); }
    public List<Song> allByArtist() { return byArtist.inOrder(); }
    public int size() { return byId.size(); }
    public int treeHeight() { return byTitle.height(); }

    public long totalSeconds() {
        long total = 0;
        for (Song s : byId.values()) total += s.durationSec();
        return total;
    }

    /** Re-loads saved songs (keeping their ids). */
    public void restore(List<Song> songs) {
        for (Song s : songs) {
            index(s);
            nextSeq = Math.max(nextSeq, Integer.parseInt(s.id().substring(1)) + 1);
        }
        byTitle.rebalance();
        byArtist.rebalance();
    }

    private static String clean(String s) { return s == null ? "" : s.replace(',', ' ').replace(';', ' ').trim().replaceAll("\\s+", " "); }
}
