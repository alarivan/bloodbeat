package app.bloodbeat;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.AtomicFile;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.ProviderException;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Library snapshots on one writer; the player can also load the current snapshot without a screen. */
final class Kept {
    /** The music's reading starts from here, so that it is told after what was kept. */
    static final ExecutorService thread = Executors.newSingleThreadExecutor();
    private static final byte[] EMPTY = new byte[0];
    private static final String NO_SOURCES = "{}";
    private static final String UNREADABLE = "The library could not be read. Its file was left unchanged.";
    private static byte[] current;
    private static String stored = NO_SOURCES, lastNotice;
    private static boolean legacy, unreadable;

    private record Parts(String library, String sources) {
        static Parts of(byte[] json, boolean checkSchema) throws IOException {
            byte[] parts = Talks.libraryParts(json, checkSchema);
            if (parts == null) throw new IOException();
            String text = new String(parts, StandardCharsets.UTF_8);
            int line = text.indexOf('\n');
            return new Parts(text.substring(line + 1), text.substring(0, line));
        }

        byte[] joined(String sources) {
            if (sources.equals(NO_SOURCES)) return bytes(library);
            String start = library.substring(0, library.length() - 1);
            return bytes(start + (start.length() == 1 ? "" : ",") + sources.substring(1));
        }
    }

    private Kept() {}

    private static File file(Context app) {
        return new File(app.getFilesDir(), "library.json");
    }

    private static byte[] bytes(String text) { return text.getBytes(StandardCharsets.UTF_8); }

    /** The addons in what is read or written are handed to {@link Http}, which asks them also where they are at home. */
    private static void addons(Context app, byte[] json) {
        Set<String> all = new HashSet<>();
        try {
            JSONArray addons = new JSONObject(new String(json, StandardCharsets.UTF_8)).optJSONArray("addons");
            for (int i = 0; addons != null && i < addons.length(); i++) {
                all.add(Http.authority(new URL(addons.getJSONObject(i).getJSONObject("addon").getString("base"))));
            }
        } catch (JSONException | MalformedURLException e) {
            // Nothing written yet, or nothing that can be read: there is no addon to know.
        }
        Http.app = app.getApplicationContext();
        Http.notes = app.getSharedPreferences("reach", Context.MODE_PRIVATE);
        Http.addons = all;
    }

    static synchronized byte[] now(Context app) {
        if (current != null) return current;
        current = EMPTY;
        try {
            // Recover any interrupted write from 0.7 before making a replacement.
            byte[] json = new AtomicFile(file(app)).readFully();
            Parts parts = Parts.of(json, true);
            legacy = !parts.sources.isEmpty();
            if (legacy) {
                current = json;
                try {
                    save(app, parts);
                } catch (IOException | GeneralSecurityException | ProviderException | SecurityException e) {
                    notice(app, "Could not secure the source settings. The original library was kept; try restarting Bloodbeat.");
                }
            } else {
                readSources(app);
                current = parts.joined(stored);
            }
        } catch (FileNotFoundException e) {
            if (file(app).exists()) {
                unreadable = true;
                notice(app, UNREADABLE);
            } else {
                readSources(app);
                if (!stored.equals(NO_SOURCES)) current = new Parts("{}", "").joined(stored);
            }
        } catch (IOException e) {
            unreadable = true;
            notice(app, UNREADABLE);
        }
        addons(app, current);
        return current;
    }

    private static void readSources(Context app) {
        try {
            stored = SourceSecrets.read(app);
        } catch (NoSuchFileException e) {
            // No source settings have been kept yet.
        } catch (IOException | GeneralSecurityException | ProviderException | SecurityException e) {
            notice(app, "Could not open the saved source settings. Restart Bloodbeat or re-enter the TorBox key and addon addresses in Settings.");
        }
    }

    static void read(Context app) {
        thread.execute(() -> Phone.tell(Phone.KEPT, now(app)));
    }

    static void write(Context app, byte[] json) {
        thread.execute(() -> keep(app, json));
    }

    private static synchronized void keep(Context app, byte[] json) {
        now(app);
        if (unreadable) return;
        try {
            Parts parts = Parts.of(json, false);
            boolean savedSources = save(app, parts);
            current = savedSources ? json : parts.joined(stored);
            addons(app, current);
            if (savedSources) lastNotice = null;
            else notice(app, "The library was saved, but the source settings were not. Try re-entering them after restarting Bloodbeat.");
        } catch (IOException | GeneralSecurityException | ProviderException | SecurityException e) {
            notice(app, "Could not save the library or source settings. Try again after restarting Bloodbeat.");
        }
    }

    private static boolean save(Context app, Parts parts) throws IOException, GeneralSecurityException {
        // Until the encrypted settings are committed, never strip the original plaintext.
        String sources = parts.sources.isEmpty() ? NO_SOURCES : parts.sources;
        boolean savedSources = true;
        try {
            if (!stored.equals(sources) || legacy && SourceSecrets.file(app).exists()) {
                SourceSecrets.write(app, sources, legacy || stored.equals(NO_SOURCES));
                stored = sources;
            }
        } catch (IOException | GeneralSecurityException | ProviderException | SecurityException e) {
            if (legacy) throw e;
            savedSources = false;
        }
        replace(file(app), bytes(parts.library));
        legacy = false;
        return savedSources;
    }

    static synchronized byte[] backup(Context app, byte[] downloads) {
        byte[] saved = now(app);
        return unreadable ? null : Talks.backup(saved.length == 0 ? bytes(NO_SOURCES) : saved, downloads);
    }

    static synchronized byte[] m3u(Context app, long id) {
        byte[] saved = now(app);
        return unreadable || saved.length == 0 ? null : Talks.m3u(saved, id);
    }

    // Ordered after earlier writes. Do not let the renderer issue another write until it has installed the new snapshot.
    static boolean restore(Context app, byte[] json) {
        return CompletableFuture.supplyAsync(() -> replaceLibrary(app, json), thread).join();
    }

    private static synchronized boolean replaceLibrary(Context app, byte[] json) {
        now(app);
        if (unreadable || legacy) return false;
        try {
            Parts parts = Parts.of(json, false);
            byte[] joined = parts.joined(stored);
            replace(file(app), bytes(parts.library));
            current = joined;
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    /** Blood could not read the schema: do not make another plaintext copy or write over the original. */
    static void aside(Context app) {
        thread.execute(() -> {
            synchronized (Kept.class) {
                unreadable = true;
                notice(app, UNREADABLE);
            }
        });
    }

    private static void notice(Context app, String message) {
        if (message.equals(lastNotice)) return;
        lastNotice = message;
        new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(app, message, Toast.LENGTH_LONG).show());
    }

    /** Same-directory rename, with an observable failure before the original is touched. */
    static void replace(File file, byte[] data) throws IOException {
        File pending = new File(file.getPath() + ".pending");
        try {
            try (FileOutputStream out = new FileOutputStream(pending)) {
                out.write(data);
                out.getFD().sync();
            }
            Files.move(pending.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE);
        } finally {
            pending.delete();
        }
    }
}
