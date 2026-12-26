package app.bloodbeat;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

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
        getWindow().setDecorFitsSystemWindows(false);
        Phone.shownOn(this, screen);
        setContentView(screen);
        if (!allowed()) requestPermissions(new String[] {MUSIC}, 0);
    }

    /** Read again each time it is shown: songs may have come or gone. */
    @Override protected void onStart() {
        super.onStart();
        // Not before it is attached: Blood is not there to be told.
        if (allowed()) screen.post(this::read);
    }

    private boolean allowed() {
        return checkSelfPermission(MUSIC) == PackageManager.PERMISSION_GRANTED;
    }

    private void read() {
        new Thread(() -> {
            Music.read(getApplicationContext());
            // It names the song by what was read.
            runOnUiThread(Playback::tell);
        }, "music").start();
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
        else Phone.tell(Phone.MUSIC, new byte[0]);
    }

    @Override protected void onDestroy() {
        Phone.gone(this);
        super.onDestroy();
    }
}
