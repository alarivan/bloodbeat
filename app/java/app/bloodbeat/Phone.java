package app.bloodbeat;

import android.os.Handler;
import android.os.Looper;

import org.bloodlang.ui.BloodView;

/** Between Blood and the rest: what it asks comes in here on its own thread, what it is told goes out from here. */
final class Phone {
    /** What Blood is told, as in {@code exports.blood}. */
    static final int COVER = 1, MUSIC = 2, NOW = 3;
    /** What it asks. */
    private static final int TOGGLE = 1, NEXT = 2, PREVIOUS = 3, SEEK = 4, ASK = 5;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static volatile BloodView view;
    private static MainActivity screen;

    private Phone() {}

    static void shownOn(MainActivity activity, BloodView its) {
        screen = activity;
        view = its;
    }

    static void gone(MainActivity activity) {
        if (screen != activity) return;
        screen = null;
        view = null;
    }

    static void tell(int what, byte[] data) {
        BloodView to = view;
        if (to != null) to.postEvent(what, data);
    }

    // Called by Blood.

    static void cover(long album) {
        BloodView from = view;
        if (from != null) Covers.want(from.getContext().getApplicationContext(), album);
    }

    static void start(long[] songs, int at) {
        main.post(() -> {
            if (screen != null) Playback.start(screen.getApplicationContext(), songs, at);
        });
    }

    static void command(int what, long value) {
        main.post(() -> {
            if (what == TOGGLE) Playback.toggle();
            else if (what == NEXT) Playback.next();
            else if (what == PREVIOUS) Playback.previous();
            else if (what == SEEK) Playback.seek(value);
            else if (what == ASK && screen != null) screen.ask();
        });
    }
}
