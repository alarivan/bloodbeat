package app.bloodbeat;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Region;
import android.net.Uri;
import android.media.MediaRouter2;
import android.os.Build;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.bloodlang.ui.BloodView;

/** The window; everything in it is drawn by Blood. */
public final class MainActivity extends Activity {
    static final String OPEN_DOWNLOADS = "app.bloodbeat.action.OPEN_DOWNLOADS";

    static {
        System.loadLibrary("bloodbeat");
    }

    private BloodView screen;
    private FrameLayout whole;
    private int normalBarsBehavior;
    /** The screen's width in dp while the keyboard is up under a window that has the keys; else 0. */
    private int typing;
    private long m3uPlaylist;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) m3uPlaylist = state.getLong("m3uPlaylist");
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

            @Override public WindowInsets onApplyWindowInsets(WindowInsets insets) {
                keyboard(insets);
                return super.onApplyWindowInsets(insets);
            }
        };
        whole.addView(screen);
        Video.on(whole);
        this.whole = whole;
        setContentView(whole);
        if (openDownloads(getIntent())) getIntent().setAction(null);
        askForNotifications();
        // Once it is attached, and ahead of the first read of the music.
        screen.post(() -> Kept.read(getApplicationContext()));
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        openDownloads(intent);
    }

    private boolean openDownloads(Intent intent) {
        if (!OPEN_DOWNLOADS.equals(intent.getAction()) || (intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return false;
        // Once attached, postEvent queues behind the toolkit's native open, even without a Surface.
        screen.post(() -> screen.postEvent(Phone.OPEN_DOWNLOADS, null));
        return true;
    }

    private void askForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        if (prefs.getBoolean("askedForNotifications", false)) return;
        prefs.edit().putBoolean("askedForNotifications", true).apply();
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 0);
        }
    }

    /** Read again each time it is shown: songs may have come or gone. */
    @Override protected void onStart() {
        super.onStart();
        // Not before it is attached: Blood is not there to be told.
        screen.post(() -> {
            Phone.today();
            Context app = getApplicationContext();
            Kept.thread.execute(() -> Downloads.of(app).shown());
            // The queue left when the app ended, in the player and in the system's controls.
            Playback.restore(getApplicationContext());
            // Started also where only a headset or the system bound it: unbinding must not end the player under the screen.
            if (Playback.player() != null) Session.begin(getApplicationContext());
            Music.read(getApplicationContext());
            Podcasts.read(getApplicationContext());
        });
    }

    private boolean up(WindowInsets insets) {
        return insets != null && insets.getInsets(WindowInsets.Type.ime()).bottom >= 96 * getResources().getDisplayMetrics().density;
    }

    /** Tells Blood when the keyboard is put away by hand: the window still has the keys and was not turned. */
    private void keyboard(WindowInsets insets) {
        int width = getResources().getConfiguration().screenWidthDp;
        if (hasWindowFocus() && up(insets)) typing = width;
        else if (typing != 0 && !insets.isVisible(WindowInsets.Type.ime())) {
            int was = typing;
            typing = 0;
            // Leaving the app hides it too, and Android may say so before it says the window lost the keys.
            screen.postDelayed(() -> {
                WindowInsets now = screen.getRootWindowInsets();
                if (hasWindowFocus() && getResources().getConfiguration().screenWidthDp == was && now != null
                        && !now.isVisible(WindowInsets.Type.ime())) Phone.tell(Phone.KEYBOARD, new byte[0]);
            }, 200);
        }
    }

    @Override public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        typing = 0;
        // It may still be up from before, with no new insets to say so.
        if (has) screen.postDelayed(() -> {
            if (hasWindowFocus() && up(screen.getRootWindowInsets())) typing = getResources().getConfiguration().screenWidthDp;
        }, 300);
    }

    void videoFullscreen(boolean on) {
        whole.setBackgroundColor(on ? Color.BLACK : Color.TRANSPARENT);
        screen.setOverVideo(on);
        WindowInsetsController bars = getWindow().getInsetsController();
        if (bars == null) return;
        if (on) {
            normalBarsBehavior = bars.getSystemBarsBehavior();
            bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            bars.hide(WindowInsets.Type.systemBars());
        } else {
            bars.show(WindowInsets.Type.systemBars());
            bars.setSystemBarsBehavior(normalBarsBehavior);
        }
    }

    /** Android's own choice of where this app's sound comes out. */
    void speaker() {
        if (Build.VERSION.SDK_INT >= 34) {
            if (MediaRouter2.getInstance(this).showSystemOutputSwitcher()) return;
        } else if (Build.VERSION.SDK_INT >= 31) {
            sendBroadcast(new Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG").setPackage("com.android.systemui")
                    .putExtra("package_name", getPackageName()));
            return;
        } else if (opened(new Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
                .putExtra("com.android.settings.panel.extra.PACKAGE_NAME", getPackageName()))) return;
        opened(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
    }

    private boolean opened(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    /** Android's own list of folders: what is chosen there is all the app may see. */
    void ask() {
        startActivityForResult(folders(Music.tree(this), "primary:Music"), 0);
    }

    /** The podcasts' folder; written to, as episodes are deleted from it. */
    void askPodcasts() {
        startActivityForResult(folders(Podcasts.tree(this), "primary:Podcasts").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION), 1);
    }

    void askBackup(boolean export) {
        document(export ? BackupFiles.EXPORT : BackupFiles.RESTORE, export ? "application/json" : "*/*",
                export ? "bloodbeat-backup.json" : null);
    }

    void askM3u(long playlist) {
        m3uPlaylist = playlist;
        if (playlist == 0) document(BackupFiles.IMPORT_M3U, "*/*", null);
        else document(BackupFiles.EXPORT_M3U, "application/vnd.apple.mpegurl", "bloodbeat-playlist.m3u8");
    }

    private void document(int request, String mime, String name) {
        Intent picker = new Intent(name == null ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType(mime);
        if (name != null) picker.putExtra(Intent.EXTRA_TITLE, name);
        try {
            startActivityForResult(picker, request);
        } catch (ActivityNotFoundException e) {
            BackupFiles.notice(this, "No file picker is available.");
        }
    }

    /** The list, open at the folder already chosen, so that it can be seen to have been taken; else at the usual one. */
    private static Intent folders(Uri chosen, String usual) {
        Uri at = chosen == null ? DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", usual)
                : DocumentsContract.buildDocumentUriUsingTree(chosen, DocumentsContract.getTreeDocumentId(chosen));
        return new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).putExtra(DocumentsContract.EXTRA_INITIAL_URI, at);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putLong("m3uPlaylist", m3uPlaylist);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == BackupFiles.EXPORT_M3U) {
            long playlist = m3uPlaylist;
            m3uPlaylist = 0;
            if (result == RESULT_OK && data != null && data.getData() != null && playlist != 0) {
                BackupFiles.exportM3u(getApplicationContext(), data.getData(), playlist);
            }
            return;
        }
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        // The music leaves out what is the podcasts'.
        if (request == 0) Music.choose(getApplicationContext(), data.getData());
        else if (request == 1) {
            if (Podcasts.choose(getApplicationContext(), data)) Music.read(getApplicationContext());
            else Toast.makeText(this, "That folder holds your music. Choose one with only podcasts.", Toast.LENGTH_LONG).show();
        } else if (request == BackupFiles.EXPORT) BackupFiles.export(getApplicationContext(), data.getData());
        else if (request == BackupFiles.RESTORE) BackupFiles.preview(this, data.getData());
        else if (request == BackupFiles.IMPORT_M3U) BackupFiles.importM3u(getApplicationContext(), data.getData());
    }

    @Override protected void onDestroy() {
        Video.gone(whole);
        Phone.gone(this);
        super.onDestroy();
    }
}
