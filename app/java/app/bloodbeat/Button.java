package app.bloodbeat;

import android.content.Context;
import android.content.Intent;

import androidx.media3.session.MediaButtonReceiver;

/** Play of a headset or a car while the app is not running. The queue stands again first: without one nothing is started. */
public final class Button extends MediaButtonReceiver {
    @Override protected boolean shouldStartForegroundService(Context context, Intent intent) {
        Playback.restoreAway(context);
        return Playback.player() != null;
    }
}
