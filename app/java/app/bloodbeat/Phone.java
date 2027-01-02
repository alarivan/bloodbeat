package app.bloodbeat;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.graphics.drawable.Drawable;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import org.bloodlang.ui.BloodView;
import org.json.JSONObject;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** Between Blood and the rest: what it asks comes in here on its own thread, what it is told goes out from here. */
final class Phone {
    /** What Blood is told, as in {@code exports.blood}. */
    static final int COVER = 1, MUSIC = 2, NOW = 3, KEPT = 4, FOUND = 5, SILENT = 6, QUEUED = 7, FOLDER = 8, PODCASTS = 9,
            REFUSED = 10, KEYBOARD = 11, TODAY = 12, DOWNLOADS = 13, DOWNLOAD_PROGRESS = 14, OPEN_DOWNLOADS = 15,
            RESTORE = 16, IMPORT_M3U = 17, ASK_RESTORE = 18, SAY = 19;
    /** What it asks. */
    private static final int TOGGLE = 1, NEXT = 2, PREVIOUS = 3, SEEK = 4, ASK = 5, THUD = 6, ASIDE = 7, JUMP = 8, REPEAT = 9,
            AWAKE = 10, TINT = 11, SPEAKER = 12, ASK_PODCASTS = 13, VIDEO = 14, ASKED = 15, WAIT = 16, STOP_LYRICS = 17;
    private static final int FULLSCREEN = 18, SLEEP_TIMER = 19, BACKUP_PICKER = 20, RESTORE_FAILED = 21, M3U_PICKER = 22, M3U_FAILED = 23,
            RESTORE_ANSWER = 24;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final ConcurrentHashMap<Long, CompletableFuture<JSONObject>> lyrics = new ConcurrentHashMap<>();
    private static volatile BloodView view;
    /** Kept after the screen is gone: what Blood still has to write must get written. */
    private static volatile Context app;
    private static MainActivity screen;
    /** The colour last asked for, for screens made later; 0 before one is. */
    private static int tint;

    private Phone() {}

    static void shownOn(MainActivity activity, BloodView its) {
        app = activity.getApplicationContext();
        screen = activity;
        replaceView(its);
        Http.keepIn(app.getCacheDir());
        // A new screen takes repeat to be off; a player that is there says its own.
        if (Playback.player() == null) Playback.repeat(0);
        if (tint != 0) tint();
    }

    static void gone(MainActivity activity) {
        if (screen != activity) return;
        screen = null;
        replaceView(null);
    }

    private static void replaceView(BloodView next) {
        BloodView before = view;
        synchronized (lyrics) {
            view = next;
            for (var asked : lyrics.values()) asked.cancel(false);
            lyrics.clear();
        }
        if (before != null && before != next) {
            Context context = app;
            Kept.thread.execute(() -> Downloads.of(context).screenGone(before));
        }
    }

    static boolean shows(BloodView screen) { return screen != null && view == screen; }

    static boolean screenless() {
        return view == null;
    }

    /** The time, in seconds: Blood itself only knows how long the phone runs. */
    static void today() {
        tell(TODAY, ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(System.currentTimeMillis() / 1000).array());
    }

    static void tell(int what, byte[] data) {
        BloodView to = view;
        if (to != null) to.postEvent(what, data);
    }

    /** The backup the app is asking about, until its sheet is answered. */
    private static byte[] asked;

    static void askBackup(MainActivity activity, byte[] data, byte[] summary) {
        BloodView to = view;
        asked = data;
        if (screen != activity || to == null || !to.postEvent(ASK_RESTORE, summary)) BackupFiles.restored(app, false);
    }

    private static void answerBackup(boolean take) {
        byte[] data = asked;
        asked = null;
        if (!take || data == null) return;
        BloodView to = view;
        if (to == null || !to.postEvent(RESTORE, data)) BackupFiles.restored(app, false);
    }

    /** A message, a failure beginning with {@code !}: on the app's own card, or by Android where no screen is there. */
    static void say(Context context, String message) {
        main.post(() -> {
            BloodView to = view;
            // A screen that is not looked at would let the card run out unseen.
            if (to == null || to.getWindowVisibility() != View.VISIBLE || !to.postEvent(SAY, message.getBytes(StandardCharsets.UTF_8)))
                Toast.makeText(context, message.startsWith("!") ? message.substring(1) : message, Toast.LENGTH_LONG).show();
        });
    }

    static void importM3u(byte[] data) {
        BloodView to = view;
        if (to == null) BackupFiles.invalidM3u(app);
        else to.post(() -> {
            if (view == to) {
                if (!to.postEvent(IMPORT_M3U, data)) BackupFiles.invalidM3u(app);
            } else importM3u(data);
        });
    }

    private static String[] lines(byte[] ids) {
        return ids.length == 0 ? new String[0] : new String(ids, StandardCharsets.UTF_8).split("\n", -1);
    }

    /** The typing mark and its handles, from outside: the field is the toolkit's. */
    private static void tint() {
        BloodView on = view;
        if (on == null) return;
        int colour = 0xff000000 | tint;
        for (int i = 0; i < on.getChildCount(); i++) {
            if (!(on.getChildAt(i) instanceof EditText field)) continue;
            field.setTextCursorDrawable(tinted(field.getTextCursorDrawable(), colour));
            field.setTextSelectHandle(tinted(field.getTextSelectHandle(), colour));
            field.setTextSelectHandleLeft(tinted(field.getTextSelectHandleLeft(), colour));
            field.setTextSelectHandleRight(tinted(field.getTextSelectHandleRight(), colour));
            field.setHighlightColor(0x66000000 | tint);
        }
    }

    private static Drawable tinted(Drawable of, int colour) {
        Drawable own = of.mutate();
        own.setTint(colour);
        return own;
    }

    // Called by Blood.

    static void cover(byte[] key) {
        Covers.want(app, new String(key, StandardCharsets.UTF_8));
    }

    static void start(byte[] ids, int at, byte[] order) {
        String[] songs = lines(ids), original = lines(order);
        main.post(() -> Playback.start(app, songs, at, original));
    }

    static void add(byte[] ids, int at) {
        String[] songs = lines(ids);
        main.post(() -> Playback.add(songs, at));
    }

    static void drop(int at, int count) {
        main.post(() -> Playback.drop(at, count));
    }

    static void arrange(byte[] ids, int at) {
        String[] songs = lines(ids);
        main.post(() -> Playback.arrange(songs, at));
    }

    static void unshuffled(byte[] ids) {
        String[] songs = lines(ids);
        main.post(() -> Playback.unshuffled(songs));
    }

    static void erase(byte[] id) {
        String episode = new String(id, StandardCharsets.UTF_8);
        main.post(() -> Podcasts.erase(app, episode));
    }

    static void spare(byte[] id) {
        String episode = new String(id, StandardCharsets.UTF_8);
        main.post(() -> Podcasts.spare(episode));
    }

    static void keep(byte[] json) {
        Kept.write(app, json);
    }

    static boolean restore(byte[] json) {
        boolean saved = Kept.restore(app, json);
        BackupFiles.restored(app, saved);
        return saved;
    }

    static void download(byte[] request) {
        Context context = app;
        BloodView screen = view;
        Kept.thread.execute(() -> Downloads.of(context).request(request, screen));
    }

    static void find(long n, byte[] question, boolean words) {
        BloodView to = view;
        if (to == null) return;
        CompletableFuture<JSONObject> asked;
        if (words) {
            synchronized (lyrics) {
                if (view != to) return;
                asked = Talks.ask(question);
                lyrics.put(n, asked);
            }
        } else {
            asked = Talks.ask(question);
        }
        asked.whenComplete((answer, error) -> {
            if (words) lyrics.remove(n, asked);
            if (error != null || view != to) return;
            byte[] wire = Talks.bytes(answer);
            to.postEvent(FOUND, ByteBuffer.allocate(8 + wire.length).order(ByteOrder.LITTLE_ENDIAN).putLong(n).put(wire).array());
        });
    }

    static void command(int what, long value) {
        if (what == STOP_LYRICS) {
            var asked = lyrics.remove(value);
            if (asked != null) asked.cancel(false);
            return;
        }
        // Not through the main thread: it has to stay ahead of what is written next.
        if (what == ASIDE) {
            Kept.aside(app);
            return;
        }
        // Nor this: the view reads it as the event that says it returns.
        if (what == WAIT) {
            BloodView on = view;
            if (on != null) on.slowWait(value);
            return;
        }
        main.post(() -> {
            if (what == TOGGLE) Playback.toggle();
            else if (what == NEXT) Playback.next();
            else if (what == PREVIOUS) Playback.previous();
            else if (what == SEEK) Playback.seek(value);
            else if (what == ASK && screen != null) screen.ask();
            else if (what == THUD && view != null) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            else if (what == JUMP) Playback.jump(value);
            else if (what == REPEAT) Playback.repeat((int) value);
            else if (what == AWAKE && view != null) view.setKeepScreenOn(value != 0);
            else if (what == TINT) {
                tint = (int) value;
                tint();
            } else if (what == SPEAKER && screen != null) screen.speaker();
            else if (what == ASK_PODCASTS && screen != null) screen.askPodcasts();
            else if (what == VIDEO) Video.at(value);
            else if (what == FULLSCREEN && screen != null) screen.videoFullscreen(value != 0);
            else if (what == ASKED) Playback.asked(value);
            else if (what == SLEEP_TIMER) Playback.sleepTimer(value);
            else if (what == BACKUP_PICKER && screen != null) screen.askBackup(value != 0);
            else if (what == RESTORE_FAILED) BackupFiles.restored(app, false);
            else if (what == M3U_PICKER && screen != null) screen.askM3u(value);
            else if (what == M3U_FAILED) BackupFiles.invalidM3u(app);
            else if (what == RESTORE_ANSWER) answerBackup(value != 0);
        });
    }
}
