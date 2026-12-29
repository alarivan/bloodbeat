package app.bloodbeat;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.OptIn;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.Timeline;
import androidx.media3.common.Tracks;
import androidx.media3.common.util.UnstableApi;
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
    private static final int NOW_HEADER_BYTES = 62;
    /** How often a playing song's place is written down. */
    private static final long KEEP_MS = 10_000;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final Runnable telling = Playback::tell, keeping = Playback::keepQueue;
    private static long kept;
    private static long sleepUntil;
    private static boolean sleepAtEnd;
    /** Blood's last playback command stamp; NOW says it back after the command, so older reports are let go. */
    private static long asked;
    /** The song that stood when the queue was taken up, and its length then: the player has it only once it is prepared. */
    private static String stoodId = "";
    private static long stoodLength;
    /** The queue taken up had been played to its end; its last song stands at its start. */
    private static boolean stoodEnded;
    /** A queue was taken up that may hold what has gone since: it leaves once its folder is read. */
    private static boolean staleSongs, staleCasts;
    /** The queue is being taken up: what is written down stays as it is until something changes it. */
    private static boolean taking;
    private static ExoPlayer player;
    private static TrackAudio audio;
    private static Context app;
    private static DefaultMediaSourceFactory local;
    /** Kept for a player made later. */
    private static int repeating = Player.REPEAT_MODE_OFF;
    /** The queue's order from before Blood shuffled it, for a screen made later; empty when it is not shuffled. */
    private static String[] unshuffled = {};

    private Playback() {}

    static ExoPlayer player() {
        return player;
    }

    static void unshuffled(String[] ids) {
        unshuffled = ids;
        keepSoon();
    }

    /**
     * The queue that was left when the app ended, paused where it was. Nothing is prepared: no song is asked for, and
     * nothing sounds, until Play. Main thread only.
     */
    static void restore(Context context) {
        if (player != null) return;
        Context on = context.getApplicationContext();
        Resume.Saved saved = Resume.read(on);
        if (saved == null) return;
        boolean phones = Music.standIn(on, saved.songs());
        JSONArray online = new JSONArray();
        for (int i = 0; i < saved.songs().length(); i++) {
            JSONObject song = saved.songs().optJSONObject(i);
            String id = song.optString("id");
            if (!cast(id) && !id.startsWith("phone:")) online.put(song);
        }
        // Asked only of the sources that are on now, with the key there is now.
        String[] orders = online.length() == 0 ? new String[0] : Talks.renewed(Kept.now(on), online.toString().getBytes(StandardCharsets.UTF_8));
        List<String> lines = new ArrayList<>(), ids = new ArrayList<>();
        int next = 0;
        for (int i = 0; i < saved.songs().length(); i++) {
            JSONObject song = saved.songs().optJSONObject(i);
            String id = song.optString("id"), line = id;
            if (cast(id)) {
                if (!Podcasts.standIn(on, id, song.optString("title"), song.optString("artist"))) continue;
            } else if (id.startsWith("phone:")) {
                if (!phones) continue;
            } else {
                if (next >= orders.length) continue;
                line = orders[next++];
            }
            lines.add(line);
            ids.add(id);
        }
        if (lines.isEmpty()) return;
        String[] all = ids.toArray(new String[0]);
        int at = Arrangement.place(all, saved.id(), saved.at());
        long ms = saved.ms();
        if (at < 0) {
            at = Math.max(0, Math.min(saved.at(), all.length - 1));
            ms = 0;
        }
        // Played to its end: Play begins it again, as it would have without the restart.
        stoodEnded = saved.length() > 0 && ms >= saved.length() && at == all.length - 1;
        if (saved.length() > 0 && ms >= saved.length()) ms = 0;
        make(on);
        unshuffled = saved.order();
        repeating = saved.repeat();
        stoodId = all[at];
        stoodLength = all[at].equals(saved.id()) ? saved.length() : 0;
        staleSongs = staleCasts = true;
        taking = true;
        // An episode goes on from its own mark, which `Podcasts.follow` seeks to.
        player.setMediaSources(items(lines.toArray(new String[0])), at, cast(all[at]) ? 0 : ms);
        taking = false;
        repeatFor(all[at]);
    }

    static void start(Context context, String[] songs, int at, String[] order) {
        if (player == null) make(context);
        stopAtEnd(false);
        unshuffled = order;
        Sound.forgetPassed();
        audio.clear();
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
        if (player == null || at < 0 || at >= player.getMediaItemCount()) return;
        stopAtEnd(false);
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

    @OptIn(markerClass = UnstableApi.class)
    private static void make(Context context) {
        app = context;
        local = new DefaultMediaSourceFactory(app);
        TrackAudio selection = new TrackAudio();
        audio = selection;
        player = new ExoPlayer.Builder(app, Eye.factory(app)).setMediaSourceFactory(local).setAnalyticsCollector(selection).build();
        player.setPreloadConfiguration(new ExoPlayer.PreloadConfiguration(5_000_000));
        // Makes way for calls, and stops when the headphones are pulled out.
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true);
        player.setHandleAudioBecomingNoisy(true);
        player.setWakeMode(C.WAKE_MODE_LOCAL);
        // Where each episode was left, and its stop at its end.
        Podcasts.follow(player);
        player.addListener(new Player.Listener() {
            @Override public void onEvents(Player p, Player.Events events) {
                if (p.getPlaybackState() == Player.STATE_IDLE) selection.clear();
                else if (events.containsAny(Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_TRACKS_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_TIMELINE_CHANGED)) selection.changed();
                if (events.containsAny(Player.EVENT_PLAY_WHEN_READY_CHANGED, Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_REPEAT_MODE_CHANGED)) keepPlace();
                tell();
                Video.show();
            }

            @Override public void onTimelineChanged(Timeline timeline, int reason) {
                if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED && !taking) keepSoon();
            }

            // Without a screen the folders are read once it is played, not for every look at the queue.
            @Override public void onPlayWhenReadyChanged(boolean play, int reason) {
                if (sleepAtEnd && !play && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) stopAtEnd(false);
                if (play && staleSongs && Phone.screenless()) {
                    Music.read(app);
                    Podcasts.read(app);
                }
            }

            @Override public void onMediaItemTransition(MediaItem song, int reason) {
                stopAtEnd(false);
                // An episode may stand before or after music in one queue.
                if (song != null) repeatFor(song.mediaId);
                player.setWakeMode(Sound.online(song) ? C.WAKE_MODE_NETWORK : C.WAKE_MODE_LOCAL);
            }

            @Override public void onPlayerError(PlaybackException error) {
                failed(error);
            }
        });
    }

    /**
     * It stops on the song that failed: nothing else is asked for in its place, and the screen says which it was. Play
     * tries it again.
     */
    private static void failed(PlaybackException error) {
        audio.clear();
        boolean changed = false;
        for (Throwable cause = error.getCause(); cause != null; cause = cause.getCause()) changed |= cause instanceof Sound.Changed;
        int code = error.errorCode;
        // A lost connection or audio output failure says nothing about the file.
        boolean file = code == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
                || code == PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE
                || code == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
                || code == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE
                || code >= PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED && code < PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED;
        // Only the address was old: the same song again. Or TorBox's file would not play: the song's own source is next,
        // by itself, which is the order he gave.
        if (changed || file && !Sound.disconnected(app) && Sound.passTorbox(app, player.getCurrentMediaItem())) {
            player.prepare();
            return;
        }
        player.pause();
        Phone.tell(Phone.SILENT, player.getCurrentMediaItem().mediaId.getBytes(StandardCharsets.UTF_8));
    }

    static void toggle() {
        if (player != null) Util.handlePlayPauseButtonAction(player);
    }

    // 0 turns it off, 1 stops at this item's end, otherwise the value is one plus the duration in ms.
    static void sleepTimer(long value) {
        if (player == null || player.getCurrentMediaItem() == null) return;
        sleepUntil = value > 1 ? SystemClock.elapsedRealtime() + value - 1 : 0;
        stopAtEnd(value == 1);
        tell();
    }

    /** Media3 holds the current window until Play, even when it could repeat or advance. Episodes already do this. */
    @OptIn(markerClass = UnstableApi.class)
    private static void stopAtEnd(boolean on) {
        sleepAtEnd = on;
        MediaItem item = player.getCurrentMediaItem();
        player.setPauseAtEndOfMediaItems(on || item != null && cast(item.mediaId));
    }

    static void next() {
        if (player == null) return;
        // Repeating one, the last song's next is lit but leads nowhere for the player.
        if (player.getRepeatMode() == Player.REPEAT_MODE_ONE && !player.hasNextMediaItem()) {
            stopAtEnd(false);
            player.seekTo(0, 0);
        } else player.seekToNext();
    }

    /** To the start of the song, or within its first three seconds to the one before. */
    static void previous() {
        if (player != null) player.seekToPrevious();
    }

    static void seek(long ms) {
        if (player != null) player.seekTo(ms);
    }

    static void asked(long stamp) {
        asked = stamp;
        tell();
    }

    /** Nothing is left to play: the player stops, its notification goes, and NOW says there is nothing. */
    private static void clear() {
        sleepUntil = 0;
        stopAtEnd(false);
        unshuffled = new String[0];
        player.stop();
        player.clearMediaItems();
    }

    /** One write of the queue for all the changes made to it at once. */
    private static void keepSoon() {
        main.removeCallbacks(keeping);
        main.post(keeping);
    }

    private static void keepQueue() {
        if (player == null) return;
        Resume.queue(app, player, unshuffled);
        keepPlace();
    }

    private static void keepPlace() {
        if (player == null || player.getCurrentMediaItem() == null) return;
        kept = SystemClock.elapsedRealtime();
        String id = player.getCurrentMediaItem().mediaId;
        Resume.place(app, player.getCurrentMediaItemIndex(), id, Math.max(0, player.getCurrentPosition()), length(id), repeating);
    }

    /** 0 when it is not known. */
    private static long length(String id) {
        long length = player.getDuration();
        if (length != C.TIME_UNSET) return length;
        return id.equals(stoodId) ? stoodLength : 0;
    }

    /** Save the queue's place when the session ends. */
    static void end() {
        main.removeCallbacks(telling);
        if (main.hasCallbacks(keeping)) keepQueue();
        else keepPlace();
        main.removeCallbacks(keeping);
        if (player != null) player.release();
        player = null;
        audio = null;
        sleepUntil = 0;
        sleepAtEnd = false;
        unshuffled = new String[0];
    }

    /** The music was read anew: a song no longer on the phone is passed over, as the screen has no name for it. */
    static void read() {
        if (staleSongs) {
            staleSongs = false;
            leave(false);
        }
        // Counted, as a repeated queue of songs that are all gone would go round for ever.
        int left = player == null ? 0 : player.getMediaItemCount();
        while (player != null && player.getCurrentMediaItem() != null && gone(player.getCurrentMediaItem())) {
            if (!player.hasNextMediaItem() || --left <= 0) {
                clear();
                break;
            }
            player.seekToNextMediaItem();
        }
        shown();
    }

    /** The podcasts' folder was read. */
    static void listed() {
        if (!staleCasts) return;
        staleCasts = false;
        leave(true);
        shown();
    }

    /** What went while the app was off leaves a queue taken up; the rest stays, also when what stands was the last. */
    private static void leave(boolean casts) {
        if (player == null) return;
        int stands = player.getCurrentMediaItemIndex();
        for (int i = player.getMediaItemCount() - 1; i >= 0; i--) {
            MediaItem item = player.getMediaItemAt(i);
            if (i != stands && cast(item.mediaId) == casts && gone(item)) player.removeMediaItem(i);
        }
        MediaItem item = player.getCurrentMediaItem();
        if (item == null || cast(item.mediaId) != casts || !gone(item)) return;
        int at = player.getCurrentMediaItemIndex(), count = player.getMediaItemCount();
        if (count == 1) {
            clear();
            return;
        }
        // Of the last one, the one before takes the place.
        if (at == count - 1) player.seekTo(at - 1, 0);
        player.removeMediaItem(at);
    }

    private static boolean gone(MediaItem item) {
        return cast(item.mediaId) ? Podcasts.gone(item.mediaId) : !Sound.online(item) && !Music.has(item.mediaId);
    }

    /** A screen drawn anew knows the phone's songs, but not the queue an older screen made, nor its online songs. */
    static void shown() {
        if (player == null) return;
        JSONArray queue = new JSONArray(), songs = new JSONArray();
        for (int i = 0; i < player.getMediaItemCount(); i++) {
            MediaItem item = player.getMediaItemAt(i);
            queue.put(item.mediaId);
            if (Sound.online(item)) songs.put(Sound.song(item));
        }
        String repeat = repeating == Player.REPEAT_MODE_ALL ? "All" : repeating == Player.REPEAT_MODE_ONE ? "One" : "Off";
        try {
            JSONObject queued = new JSONObject().put("queue", queue).put("songs", songs).put("repeat", repeat)
                    .put("order", new JSONArray(Arrays.asList(unshuffled)));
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
        if (player == null) return;
        long now = SystemClock.elapsedRealtime();
        long sleepLeft = sleepUntil == 0 ? 0 : sleepUntil - now;
        if (sleepUntil != 0 && sleepLeft <= 0) {
            sleepUntil = 0;
            player.pause();
        }
        main.removeCallbacks(telling);
        MediaItem song = player.getCurrentMediaItem();
        if (song == null) {
            // No id: nothing plays.
            Phone.tell(Phone.NOW, ByteBuffer.allocate(NOW_HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN).putLong(32, asked).array());
            return;
        }
        boolean on = !Util.shouldShowPlayButton(player);
        int state = player.getPlaybackState();
        boolean waits = player.getPlayWhenReady() && state == Player.STATE_BUFFERING;
        Tracks tracks = player.getCurrentTracks();
        // Media3 can retain its previous selection while it stops or prepares a replacement after an error.
        TrackAudio.Details details = state == Player.STATE_READY ? audio.selected(tracks) : TrackAudio.NONE;
        byte[] codec = details.codec();
        byte[] id = song.mediaId.getBytes(StandardCharsets.UTF_8);
        byte[] source = Sound.from(song).getBytes(StandardCharsets.UTF_8);
        // Its length has one byte: a longer name is cut between two letters.
        int named = Math.min(source.length, 255);
        while (named < source.length && (source[named] & 0xC0) == 0x80) named--;
        // Nothing comes after it; one repeated comes again, and `hasNextMediaItem` does not count that.
        // Or it had come there when it was written down, and nothing was done with it since.
        if (state != Player.STATE_IDLE) stoodEnded = false;
        boolean ended = state == Player.STATE_ENDED || stoodEnded && state == Player.STATE_IDLE
                && !player.hasNextMediaItem() && player.getCurrentPosition() == 0;
        boolean last = player.getRepeatMode() != Player.REPEAT_MODE_ONE && !player.hasNextMediaItem();
        Phone.tell(Phone.NOW, ByteBuffer.allocate(NOW_HEADER_BYTES + named + codec.length + id.length).order(ByteOrder.LITTLE_ENDIAN).putLong(player.getCurrentMediaItemIndex())
                .putLong(Math.max(0, player.getCurrentPosition())).putLong(length(song.mediaId))
                // Whether it has a picture, decoded or not, rides with whether it plays.
                .put((byte) ((on ? 1 : 0) | (tracks.containsType(C.TRACK_TYPE_VIDEO) ? 2 : 0) | (player.isPlaying() ? 4 : 0) | (ended ? 8 : 0)))
                .put((byte) (last ? 1 : 0)).put((byte) (waits ? 1 : 0))
                .put((byte) named).putFloat(player.getPlaybackParameters().speed).putLong(asked)
                .putLong(sleepAtEnd ? 1 : sleepLeft > 0 ? sleepLeft + 1 : 0)
                .putInt(details.depth()).putInt(details.rate()).putInt(details.channels())
                .put((byte) (details.lossless() ? 1 : 0)).put((byte) codec.length)
                .put(source, 0, named).put(codec).put(id).array());
        boolean playing = player.isPlaying();
        if (playing && now - kept >= KEEP_MS) keepPlace();
        if (playing || sleepLeft > 0) {
            long delay = playing ? TELL_MS : 1_000;
            main.postDelayed(telling, sleepLeft > 0 ? Math.min(delay, sleepLeft) : delay);
        }
    }
}
