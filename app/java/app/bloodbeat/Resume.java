package app.bloodbeat;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;

import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The queue and the place in it, written down, so that it stands where it was after the app or the phone was off. Two
 * files: the queue, which may be long, is written when it changes; the place in it often, and is small.
 */
final class Resume {
    private static final String QUEUE = "queue.json", PLACE = "place.json";
    private static final ExecutorService thread = Executors.newSingleThreadExecutor();

    /** {@code songs}: of each its id; of an online one the song, of one on the phone and of an episode what names it. */
    record Saved(JSONArray songs, String[] order, int at, String id, long ms, long length, int repeat) {}

    private Resume() {}

    /** Null when nothing was left to go on with. */
    static Saved read(Context app) {
        try {
            JSONObject queue = json(app, QUEUE);
            JSONArray songs = queue.getJSONArray("songs"), before = queue.getJSONArray("order");
            if (songs.length() == 0) return null;
            String[] order = new String[before.length()];
            for (int i = 0; i < order.length; i++) order[i] = before.getString(i);
            JSONObject place = new JSONObject();
            try {
                place = json(app, PLACE);
            } catch (FileNotFoundException e) {
                // The queue was written and the place not yet: it starts.
            }
            return new Saved(songs, order, place.optInt("at"), place.optString("id"), place.optLong("ms"), place.optLong("length"),
                    place.optInt("repeat"));
        } catch (FileNotFoundException e) {
            return null;
        } catch (IOException | JSONException e) {
            Log.w("bloodbeat", "queue not read", e);
            return null;
        }
    }

    private static JSONObject json(Context app, String name) throws IOException, JSONException {
        return new JSONObject(new String(file(app, name).readFully(), StandardCharsets.UTF_8));
    }

    static void queue(Context app, Player player, String[] order) {
        // Here only what the player alone can say; an online song's words, which may be many, are written out on the thread.
        List<JSONObject> items = new ArrayList<>(player.getMediaItemCount());
        try {
            for (int i = 0; i < player.getMediaItemCount(); i++) {
                MediaItem item = player.getMediaItemAt(i);
                if (Sound.online(item)) items.add((JSONObject) item.localConfiguration.tag);
                else {
                    // Enough to stand in for it before its folder is read.
                    JSONObject one = new JSONObject().put("id", item.mediaId).put("title", item.mediaMetadata.title)
                            .put("artist", item.mediaMetadata.artist);
                    if (item.mediaMetadata.artworkUri != null) one.put("cover", item.mediaMetadata.artworkUri.toString());
                    items.add(one);
                }
            }
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
        String[] before = order.clone();
        thread.execute(() -> {
            JSONArray songs = new JSONArray();
            try {
                for (JSONObject song : items) songs.put(addressless(song));
                save(app, QUEUE, new JSONObject().put("songs", songs).put("order", new JSONArray(before)));
            } catch (JSONException e) {
                throw new AssertionError(e);
            }
        });
    }

    /** As for a saved song: the address a source gave with one may carry a key. The player's own is left as it is. */
    private static JSONObject addressless(JSONObject song) throws JSONException {
        if (song.optString("url").isEmpty()) return song;
        JSONObject copy = new JSONObject(song.toString());
        copy.remove("url");
        return copy;
    }

    static void place(Context app, int at, String id, long ms, long length, int repeat) {
        try {
            JSONObject place = new JSONObject().put("at", at).put("id", id).put("ms", ms).put("length", length).put("repeat", repeat);
            thread.execute(() -> save(app, PLACE, place));
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
    }

    private static AtomicFile file(Context app, String name) {
        return new AtomicFile(new File(app.getFilesDir(), name));
    }

    /** On {@link #thread}: one at a time. */
    private static void save(Context app, String name, JSONObject what) {
        AtomicFile file = file(app, name);
        FileOutputStream out = null;
        try {
            out = file.startWrite();
            out.write(what.toString().getBytes(StandardCharsets.UTF_8));
            file.finishWrite(out);
        } catch (IOException e) {
            Log.w("bloodbeat", name + " not written", e);
            file.failWrite(out);
        }
    }
}
