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
import java.util.HashSet;
import java.util.Locale;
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

    private static long homesAt;
    private static Set<String> homes = Set.of();

    /** The hosts of the addons the owner added, in lower case: they may be asked also where they are at home. */
    static synchronized Set<String> homes(Context app) {
        long at = new File(app.getFilesDir(), NAME).lastModified();
        if (at == homesAt) return homes;
        Set<String> all = new HashSet<>();
        try {
            JSONArray addons = new JSONObject(new String(now(app), StandardCharsets.UTF_8)).optJSONArray("addons");
            for (int i = 0; addons != null && i < addons.length(); i++) {
                all.add(new URL(addons.getJSONObject(i).getJSONObject("addon").getString("base")).getHost().toLowerCase(Locale.ROOT));
            }
        } catch (JSONException | MalformedURLException e) {
            // Nothing written yet, or nothing that can be read: no home is known.
        }
        homesAt = at;
        homes = all;
        return all;
    }

    /** What is there now, read at once; nothing when that cannot be. */
    static byte[] now(Context app) {
        try {
            return file(app).readFully();
        } catch (IOException e) {
            return new byte[0];
        }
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
            Phone.tell(Phone.KEPT, found);
        });
    }

    static void write(Context app, byte[] json) {
        thread.execute(() -> {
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
