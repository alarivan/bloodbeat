package app.bloodbeat;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;

import androidx.annotation.OptIn;
import androidx.media3.common.ForwardingSimpleBasePlayer;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.session.CacheBitmapLoader;
import androidx.media3.session.MediaLibraryService;
import androidx.media3.session.MediaSession;

import com.google.common.collect.ImmutableList;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

/**
 * Keeps the music going outside the app, with its notification, the lock screen's controls and the buttons of headsets.
 * A library service only so that Android's media controls offer it again after a restart of the phone.
 */
public final class Session extends MediaLibraryService {
    private MediaLibrarySession session;

    /** Other apps may not look into the queue; the system, headsets, cars and the notification may. */
    private final MediaLibrarySession.Callback callback = new MediaLibrarySession.Callback() {
        @Override public ListenableFuture<MediaSession.ConnectionResult> onConnectAsync(MediaSession to, MediaSession.ControllerInfo from) {
            boolean known = from.isTrusted() || from.getPackageName().equals(getPackageName());
            return Futures.immediateFuture(known ? new MediaSession.ConnectionResult.AcceptedResultBuilder(to, from).build()
                    : MediaSession.ConnectionResult.reject());
        }

        /** Asked after a restart, for what the media controls show before it is played. */
        @Override public ListenableFuture<MediaSession.MediaItemsWithStartPosition> onPlaybackResumption(MediaSession of,
                MediaSession.ControllerInfo from, boolean forPlayback) {
            Player player = of.getPlayer();
            MediaItem item = player.getCurrentMediaItem();
            if (item == null) return Futures.immediateFailedFuture(new UnsupportedOperationException());
            // A library's items say what they are.
            MediaItem said = item.buildUpon().setMediaMetadata(item.mediaMetadata.buildUpon().setIsBrowsable(false).setIsPlayable(true).build()).build();
            return Futures.immediateFuture(new MediaSession.MediaItemsWithStartPosition(ImmutableList.of(said), 0, player.getCurrentPosition()));
        }
    };

    static void begin(Context context) {
        context.startService(new Intent(context, Session.class));
    }

    @Override public void onCreate() {
        super.onCreate();
        // A process started anew takes up the queue that was left.
        Playback.restore(this);
        open();
    }

    /** The session, once there is a player: a service only bound may have been made before there was one. */
    private void open() {
        if (session != null || Playback.player() == null) return;
        PendingIntent back = PendingIntent.getActivity(this, 0, getPackageManager().getLaunchIntentForPackage(getPackageName()), PendingIntent.FLAG_IMMUTABLE);
        session = new MediaLibrarySession.Builder(this, outside(Playback.player()), callback).setSessionActivity(back)
                .setBitmapLoader(new CacheBitmapLoader(Covers.forSession(this))).build();
        // One that stands paused and was not played yet is in the controls too.
        setShowNotificationForIdlePlayer(SHOW_NOTIFICATION_FOR_IDLE_PLAYER_ALWAYS);
        addSession(session);
    }

    /** As headsets, the notification and the lock screen have it: their next is the screen's, {@link Playback#next}. */
    private static Player outside(Player player) {
        return new ForwardingSimpleBasePlayer(player) {
            /** Repeating one, the player has no next after the last song; the screen's leads to the first. */
            @Override protected State getState() {
                State state = super.getState();
                if (player.getRepeatMode() != Player.REPEAT_MODE_ONE || player.getMediaItemCount() == 0 || player.hasNextMediaItem()) return state;
                return state.buildUpon().setAvailableCommands(state.availableCommands.buildUpon()
                        .addAll(Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM).build()).build();
            }

            @Override protected ListenableFuture<?> handleSeek(int index, long positionMs, int command) {
                if (command != Player.COMMAND_SEEK_TO_NEXT && command != Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM) {
                    return super.handleSeek(index, positionMs, command);
                }
                Playback.next();
                return Futures.immediateVoidFuture();
            }
        };
    }

    @Override public MediaLibrarySession onGetSession(MediaSession.ControllerInfo controller) {
        return session;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        open();
        super.onStartCommand(intent, flags, startId);
        if (session == null) stopSelf();
        return START_NOT_STICKY;
    }

    @OptIn(markerClass = UnstableApi.class)
    @Override public void onTaskRemoved(Intent root) {
        // Media3's isPlaybackOngoing() can stay true after demotion. Keep only the actual foreground grace period.
        if (getForegroundServiceType() == ServiceInfo.FOREGROUND_SERVICE_TYPE_NONE) pauseAllPlayersAndStopSelf();
    }

    @Override public void onDestroy() {
        // One that was only looked at, before there was a player, has none to end.
        if (session != null) {
            session.release();
            session = null;
            Playback.end();
        }
        super.onDestroy();
    }
}
