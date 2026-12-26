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

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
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

    private Playback() {}

    static ExoPlayer player() {
        return player;
    }

    static void start(Context context, String[] songs, int at) {
        if (player == null) make(context);
        offline = null;
        player.setMediaSources(items(songs), at, 0);
        player.prepare();
        player.play();
        Session.begin(app);
    }

    /** One item for each id, so the places here are Blood's places. */
    private static List<MediaSource> items(String[] songs) {
        List<MediaSource> all = new ArrayList<>(songs.length);
        for (String line : songs) {
            if (line.startsWith("{")) {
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

    static void drop(int at, int count) {
        if (player == null) return;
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
        player.addListener(new Player.Listener() {
            @Override public void onEvents(Player p, Player.Events events) {
                tell();
            }

            @Override public void onMediaItemTransition(MediaItem song, int reason) {
                player.setWakeMode(Sound.online(song) ? C.WAKE_MODE_NETWORK : C.WAKE_MODE_LOCAL);
            }

            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_READY) offline = null;
            }

            @Override public void onPlayerError(PlaybackException error) {
                failed(error);
            }
        });
    }

    private static void failed(PlaybackException error) {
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
        if (player.hasNextMediaItem()) {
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
        if (player != null) Util.handlePlayPauseButtonAction(player);
    }

    static void next() {
        offline = null;
        if (player != null) player.seekToNext();
    }

    /** To the start of the song, or within its first three seconds to the one before. */
    static void previous() {
        offline = null;
        if (player != null) player.seekToPrevious();
    }

    static void seek(long ms) {
        if (player != null) player.seekTo(ms);
    }

    /** Swiped away from the recent apps while nothing plays. */
    static void end() {
        main.removeCallbacks(telling);
        if (player != null) player.release();
        player = null;
        offline = null;
    }

    /** The music was read anew: a song no longer on the phone is passed over, as the screen has no name for it. */
    static void read() {
        while (player != null && player.getCurrentMediaItem() != null && !Sound.online(player.getCurrentMediaItem())
                && !Music.has(player.getCurrentMediaItem().mediaId)) {
            if (!player.hasNextMediaItem()) {
                player.stop();
                player.clearMediaItems();
                break;
            }
            player.seekToNextMediaItem();
        }
        shown();
    }

    /** A screen drawn anew knows the phone's songs, but not the online ones an older screen queued. */
    static void shown() {
        if (player == null) return;
        JSONArray songs = new JSONArray();
        for (int i = 0; i < player.getMediaItemCount(); i++) {
            MediaItem item = player.getMediaItemAt(i);
            if (Sound.online(item)) songs.put(item.localConfiguration.tag);
        }
        if (songs.length() > 0) Phone.tell(Phone.QUEUED, songs.toString().getBytes(StandardCharsets.UTF_8));
        tell();
    }

    static void tell() {
        main.removeCallbacks(telling);
        MediaItem song = player == null ? null : player.getCurrentMediaItem();
        if (song == null) return;
        long length = player.getDuration();
        boolean on = !Util.shouldShowPlayButton(player);
        boolean waits = player.getPlayWhenReady() && player.getPlaybackState() == Player.STATE_BUFFERING;
        byte[] id = song.mediaId.getBytes(StandardCharsets.UTF_8);
        byte[] source = Sound.from(song).getBytes(StandardCharsets.UTF_8);
        // Its length has one byte.
        if (source.length > 255) source = new byte[0];
        Phone.tell(Phone.NOW, ByteBuffer.allocate(28 + source.length + id.length).order(ByteOrder.LITTLE_ENDIAN).putLong(player.getCurrentMediaItemIndex())
                .putLong(Math.max(0, player.getCurrentPosition())).putLong(length == C.TIME_UNSET ? 0 : length)
                .put((byte) (on ? 1 : 0)).put((byte) (player.hasNextMediaItem() ? 0 : 1)).put((byte) (waits ? 1 : 0))
                .put((byte) source.length).put(source).put(id).array());
        if (player.isPlaying()) main.postDelayed(telling, TELL_MS);
    }
}
