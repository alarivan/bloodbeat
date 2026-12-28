package app.bloodbeat;

import android.app.AlertDialog;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Android document access only; Blood owns the file format and validates the restore. */
final class BackupFiles {
    static final int EXPORT = 2, RESTORE = 3;
    private static final int LIMIT = 16 * 1024 * 1024;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService documents = Executors.newSingleThreadExecutor();
    private static final String UNCHANGED = "Nothing was changed.";

    private BackupFiles() {}

    static void export(Context app, Uri target) {
        Kept.thread.execute(() -> {
            byte[] data = Kept.backup(app);
            if (data == null) {
                notice(app, "Could not prepare a backup without private source details, or the library could not be read.");
            } else if (data.length > LIMIT) {
                notice(app, "This library is too large for a backup file (16 MiB limit).");
            } else {
                documents.execute(() -> {
                    try (var out = app.getContentResolver().openOutputStream(target, "wt")) {
                        if (out == null) throw new IOException();
                        out.write(data);
                    } catch (IOException | SecurityException | IllegalArgumentException e) {
                        notice(app, "Could not write the backup. Choose another location and try again.");
                        return;
                    }
                    notice(app, "Backup exported.");
                });
            }
        });
    }

    static void preview(MainActivity screen, Uri source) {
        Context app = screen.getApplicationContext();
        documents.execute(() -> {
            byte[] data;
            try (var in = app.getContentResolver().openInputStream(source)) {
                if (in == null) throw new IOException();
                var file = new ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                for (int read; (read = in.read(chunk)) != -1;) {
                    if (read > LIMIT - file.size()) {
                        notice(app, "The backup is too large (16 MiB limit). " + UNCHANGED);
                        return;
                    }
                    file.write(chunk, 0, read);
                }
                data = file.toByteArray();
            } catch (IOException | SecurityException | IllegalArgumentException e) {
                notice(app, "Could not read the backup file. " + UNCHANGED);
                return;
            }
            byte[] summary = Talks.backup(data, false);
            if (summary == null) {
                notice(app, "Invalid or unsupported Bloodbeat backup. " + UNCHANGED);
                return;
            }
            MAIN.post(() -> {
                if (screen.isFinishing() || screen.isDestroyed()) return;
                new AlertDialog.Builder(screen)
                        .setTitle("Replace library and settings?")
                        .setMessage(new String(summary, StandardCharsets.UTF_8)
                                + "\n\nThis replaces playlists, saved items, history and backed-up settings."
                                + " Keys, addon addresses and folder permissions already on this phone stay as they are.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Restore backup", (dialog, button) -> Phone.confirmBackup(screen, data))
                        .show();
            });
        });
    }

    static void restored(Context app, boolean saved) {
        notice(app, saved ? "Backup restored." : "Could not save the restored library. " + UNCHANGED);
    }

    static void notice(Context app, String message) {
        MAIN.post(() -> Toast.makeText(app, message, Toast.LENGTH_LONG).show());
    }
}
