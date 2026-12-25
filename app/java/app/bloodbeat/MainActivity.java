package app.bloodbeat;

import android.app.Activity;
import android.os.Bundle;

import org.bloodlang.ui.BloodView;

/** The window; everything in it is drawn by Blood. */
public final class MainActivity extends Activity {
    static {
        System.loadLibrary("bloodbeat");
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        BloodView screen = new BloodView(this);
        // Android hands it its snapshot back by this.
        screen.setId(R.id.screen);
        screen.setDarkStatusBarIcons(false);
        getWindow().setDecorFitsSystemWindows(false);
        Covers.shownOn(screen, getCacheDir());
        setContentView(screen);
    }
}
