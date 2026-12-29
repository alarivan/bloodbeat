package app.bloodbeat;

import android.app.AlertDialog;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Android document access only; Blood owns the backup and playlist formats. */
final class BackupFiles {
    static final int EXPORT = 2, RESTORE = 3, EXPORT_M3U = 4, IMPORT_M3U = 5;
    private static final int LIMIT = 16 * 1024 * 1024, M3U_LIMIT = 2 * 1024 * 1024;
    private static final byte[] NO_ALBUMS = {'[', ']'};
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService documents = Executors.newSingleThreadExecutor();
    private static final String UNCHANGED = "Nothing was changed.";

    private BackupFiles() {}

    static void export(Context app, Uri target) {
        Downloads.of(app).backupAlbums(downloads -> Kept.thread.execute(() -> export(app, target, downloads)));
    }

    private static void export(Context app, Uri target, byte[] downloads) {
        byte[] data = Kept.backup(app, downloads == null ? NO_ALBUMS : downloads);
        if (data == null) {
            notice(app, "Could not prepare a backup without private source details, or the library could not be read.");
        } else if (data.length > LIMIT) {
            notice(app, "This library is too large for a backup file (16 MiB limit).");
        } else {
            documents.execute(() -> {
                if (!write(app, target, data)) notice(app, "Could not write the backup. Choose another location and try again.");
                else notice(app, downloads == null ? "Saved library exported; downloaded albums could not be read."
                        : "Backup exported. Downloaded albums are saved without audio.");
            });
        }
    }

    static void preview(MainActivity screen, Uri source) {
        Context app = screen.getApplicationContext();
        documents.execute(() -> {
            byte[] data;
            try {
                data = read(app, source, LIMIT);
                if (data == null) {
                    notice(app, "The backup is too large (16 MiB limit). " + UNCHANGED);
                    return;
                }
            } catch (IOException | SecurityException | IllegalArgumentException e) {
                notice(app, "Could not read the backup file. " + UNCHANGED);
                return;
            }
            byte[] summary = Talks.backup(data, null);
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
                                + " Keys, addon addresses and folder permissions already on this phone stay as they are."
                                + "\n\nDownloaded albums come back as saved albums. On another device, download their audio again.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Restore backup", (dialog, button) -> Phone.confirmBackup(screen, data))
                        .show();
            });
        });
    }

    static void exportM3u(Context app, Uri target, long playlist) {
        Kept.thread.execute(() -> {
            byte[] data = Kept.m3u(app, playlist);
            if (data == null) notice(app, "Could not export this playlist without private source details, or it exceeds 2 MiB or 10,000 tracks.");
            else documents.execute(() -> notice(app, write(app, target, data)
                    ? "Playlist exported." : "Could not write the playlist. Choose another location and try again."));
        });
    }

    static void importM3u(Context app, Uri source) {
        documents.execute(() -> {
            try {
                byte[] file = read(app, source, M3U_LIMIT);
                if (file == null) {
                    notice(app, "The playlist is too large (2 MiB limit). " + UNCHANGED);
                    return;
                }
                String name = "";
                try (var cursor = app.getContentResolver().query(source, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                    if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) name = cursor.getString(0);
                } catch (SecurityException | IllegalArgumentException e) {
                    // Some document providers let the file be read without offering a display name.
                }
                var wire = new ByteArrayOutputStream(file.length + 256);
                byte[] header = (singleLine(name) + "\n" + singleLine(parent(app, source)) + "\n").getBytes(StandardCharsets.UTF_8);
                wire.write(header, 0, header.length);
                wire.write(file, 0, file.length);
                byte[] data = wire.toByteArray();
                MAIN.post(() -> Phone.importM3u(data));
            } catch (IOException | SecurityException | IllegalArgumentException e) {
                notice(app, "Could not read the playlist file. " + UNCHANGED);
            }
        });
    }

    // Android exposes a real parent only for some providers. Others can still match unique library-relative paths.
    private static String parent(Context app, Uri uri) {
        if (!DocumentsContract.isDocumentUri(app, uri)) return "";
        String id = DocumentsContract.getDocumentId(uri);
        String path = "";
        if ("com.android.externalstorage.documents".equals(uri.getAuthority())) {
            int colon = id.indexOf(':');
            if (colon > 0) {
                String volume = id.substring(0, colon);
                if (volume.equals("primary")) path = "/storage/emulated/0/" + id.substring(colon + 1);
                else if (volume.matches("[0-9a-fA-F]{4}-[0-9a-fA-F]{4}")) path = "/storage/" + volume + "/" + id.substring(colon + 1);
            }
        } else if ("com.android.providers.downloads.documents".equals(uri.getAuthority()) && id.startsWith("raw:/")) {
            path = id.substring(4);
        }
        int slash = path.lastIndexOf('/');
        return slash < 0 ? "" : path.substring(0, slash);
    }

    private static String singleLine(String s) {
        return s.replace('\r', ' ').replace('\n', ' ').replace('\0', ' ');
    }

    private static byte[] read(Context app, Uri source, int limit) throws IOException {
        try (var in = app.getContentResolver().openInputStream(source)) {
            if (in == null) throw new IOException();
            var file = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            for (int read; (read = in.read(chunk)) != -1;) {
                if (read > limit - file.size()) return null;
                file.write(chunk, 0, read);
            }
            return file.toByteArray();
        }
    }

    private static boolean write(Context app, Uri target, byte[] data) {
        try (var out = app.getContentResolver().openOutputStream(target, "wt")) {
            if (out == null) return false;
            out.write(data);
            return true;
        } catch (IOException | SecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    static void invalidM3u(Context app) {
        notice(app, "Invalid UTF-8 M3U playlist, or the library is not ready. " + UNCHANGED);
    }

    static void restored(Context app, boolean saved) {
        notice(app, saved ? "Backup restored." : "Could not save the restored library. " + UNCHANGED);
    }

    static void notice(Context app, String message) {
        MAIN.post(() -> Toast.makeText(app, message, Toast.LENGTH_LONG).show());
    }
}
