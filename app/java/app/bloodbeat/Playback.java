package app.bloodbeat;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.Util;
import androidx.media3.exoplayer.ExoPlayer;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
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

    private Playback() {}

    static ExoPlayer player() {
        return player;
    }

    static void start(Context app, long[] songs, int at) {
        List<MediaItem> queue = new ArrayList<>(songs.length);
        int from = 0;
        for (int i = 0; i < songs.length; i++) {
            if (i == at) from = queue.size();
            MediaItem song = Music.song(songs[i]);
            if (song != null) queue.add(song);
        }
        if (queue.isEmpty()) return;
        if (player == null) make(app);
        player.setMediaItems(queue, from, 0);
        player.prepare();
        player.play();
        Session.begin(app);
    }

    private static void make(Context app) {
        player = new ExoPlayer.Builder(app).build();
        // Makes way for calls, and stops when the headphones are pulled out.
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true);
        player.setHandleAudioBecomingNoisy(true);
        player.setWakeMode(C.WAKE_MODE_LOCAL);
        player.addListener(new Player.Listener() {
            @Override public void onEvents(Player p, Player.Events events) {
                tell();
            }

            // A file that cannot be played is passed over; the last one stops.
            @Override public void onPlayerError(PlaybackException error) {
                if (!player.hasNextMediaItem()) return;
                player.seekToNextMediaItem();
                player.prepare();
            }
        });
    }

    static void toggle() {
        if (player != null) Util.handlePlayPauseButtonAction(player);
    }

    static void next() {
        if (player != null) player.seekToNext();
    }

    /** To the start of the song, or within its first three seconds to the one before. */
    static void previous() {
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
    }

    static void tell() {
        main.removeCallbacks(telling);
        MediaItem song = player == null ? null : player.getCurrentMediaItem();
        if (song == null) return;
        long length = player.getDuration();
        boolean on = !Util.shouldShowPlayButton(player);
        Phone.tell(Phone.NOW, ByteBuffer.allocate(26).order(ByteOrder.LITTLE_ENDIAN).putLong(Long.parseLong(song.mediaId))
                .putLong(Math.max(0, player.getCurrentPosition())).putLong(length == C.TIME_UNSET ? 0 : length)
                .put((byte) (on ? 1 : 0)).put((byte) (player.hasNextMediaItem() ? 0 : 1)).array());
        if (player.isPlaying()) main.postDelayed(telling, TELL_MS);
    }
}
