package app.bloodbeat;

/** Where the player's queue changes to become another with what plays left in it. No Android here, so it is tried on its own. */
final class Arrangement {
    /** The player's songs from {@code from} to {@code to} become the new queue's from {@code a} to {@code b}. */
    record Splice(int from, int to, int a, int b) {}

    private Arrangement() {}

    /** Where in {@code next} the song that plays is, the one nearest {@code at}; -1 when it is not there. */
    static int place(String[] next, String playing, int at) {
        for (int off = 0; off <= at || at + off < next.length; off++) {
            if (at + off < next.length && next[at + off].equals(playing)) return at + off;
            if (off <= at && at - off < next.length && next[at - off].equals(playing)) return at - off;
        }
        return -1;
    }

    /** What comes after the playing song first, so that the places before it still hold. */
    static Splice[] plan(String[] now, int current, String[] next, int at) {
        int here = place(next, now[current], at);
        // Not in it: it stays after the one Blood thought was playing, before what comes.
        int cut = here >= 0 ? here : Math.min(at + 1, next.length);
        return new Splice[] {splice(now, current + 1, now.length, next, here >= 0 ? here + 1 : cut, next.length),
                splice(now, 0, current, next, 0, cut)};
    }

    /** Without the songs at either end that stay. */
    private static Splice splice(String[] now, int from, int to, String[] next, int a, int b) {
        while (from < to && a < b && now[from].equals(next[a])) { from++; a++; }
        while (from < to && a < b && now[to - 1].equals(next[b - 1])) { to--; b--; }
        return new Splice(from, to, a, b);
    }
}
