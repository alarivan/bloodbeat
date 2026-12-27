package app.bloodbeat;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;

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
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The playlists, as Blood writes them down. All on one thread, so a write is finished before the next read. */
final class Kept {
    /** The music's reading starts from here, so that it is told after what was kept. */
    static final ExecutorService thread = Executors.newSingleThreadExecutor();
    private static final String NAME = "library.json";

    private Kept() {}

    private static AtomicFile file(Context app) {
        return new AtomicFile(new File(app.getFilesDir(), NAME));
    }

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

    /**
     * What is there now, read at once from any thread; nothing when that cannot be. Not through {@link AtomicFile}, whose
     * reading throws away a write that another thread is in the middle of. The file is replaced whole, so it reads whole.
     */
    static byte[] now(Context app) {
        byte[] found;
        try {
            found = Files.readAllBytes(new File(app.getFilesDir(), NAME).toPath());
        } catch (IOException e) {
            found = new byte[0];
        }
        addons(app, found);
        return found;
    }

    /** Tells Blood what is there; nothing when there is nothing yet. */
    static void read(Context app) {
        thread.execute(() -> {
            byte[] found = new byte[0];
            try {
                found = file(app).readFully();
            } catch (FileNotFoundException e) {
                // Nothing was written yet.
            } catch (IOException e) {
                // What cannot be read must not be written over.
                Log.e("bloodbeat", "library not read", e);
                moveAside(app);
            }
            addons(app, found);
            Phone.tell(Phone.KEPT, found);
        });
    }

    static void write(Context app, byte[] json) {
        thread.execute(() -> {
            addons(app, json);
            AtomicFile file = file(app);
            FileOutputStream out = null;
            try {
                out = file.startWrite();
                out.write(json);
                file.finishWrite(out);
            } catch (IOException e) {
                Log.e("bloodbeat", "library not written", e);
                file.failWrite(out);
            }
        });
    }

    /** Blood cannot read it: it is put where nothing writes, under a name not taken. */
    static void aside(Context app) {
        thread.execute(() -> moveAside(app));
    }

    private static void moveAside(Context app) {
        File dir = app.getFilesDir();
        File to = new File(dir, "library.unreadable.json");
        for (int n = 2; to.exists(); n++) to = new File(dir, "library.unreadable." + n + ".json");
        if (!new File(dir, NAME).renameTo(to)) Log.e("bloodbeat", "library not set aside");
    }
}
