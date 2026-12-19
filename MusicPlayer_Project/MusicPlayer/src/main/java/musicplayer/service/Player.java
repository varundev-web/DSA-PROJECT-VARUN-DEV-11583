package musicplayer.service;

import musicplayer.ds.ArrayStack;
import musicplayer.ds.CircularLinkedList;
import musicplayer.ds.DoublyLinkedList;
import musicplayer.model.Song;

import java.util.List;
import java.util.Random;

/**
 * Playback engine (simulated - no audio, time advances through tick()).
 *  - DoublyLinkedList cursor : normal sequential play, next / previous neighbours in O(1)
 *  - CircularLinkedList ring : repeat-all and shuffle, so "next" never falls off the end
 *  - ArrayStack history      : the "previous" button walks back through what was really played
 */
public class Player {
    public enum RepeatMode { OFF, ALL, ONE }

    private final Random random;
    private final ArrayStack<Song> history = new ArrayStack<>();

    private Playlist playlist;
    private DoublyLinkedList.Node<Song> cursor;
    private CircularLinkedList<Song> ring;
    private Song current;
    private int elapsed;
    private boolean playing;
    private boolean shuffle;
    private RepeatMode repeat = RepeatMode.OFF;

    public Player() { this(new Random()); }
    public Player(Random random) { this.random = random; }

    // ---------------------------------------------------------------- start / controls

    public Song play(Playlist p) {
        if (p.size() == 0) throw new MusicPlayerException("Playlist '" + p.name() + "' is empty");
        playlist = p;
        history.clear();
        current = p.raw().head().getData();
        rebuildRing();
        moveTo(current);
        return current;
    }

    /** Jumps to a song inside the active playlist. */
    public Song playSong(String songId) {
        requirePlaylist();
        Song s = null;
        for (Song x : playlist.raw()) if (x.id().equals(songId)) { s = x; break; }
        if (s == null) throw new MusicPlayerException("Song " + songId + " is not in the active playlist");
        if (current != null) history.push(current);
        moveTo(s);
        return s;
    }

    public void pause() { requireCurrent(); playing = false; }
    public void resume() { requireCurrent(); playing = true; }

    /** Manual skip. Ignores repeat-one; returns null if the playlist has ended. */
    public Song next() { requirePlaylist(); return advance(false); }

    public Song previous() {
        requireCurrent();
        if (elapsed > 3 || history.isEmpty()) { elapsed = 0; playing = true; return current; }
        moveTo(history.pop());
        return current;
    }

    public void setRepeat(RepeatMode mode) { repeat = mode; rebuildRing(); }
    public void setShuffle(boolean on) { shuffle = on; rebuildRing(); }

    /** Simulates the passage of time; songs finish and the next one starts automatically. */
    public void tick(int seconds) {
        if (seconds < 0 || seconds > 36000) throw new MusicPlayerException("Seconds must be 0 to 36000");
        if (!playing || current == null) return;
        elapsed += seconds;
        while (playing && elapsed >= current.durationSec()) {
            int leftover = elapsed - current.durationSec();
            Song n = advance(true);
            if (n == null) return;
            elapsed = leftover;
        }
    }

    /** Call after the active playlist was edited so cursor and ring stay in sync. */
    public void onPlaylistChanged() {
        if (playlist == null) return;
        cursor = current == null ? null : locate(current);
        rebuildRing();
    }

    // ---------------------------------------------------------------- internals

    private Song advance(boolean auto) {
        if (auto && repeat == RepeatMode.ONE && current != null) { elapsed = 0; return current; }
        Song n;
        if (ring != null) {
            n = ring.advance();
        } else {
            DoublyLinkedList.Node<Song> nx = cursor == null ? playlist.raw().head() : cursor.getNext();
            if (nx == null) { playing = false; if (current != null) elapsed = current.durationSec(); return null; }
            n = nx.getData();
        }
        if (current != null) history.push(current);
        moveTo(n);
        return n;
    }

    private void moveTo(Song s) {
        current = s;
        elapsed = 0;
        playing = true;
        cursor = locate(s);
        if (ring != null) ring.rotateTo(x -> x.id().equals(s.id()));
    }

    private DoublyLinkedList.Node<Song> locate(Song s) {
        for (DoublyLinkedList.Node<Song> n = playlist.raw().head(); n != null; n = n.getNext())
            if (n.getData().id().equals(s.id())) return n;
        return null;
    }

    /** Ring exists only for repeat-all or shuffle; shuffle uses a Fisher-Yates pass. */
    private void rebuildRing() {
        if (playlist == null || (!shuffle && repeat != RepeatMode.ALL)) { ring = null; return; }
        Song[] order = playlist.songs().toArray(new Song[0]);
        if (shuffle) {
            for (int i = order.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                Song t = order[i]; order[i] = order[j]; order[j] = t;
            }
        }
        ring = new CircularLinkedList<>();
        for (Song s : order) ring.add(s);
        if (current != null) ring.rotateTo(x -> x.id().equals(current.id()));
    }

    private void requirePlaylist() { if (playlist == null) throw new MusicPlayerException("Nothing is loaded - play a playlist first"); }
    private void requireCurrent() { if (current == null) throw new MusicPlayerException("Nothing is playing"); }

    // ---------------------------------------------------------------- state

    public Song current() { return current; }
    public int elapsed() { return elapsed; }
    public boolean isPlaying() { return playing; }
    public boolean isShuffle() { return shuffle; }
    public RepeatMode repeat() { return repeat; }
    public Playlist activePlaylist() { return playlist; }
    public List<Song> recentlyPlayed(int n) { return history.topFirst(n); }

    public String nowPlaying() {
        if (current == null) return "Nothing is playing";
        return String.format("%s  %s - %s  [%s / %s]  repeat=%s shuffle=%s", playing ? "PLAYING" : "PAUSED ",
                current.title(), current.artist(), Song.format(Math.min(elapsed, current.durationSec())),
                current.duration(), repeat, shuffle ? "on" : "off");
    }
}
