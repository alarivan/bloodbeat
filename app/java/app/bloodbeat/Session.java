package app.bloodbeat;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.media3.common.ForwardingSimpleBasePlayer;
import androidx.media3.common.Player;
import androidx.media3.common.util.Util;
import androidx.media3.session.CacheBitmapLoader;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;

import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

/** Keeps the music going outside the app, with its notification, the lock screen's controls and the buttons of headsets. */
public final class Session extends MediaSessionService {
    private MediaSession session;

    static void begin(Context context) {
        context.startService(new Intent(context, Session.class));
    }

    @Override public void onCreate() {
        super.onCreate();
        // A process started anew has no music to go on with.
        if (Playback.player() == null) return;
        PendingIntent back = PendingIntent.getActivity(this, 0, getPackageManager().getLaunchIntentForPackage(getPackageName()), PendingIntent.FLAG_IMMUTABLE);
        session = new MediaSession.Builder(this, outside(Playback.player())).setSessionActivity(back)
                .setBitmapLoader(new CacheBitmapLoader(Covers.forSession(this))).build();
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

    @Override public MediaSession onGetSession(MediaSession.ControllerInfo controller) {
        return session;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        if (session == null) stopSelf();
        return START_NOT_STICKY;
    }

    /**
     * Swiped away from the recent apps: playing music goes on, paused music ends. A song still loading, or held back by a
     * call, is playing.
     */
    @Override public void onTaskRemoved(Intent root) {
        if (Util.shouldShowPlayButton(Playback.player(), false)) stopSelf();
    }

    @Override public void onDestroy() {
        if (session != null) session.release();
        session = null;
        Playback.end();
        super.onDestroy();
    }
}
