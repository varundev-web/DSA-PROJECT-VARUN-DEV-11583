package musicplayer.service;

import musicplayer.ds.ArrayStack;
import musicplayer.ds.DoublyLinkedList;
import musicplayer.model.Song;

import java.util.List;

/** An ordered playlist on a doubly linked list, with an undo stack for every edit. */
public class Playlist {
    private enum Type { ADD, REMOVE, MOVE, REVERSE }
    private record Edit(Type type, Song song, int a, int b) {}

    private final String name;
    private final DoublyLinkedList<Song> songs = new DoublyLinkedList<>();
    private final ArrayStack<Edit> undo = new ArrayStack<>();

    public Playlist(String name) { this.name = name; }

    public String name() { return name; }
    public int size() { return songs.size(); }
    public DoublyLinkedList<Song> raw() { return songs; }
    public List<Song> songs() { return songs.toList(); }
    public boolean contains(String songId) { return songs.indexOf(s -> s.id().equals(songId)) >= 0; }
    public boolean canUndo() { return !undo.isEmpty(); }

    public int totalSeconds() {
        int t = 0;
        for (Song s : songs) t += s.durationSec();
        return t;
    }

    public void add(Song song) { add(song, songs.size()); }

    /** Adds at a 0-based position (use size() to append). */
    public void add(Song song, int index) {
        if (contains(song.id())) throw new MusicPlayerException("'" + song.title() + "' is already in " + name);
        if (index < 0 || index > songs.size()) throw new MusicPlayerException("Position must be 0 to " + songs.size());
        songs.insertAt(index, song);
        undo.push(new Edit(Type.ADD, song, index, 0));
    }

    public Song remove(String songId) {
        int idx = songs.indexOf(s -> s.id().equals(songId));
        if (idx < 0) throw new MusicPlayerException("Song " + songId + " is not in " + name);
        Song s = songs.removeAt(idx);
        undo.push(new Edit(Type.REMOVE, s, idx, 0));
        return s;
    }

    public void move(int from, int to) {
        if (from < 0 || from >= songs.size() || to < 0 || to >= songs.size())
            throw new MusicPlayerException("Positions must be 0 to " + (songs.size() - 1));
        songs.move(from, to);
        undo.push(new Edit(Type.MOVE, null, from, to));
    }

    public void reverse() {
        songs.reverse();
        undo.push(new Edit(Type.REVERSE, null, 0, 0));
    }

    /** Reverts the most recent edit and describes what was undone. */
    public String undo() {
        if (undo.isEmpty()) throw new MusicPlayerException("Nothing to undo");
        Edit e = undo.pop();
        switch (e.type()) {
            case ADD -> { songs.removeAt(e.a()); return "Undid add of '" + e.song().title() + "'"; }
            case REMOVE -> { songs.insertAt(e.a(), e.song()); return "Restored '" + e.song().title() + "'"; }
            case MOVE -> { songs.move(e.b(), e.a()); return "Undid move " + e.a() + " -> " + e.b(); }
            default -> { songs.reverse(); return "Undid reverse"; }
        }
    }

    /** Removes a song deleted from the library; undo history is cleared so it can never be resurrected. */
    void purge(String songId) {
        int idx = songs.indexOf(s -> s.id().equals(songId));
        if (idx >= 0) { songs.removeAt(idx); undo.clear(); }
    }

    void clearUndo() { undo.clear(); }
}
