package app.bloodbeat;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Region;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.FrameLayout;

import org.bloodlang.ui.BloodView;

/** The window; everything in it is drawn by Blood. */
public final class MainActivity extends Activity {
    static {
        System.loadLibrary("bloodbeat");
    }

    private static final String MUSIC = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;

    private BloodView screen;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        screen = new BloodView(this);
        // Android hands it its snapshot back by this.
        screen.setId(R.id.screen);
        screen.setDarkStatusBarIcons(false);
        // Android's own light over what has the keys: here it would be the whole screen.
        screen.setDefaultFocusHighlightEnabled(false);
        getWindow().setDecorFitsSystemWindows(false);
        Phone.shownOn(this, screen);
        // Blood's surface calls its whole place in the window empty, and Android then leaves out the field typed in, over it.
        FrameLayout whole = new FrameLayout(this) {
            @Override public boolean gatherTransparentRegion(Region empty) {
                empty.setEmpty();
                return true;
            }
        };
        whole.addView(screen);
        setContentView(whole);
        // Once it is attached, and ahead of the first read of the music.
        screen.post(() -> Kept.read(getApplicationContext()));
        if (!allowed()) requestPermissions(new String[] {MUSIC}, 0);
    }

    /** Read again each time it is shown: songs may have come or gone. */
    @Override protected void onStart() {
        super.onStart();
        // Not before it is attached: Blood is not there to be told.
        screen.post(allowed() ? this::read : Playback::shown);
    }

    private boolean allowed() {
        return checkSelfPermission(MUSIC) == PackageManager.PERMISSION_GRANTED;
    }

    private void read() {
        Context app = getApplicationContext();
        Kept.thread.execute(() -> {
            Music.read(app);
            // It names the song by what was read.
            runOnUiThread(Playback::read);
        });
    }

    /** Tapped where there are no songs. */
    void ask() {
        if (allowed()) read();
        else if (shouldShowRequestPermissionRationale(MUSIC)) requestPermissions(new String[] {MUSIC}, 0);
        // Refused for good: only the settings can change it.
        else startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
    }

    @Override public void onRequestPermissionsResult(int request, String[] names, int[] results) {
        if (allowed()) read();
        // After what was kept, as the music itself is.
        else screen.post(() -> Kept.thread.execute(() -> Phone.tell(Phone.MUSIC, new byte[0])));
    }

    @Override protected void onDestroy() {
        Phone.gone(this);
        super.onDestroy();
    }
}
