package musicplayer.service;

import musicplayer.model.Song;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Facade tying library, playlists and player together so edits keep everything consistent. */
public class MusicApp {
    private final MusicLibrary library = new MusicLibrary();
    private final Map<String, Playlist> playlists = new LinkedHashMap<>();
    private final Player player;

    public MusicApp() { this(new Player()); }
    public MusicApp(Player player) { this.player = player; }

    public MusicLibrary library() { return library; }
    public Player player() { return player; }

    public Playlist createPlaylist(String name) {
        name = name == null ? "" : name.replace(',', ' ').replace(';', ' ').trim();
        if (name.isEmpty()) throw new MusicPlayerException("Playlist name is required");
        if (playlists.containsKey(name.toLowerCase())) throw new MusicPlayerException("Playlist already exists: " + name);
        Playlist p = new Playlist(name);
        playlists.put(name.toLowerCase(), p);
        return p;
    }

    public Playlist playlist(String name) {
        Playlist p = name == null ? null : playlists.get(name.trim().toLowerCase());
        if (p == null) throw new MusicPlayerException("No playlist named " + name);
        return p;
    }

    public List<Playlist> playlists() { return new ArrayList<>(playlists.values()); }

    public void addToPlaylist(String playlistName, String songId, Integer position) {
        Playlist p = playlist(playlistName);
        Song s = library.getSong(songId);
        if (position == null) p.add(s); else p.add(s, position);
        sync(p);
    }

    public void removeFromPlaylist(String playlistName, String songId) {
        Playlist p = playlist(playlistName);
        p.remove(songId.trim().toUpperCase());
        sync(p);
    }

    public void movePlaylistSong(String playlistName, int from, int to) { Playlist p = playlist(playlistName); p.move(from, to); sync(p); }
    public void reversePlaylist(String playlistName) { Playlist p = playlist(playlistName); p.reverse(); sync(p); }
    public String undoPlaylist(String playlistName) { Playlist p = playlist(playlistName); String m = p.undo(); sync(p); return m; }

    /** Deleting from the library also removes the song from every playlist. */
    public Song deleteSong(String songId) {
        Song s = library.removeSong(songId);
        for (Playlist p : playlists.values()) { p.purge(s.id()); }
        player.onPlaylistChanged();
        return s;
    }

    public void restorePlaylist(String name, List<String> songIds) {
        Playlist p = createPlaylist(name);
        for (String id : songIds) if (!id.isEmpty()) p.add(library.getSong(id));
        p.clearUndo();
    }

    private void sync(Playlist p) { if (player.activePlaylist() == p) player.onPlaylistChanged(); }
}
