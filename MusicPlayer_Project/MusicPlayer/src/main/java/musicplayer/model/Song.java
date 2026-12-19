package musicplayer.model;

public record Song(String id, String title, String artist, String album, int durationSec, String genre, int year) {

    /** A lightweight key used only for tree lookups and range queries. */
    public static Song probe(String id, String title, String artist) {
        return new Song(id, title, artist, "", 0, "", 0);
    }

    public String duration() { return format(durationSec); }

    public static String format(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    @Override public String toString() {
        return String.format("%-6s %-26s %-18s %-18s %5s  %-9s %d", id, title, artist, album, duration(), genre, year);
    }
}
