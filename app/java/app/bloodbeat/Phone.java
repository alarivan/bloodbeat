package app.bloodbeat;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;

import org.bloodlang.ui.BloodView;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/** Between Blood and the rest: what it asks comes in here on its own thread, what it is told goes out from here. */
final class Phone {
    /** What Blood is told, as in {@code exports.blood}. */
    static final int COVER = 1, MUSIC = 2, NOW = 3, KEPT = 4, FOUND = 5, SILENT = 6, QUEUED = 7, FOLDER = 8;
    /** What it asks. */
    private static final int TOGGLE = 1, NEXT = 2, PREVIOUS = 3, SEEK = 4, ASK = 5, THUD = 6, ASIDE = 7;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static volatile BloodView view;
    /** Kept after the screen is gone: what Blood still has to write must get written. */
    private static volatile Context app;
    private static MainActivity screen;

    private Phone() {}

    static void shownOn(MainActivity activity, BloodView its) {
        app = activity.getApplicationContext();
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

    private static String[] lines(byte[] ids) {
        return new String(ids, StandardCharsets.UTF_8).split("\n", -1);
    }

    // Called by Blood.

    static void cover(byte[] key) {
        Covers.want(app, new String(key, StandardCharsets.UTF_8));
    }

    static void start(byte[] ids, int at) {
        String[] songs = lines(ids);
        main.post(() -> Playback.start(app, songs, at));
    }

    static void add(byte[] ids, int at) {
        String[] songs = lines(ids);
        main.post(() -> Playback.add(songs, at));
    }

    static void drop(int at, int count) {
        main.post(() -> Playback.drop(at, count));
    }

    static void keep(byte[] json) {
        Kept.write(app, json);
    }

    static void find(long n, byte[] question) {
        BloodView to = view;
        if (to == null) return;
        Talks.ask(question).thenAccept(answer -> {
            if (view != to) return;
            byte[] wire = Talks.bytes(answer);
            to.postEvent(FOUND, ByteBuffer.allocate(8 + wire.length).order(ByteOrder.LITTLE_ENDIAN).putLong(n).put(wire).array());
        });
    }

    static void command(int what, long value) {
        // Not through the main thread: it has to stay ahead of what is written next.
        if (what == ASIDE) {
            Kept.aside(app);
            return;
        }
        main.post(() -> {
            if (what == TOGGLE) Playback.toggle();
            else if (what == NEXT) Playback.next();
            else if (what == PREVIOUS) Playback.previous();
            else if (what == SEEK) Playback.seek(value);
            else if (what == ASK && screen != null) screen.ask();
            else if (what == THUD && view != null) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        });
    }
}
