package app.bloodbeat;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.Timeline;
import androidx.media3.common.util.Util;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.source.MediaSource;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The one player. It belongs to the process, so the music goes on without a screen, and a screen drawn anew finds it
 * playing. Main thread only.
 */
final class Playback {
    /** How often a playing song says how far it is. */
    private static final int TELL_MS = 500;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final Runnable telling = Playback::tell;
    private static ExoPlayer player;
    private static Context app;
    private static DefaultMediaSourceFactory local;
    private static Object offline;
    private static long offlineMs;
    /** Kept for a player made later. */
    private static int repeating = Player.REPEAT_MODE_OFF;
    /** Songs passed over in a row. */
    private static int failures;

    private Playback() {}

    static ExoPlayer player() {
        return player;
    }

    static void start(Context context, String[] songs, int at) {
        if (player == null) make(context);
        offline = null;
        failures = 0;
        player.setMediaSources(items(songs), at, 0);
        repeatFor(player.getCurrentMediaItem().mediaId);
        player.prepare();
        player.play();
        Session.begin(app);
    }

    /** One item for each id, so the places here are Blood's places. */
    private static List<MediaSource> items(String[] songs) {
        List<MediaSource> all = new ArrayList<>(songs.length);
        for (String line : songs) {
            if (cast(line)) {
                all.add(local.createMediaSource(Podcasts.item(line)));
            } else if (line.startsWith("{")) {
                try { all.add(Sound.source(app, Order.read(line))); }
                catch (JSONException e) { all.add(local.createMediaSource(Music.song(""))); }
            } else {
                all.add(local.createMediaSource(Music.song(line)));
            }
        }
        return all;
    }

    /** Into the queue from a place on; what plays is not disturbed. */
    static void add(String[] songs, int at) {
        if (player == null) return;
        // Played to its end and stopped: more songs must not set it going.
        if (player.getPlaybackState() == Player.STATE_ENDED) player.pause();
        player.addMediaSources(at, items(songs));
    }

    /** The queue becomes these songs; what plays goes on, and those at either end of a change that stay are not made anew. */
    static void arrange(String[] songs, int at) {
        MediaItem playing = player == null ? null : player.getCurrentMediaItem();
        if (playing == null) return;
        // As in add.
        if (player.getPlaybackState() == Player.STATE_ENDED) player.pause();
        String[] now = new String[player.getMediaItemCount()];
        for (int i = 0; i < now.length; i++) now[i] = player.getMediaItemAt(i).mediaId;
        String[] next = new String[songs.length];
        for (int i = 0; i < next.length; i++) next[i] = id(songs[i]);
        for (Arrangement.Splice s : Arrangement.plan(now, player.getCurrentMediaItemIndex(), next, at)) {
            if (s.a() < s.b()) player.addMediaSources(s.to(), items(Arrays.copyOfRange(songs, s.a(), s.b())));
            if (s.from() < s.to()) player.removeMediaItems(s.from(), s.to());
        }
        // Blood did not have it: it takes the player's queue.
        if (Arrangement.place(next, playing.mediaId, at) < 0) shown();
        else tell();
    }

    private static String id(String line) {
        if (!line.startsWith("{")) return line;
        try {
            return Order.read(line).song().optString("id");
        } catch (JSONException e) {
            return "";
        }
    }

    /** To the start of the song at this place, and it plays. */
    static void jump(long at) {
        offline = null;
        failures = 0;
        if (player == null || at < 0 || at >= player.getMediaItemCount()) return;
        player.seekTo((int) at, 0);
        Util.handlePlayButtonAction(player);
    }

    /** As Blood has it: 0 off, 1 all, 2 one. */
    static void repeat(int mode) {
        repeating = mode == 1 ? Player.REPEAT_MODE_ALL : mode == 2 ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF;
        if (player != null && player.getCurrentMediaItem() != null) repeatFor(player.getCurrentMediaItem().mediaId);
    }

    private static boolean cast(String id) {
        return id.startsWith("cast:");
    }

    /** An episode never comes again by itself; the mode is back with the next music. */
    private static void repeatFor(String id) {
        player.setRepeatMode(cast(id) ? Player.REPEAT_MODE_OFF : repeating);
    }

    static void drop(int at, int count) {
        if (player == null) return;
        // All of it: what plays was deleted.
        if (at == 0 && count >= player.getMediaItemCount()) {
            clear();
            return;
        }
        // It may have come to one of them since Blood was told; what plays stays.
        player.removeMediaItems(Math.min(Math.max(at, player.getCurrentMediaItemIndex() + 1), at + count), at + count);
    }

    private static void make(Context context) {
        app = context;
        local = new DefaultMediaSourceFactory(app);
        player = new ExoPlayer.Builder(app).setMediaSourceFactory(local).build();
        player.setPreloadConfiguration(new ExoPlayer.PreloadConfiguration(5_000_000));
        // Makes way for calls, and stops when the headphones are pulled out.
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true);
        player.setHandleAudioBecomingNoisy(true);
        player.setWakeMode(C.WAKE_MODE_LOCAL);
        // Where each episode was left, and its stop at its end.
        Podcasts.follow(player);
        player.addListener(new Player.Listener() {
            @Override public void onEvents(Player p, Player.Events events) {
                tell();
            }

            @Override public void onMediaItemTransition(MediaItem song, int reason) {
                player.setWakeMode(Sound.online(song) ? C.WAKE_MODE_NETWORK : C.WAKE_MODE_LOCAL);
            }

            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_READY) {
                    offline = null;
                    failures = 0;
                }
            }

            @Override public void onPlayerError(PlaybackException error) {
                failed(error);
            }
        });
    }

    private static void failed(PlaybackException error) {
        // An episode is a file of the phone's and plays alone: nothing to wait for or pass on to.
        if (cast(player.getCurrentMediaItem().mediaId)) {
            player.pause();
            return;
        }
        Throwable cause = error.getCause();
        while (cause != null && !(cause instanceof Sound.Failure || cause instanceof Sound.Changed)) cause = cause.getCause();
        if (cause instanceof Sound.Changed) {
            player.prepare();
            return;
        }
        boolean noStream = cause instanceof Sound.Failure f && f.noStream;
        if (cause instanceof Sound.Failure f && f.offline) {
            if (waitForNetwork()) {
                if (noStream) silent();
                return;
            }
        } else offline = null;
        if (noStream) silent();
        // A file that cannot be played is passed over; the last one stops.
        // Counted, as a repeated queue has no last song to stop at.
        if (player.hasNextMediaItem() && ++failures < player.getMediaItemCount()) {
            player.seekToNextMediaItem();
            player.prepare();
        } else player.pause();
    }

    private static void silent() {
        Phone.tell(Phone.SILENT, player.getCurrentMediaItem().mediaId.getBytes(StandardCharsets.UTF_8));
    }

    /** A second offline song stops on the first one, even if the queue changed underneath it. */
    private static boolean waitForNetwork() {
        Timeline timeline = player.getCurrentTimeline();
        Timeline.Window window = new Timeline.Window();
        if (offline == null) {
            if (Sound.disconnected(app) || !player.hasNextMediaItem()) {
                player.pause();
                return true;
            }
            offline = timeline.getWindow(player.getCurrentMediaItemIndex(), window).uid;
            offlineMs = player.getCurrentPosition();
            return false;
        }
        player.pause();
        for (int i = 0; i < timeline.getWindowCount(); i++) {
            if (offline.equals(timeline.getWindow(i, window).uid)) {
                player.seekTo(i, offlineMs);
                break;
            }
        }
        offline = null;
        return true;
    }

    static void toggle() {
        offline = null;
        failures = 0;
        if (player != null) Util.handlePlayPauseButtonAction(player);
    }

    static void next() {
        offline = null;
        failures = 0;
        if (player == null) return;
        // Repeating one, the last song's next is lit but leads nowhere for the player.
        if (player.getRepeatMode() == Player.REPEAT_MODE_ONE && !player.hasNextMediaItem()) player.seekTo(0, 0);
        else player.seekToNext();
    }

    /** To the start of the song, or within its first three seconds to the one before. */
    static void previous() {
        offline = null;
        failures = 0;
        if (player != null) player.seekToPrevious();
    }

    static void seek(long ms) {
        if (player != null) player.seekTo(ms);
    }

    /** Nothing is left to play: the player stops, its notification goes, and NOW says there is nothing. */
    private static void clear() {
        offline = null;
        failures = 0;
        player.stop();
        player.clearMediaItems();
    }

    /** Swiped away from the recent apps while nothing plays. */
    static void end() {
        main.removeCallbacks(telling);
        if (player != null) player.release();
        player = null;
        offline = null;
        failures = 0;
    }

    /** The music was read anew: a song no longer on the phone is passed over, as the screen has no name for it. */
    static void read() {
        // Counted, as a repeated queue of songs that are all gone would go round for ever.
        int left = player == null ? 0 : player.getMediaItemCount();
        while (player != null && player.getCurrentMediaItem() != null && !Sound.online(player.getCurrentMediaItem())
                && !Music.has(player.getCurrentMediaItem().mediaId) && !Podcasts.has(player.getCurrentMediaItem().mediaId)) {
            if (!player.hasNextMediaItem() || --left <= 0) {
                player.stop();
                player.clearMediaItems();
                break;
            }
            player.seekToNextMediaItem();
        }
        shown();
    }

    /** A screen drawn anew knows the phone's songs, but not the queue an older screen made, nor its online songs. */
    static void shown() {
        if (player == null) return;
        JSONArray queue = new JSONArray(), songs = new JSONArray();
        for (int i = 0; i < player.getMediaItemCount(); i++) {
            MediaItem item = player.getMediaItemAt(i);
            queue.put(item.mediaId);
            if (Sound.online(item)) songs.put(item.localConfiguration.tag);
        }
        String repeat = repeating == Player.REPEAT_MODE_ALL ? "All" : repeating == Player.REPEAT_MODE_ONE ? "One" : "Off";
        try {
            JSONObject queued = new JSONObject().put("queue", queue).put("songs", songs).put("repeat", repeat);
            Phone.tell(Phone.QUEUED, queued.toString().getBytes(StandardCharsets.UTF_8));
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
        tell();
    }

    /** From any thread: something NOW says became known. */
    static void tellSoon() {
        main.post(telling);
    }

    static void tell() {
        main.removeCallbacks(telling);
        if (player == null) return;
        MediaItem song = player.getCurrentMediaItem();
        if (song == null) {
            // All zeros and no id: nothing plays.
            Phone.tell(Phone.NOW, new byte[28]);
            return;
        }
        long length = player.getDuration();
        boolean on = !Util.shouldShowPlayButton(player);
        boolean waits = player.getPlayWhenReady() && player.getPlaybackState() == Player.STATE_BUFFERING;
        byte[] id = song.mediaId.getBytes(StandardCharsets.UTF_8);
        byte[] source = Sound.from(song).getBytes(StandardCharsets.UTF_8);
        // Its length has one byte: a longer name is cut between two letters.
        int named = Math.min(source.length, 255);
        while (named < source.length && (source[named] & 0xC0) == 0x80) named--;
        // Nothing comes after it; one repeated comes again, and `hasNextMediaItem` does not count that.
        boolean last = player.getRepeatMode() != Player.REPEAT_MODE_ONE && !player.hasNextMediaItem();
        Phone.tell(Phone.NOW, ByteBuffer.allocate(28 + named + id.length).order(ByteOrder.LITTLE_ENDIAN).putLong(player.getCurrentMediaItemIndex())
                .putLong(Math.max(0, player.getCurrentPosition())).putLong(length == C.TIME_UNSET ? 0 : length)
                .put((byte) (on ? 1 : 0)).put((byte) (last ? 1 : 0)).put((byte) (waits ? 1 : 0))
                .put((byte) named).put(source, 0, named).put(id).array());
        if (player.isPlaying()) main.postDelayed(telling, TELL_MS);
    }
}
