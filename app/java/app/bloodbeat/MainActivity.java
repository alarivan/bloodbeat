package app.bloodbeat;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Region;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.widget.FrameLayout;

import org.bloodlang.ui.BloodView;

/** The window; everything in it is drawn by Blood. */
public final class MainActivity extends Activity {
    static {
        System.loadLibrary("bloodbeat");
    }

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
    }

    /** Read again each time it is shown: songs may have come or gone. */
    @Override protected void onStart() {
        super.onStart();
        // Not before it is attached: Blood is not there to be told.
        screen.post(() -> Music.read(getApplicationContext()));
    }

    /** Android's own list of folders: what is chosen there is all the app may see. */
    void ask() {
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).putExtra(DocumentsContract.EXTRA_INITIAL_URI,
                DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Music")), 0);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (result == RESULT_OK && data != null && data.getData() != null) Music.choose(getApplicationContext(), data.getData());
    }

    @Override protected void onDestroy() {
        Phone.gone(this);
        super.onDestroy();
    }
}
