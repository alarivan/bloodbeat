package app.bloodbeat;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.util.AtomicFile;
import android.util.Log;

import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** The music in the one folder the owner chose. Android lets the app see nothing else on the phone. */
final class Music {
    private static final ExecutorService thread = Executors.newSingleThreadExecutor();
    private static final Handler main = new Handler(Looper.getMainLooper());
    /** What goes to Blood of a song; the rest is for here. */
    private static final String[] TOLD = {"id", "title", "artist", "album", "record", "cover", "number", "year", "ms", "added"};
    /** Raised when `tags` reads a file otherwise than before, so that all are read once more. 2: no year from a copy's date. */
    private static final int READ = 2;
    /** The songs as the player takes them, by their ids. */
    private static volatile Map<String, MediaItem> songs = Map.of();
    /** Those of a queue taken up again, which {@link #songs} may not have yet, or not now. */
    private static final Map<String, MediaItem> stood = new ConcurrentHashMap<>();
    /** A newer reading ends the one before it. */
    private static volatile int turn;

    // On `thread` only: the folder, and what its files said of themselves, so that only a changed one is opened again.
    private static Uri of;
    /** The chosen folder could not be read the last time it was looked into. */
    private static boolean unreadable;
    private static Map<String, JSONObject> known = new ConcurrentHashMap<>();

    private record Found(String id, Uri uri, String name, String folder, long changed, String stamp, String beside) {}

    private Music() {}

    static boolean has(String id) {
        return songs.containsKey(id);
    }

    static MediaItem song(String id) {
        MediaItem found = songs.get(id);
        if (found == null) found = stood.get(id);
        // A song that is gone keeps its place in the queue, so the others keep theirs; it fails to open, and playing stops there.
        return found != null ? found : new MediaItem.Builder().setMediaId(id).setUri("file:///gone").build();
    }

    /**
     * Before the folder is read: the phone's songs of a queue taken up again, as they were written down with it. False
     * where no folder is chosen. A reading does not take them away: the queue may be rearranged while the folder is out.
     */
    static boolean standIn(Context app, JSONArray queue) {
        Uri tree = tree(app);
        if (tree == null) return false;
        for (int i = 0; i < queue.length(); i++) {
            JSONObject one = queue.optJSONObject(i);
            String id = one.optString("id");
            if (!id.startsWith("phone:")) continue;
            MediaMetadata.Builder about = new MediaMetadata.Builder().setTitle(one.optString("title")).setArtist(one.optString("artist"));
            if (!one.optString("cover").isEmpty()) about.setArtworkUri(Uri.parse(one.optString("cover")));
            stood.put(id, new MediaItem.Builder().setMediaId(id).setUri(DocumentsContract.buildDocumentUriUsingTree(tree, id.substring("phone:".length())))
                    .setMediaMetadata(about.build()).build());
        }
        return true;
    }

    /** The chosen folder; null when none is. */
    static Uri tree(Context app) {
        // The address is kept here: Android takes the leave away when the folder is renamed or deleted, and it must still
        // be known that one was chosen.
        SharedPreferences kept = app.getSharedPreferences("music", Context.MODE_PRIVATE);
        String chosen = kept.getString("tree", null);
        if (chosen != null) return Uri.parse(chosen);
        // Chosen before the address was kept: the leave says which.
        Uri casts = Podcasts.tree(app);
        Uri held = app.getContentResolver().getPersistedUriPermissions().stream().map(UriPermission::getUri)
                .filter(u -> !u.equals(casts)).findFirst().orElse(null);
        // Renamed or deleted before this version kept the address: what was read of it says which it was.
        if (held == null) {
            try {
                byte[] read = Files.readAllBytes(file(app).getBaseFile().toPath());
                held = Uri.parse(new JSONObject(new String(read, StandardCharsets.UTF_8)).getString("folder"));
            } catch (IOException | JSONException e) {
                // Nothing was ever read: none was chosen.
            }
        }
        if (held != null) kept.edit().putString("tree", held.toString()).apply();
        return held;
    }

    /** From now on the music comes from here, and from nowhere else. */
    static void choose(Context app, Uri tree) {
        var resolver = app.getContentResolver();
        // What was chosen last is what is meant: a podcast folder that holds all of it would leave no music to show.
        if (Podcasts.inside(app, tree, DocumentsContract.getTreeDocumentId(tree))) Podcasts.forget(app);
        resolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        app.getSharedPreferences("music", Context.MODE_PRIVATE).edit().putString("tree", tree.toString()).apply();
        Uri casts = Podcasts.tree(app);
        for (UriPermission old : resolver.getPersistedUriPermissions()) {
            if (!old.getUri().equals(tree) && !old.getUri().equals(casts)) {
                resolver.releasePersistableUriPermission(old.getUri(), Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
        }
        read(app);
    }

    /** Reads the folder and tells Blood, after what was kept: first what it knew, then what is new. Main thread only. */
    static void read(Context app) {
        int mine = ++turn;
        Kept.thread.execute(() -> thread.execute(() -> scan(app, mine)));
    }

    private static void scan(Context app, int mine) {
        Uri tree = tree(app);
        if (!Objects.equals(tree, of)) {
            of = tree;
            known = tree == null ? new ConcurrentHashMap<>() : recall(app, tree);
            unreadable = false;
        }
        // What has become the podcasts' is not shown even while the folder is read.
        boolean gone = tree != null && known.keySet().removeIf(id -> Podcasts.inside(app, tree, id.substring("phone:".length())));
        String name = tree == null ? "" : name(app, tree);
        // One that could not be read is said to be so until it has been.
        if (unreadable) gone(name);
        else folder(name, tree != null);
        tell(known, tree == null);
        if (tree == null) {
            file(app).delete();
            return;
        }
        List<String> unread = new ArrayList<>();
        List<Found> files = list(app, tree, mine, unread);
        // A newer reading, or a folder that cannot be read: what was known stays, and the screen says which.
        if (files == null) {
            if (mine == turn) {
                unreadable = true;
                gone(name);
            }
            return;
        }
        if (unreadable) {
            unreadable = false;
            folder(name, true);
        }
        Map<String, JSONObject> now = new ConcurrentHashMap<>();
        List<Found> fresh = new ArrayList<>();
        for (Found f : files) {
            JSONObject old = known.get(f.id);
            if (old != null && old.optString("stamp").equals(f.stamp)) now.put(f.id, old);
            else fresh.add(f);
        }
        for (String folder : unread) known.forEach((id, old) -> { if (id.startsWith("phone:" + folder + "/")) now.put(id, old); });
        boolean changed = gone || !fresh.isEmpty() || now.size() != known.size();
        Map<String, JSONObject> before = known;
        known = now;
        ExecutorService readers = Executors.newFixedThreadPool(4);
        for (Found f : fresh) readers.execute(() -> { if (mine == turn) now.put(f.id, tags(app, f)); });
        readers.shutdown();
        try {
            // Songs show as they are read, ever less often: each time the whole library is laid out anew.
            // Until all are read, what was there stays: a moved or changed file is not gone because it is still to be read.
            for (long wait = 1; !readers.awaitTermination(wait, TimeUnit.SECONDS) && mine == turn; wait *= 2) {
                Map<String, JSONObject> shown = new HashMap<>(before);
                shown.putAll(now);
                tell(shown, false);
            }
            readers.awaitTermination(1, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
        // Cut short: the reading that follows starts from what was there, too.
        if (mine != turn) before.forEach(now::putIfAbsent);
        if (changed) keep(app, tree, now);
        if (mine != turn) return;
        tell(now, true);
        folder(name, false);
    }

    /** All the sound files in the folder and those in it; null when it cannot be read or need not be any more. A folder in it that cannot be read goes to {@code unread}. */
    private static List<Found> list(Context app, Uri tree, int mine, List<String> unread) {
        List<Found> all = new ArrayList<>();
        ArrayDeque<String> folders = new ArrayDeque<>();
        String root = DocumentsContract.getTreeDocumentId(tree);
        folders.add(root);
        String[] columns = {Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED};
        while (!folders.isEmpty()) {
            if (mine != turn) return null;
            String folder = folders.remove();
            List<Found> here = new ArrayList<>();
            String beside = "";
            try (Cursor c = app.getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, folder), columns, null, null, null)) {
                if (c == null) throw new IllegalStateException("no answer");
                while (c.moveToNext()) {
                    String id = c.getString(0), name = c.getString(1), mime = c.getString(2);
                    // The player is given ids a line each.
                    if (id == null || name == null || mime == null || name.startsWith(".") || id.contains("\n")) continue;
                    if (Podcasts.inside(app, tree, id)) continue;
                    Uri uri = DocumentsContract.buildDocumentUriUsingTree(tree, id);
                    if (mime.equals(Document.MIME_TYPE_DIR)) folders.add(id);
                    else if (sound(mime)) here.add(new Found("phone:" + id, uri, name, folder, c.getLong(4), c.getLong(4) + " " + c.getLong(3), ""));
                    else if (mime.startsWith("image/") && name.toLowerCase().matches("(cover|folder|front|album)\\.\\w+")) beside = uri.toString();
                }
            } catch (RuntimeException e) {
                if (folder.equals(root)) return null;
                unread.add(folder);
                continue;
            }
            for (Found f : here) all.add(new Found(f.id, f.uri, f.name, f.folder, f.changed, f.stamp + " " + beside, beside));
        }
        return all;
    }

    /** Playlists call themselves sound too. */
    private static boolean sound(String mime) {
        return mime.equals("application/ogg") || mime.startsWith("audio/") && !mime.contains("url") && !mime.contains("scpl") && !mime.contains("midi");
    }

    /** What a file says of itself; one that says nothing goes by its name. */
    private static JSONObject tags(Context app, Found f) {
        String title = "", artist = "", record = "", by = "", art = f.beside, stamp = f.stamp;
        long number = 0, year = 0, ms = 0;
        try (MediaMetadataRetriever r = new MediaMetadataRetriever()) {
            r.setDataSource(app, f.uri);
            title = text(r, MediaMetadataRetriever.METADATA_KEY_TITLE);
            artist = text(r, MediaMetadataRetriever.METADATA_KEY_ARTIST);
            record = text(r, MediaMetadataRetriever.METADATA_KEY_ALBUM);
            by = text(r, MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST);
            number = number(text(r, MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER), 3);
            year = number(text(r, MediaMetadataRetriever.METADATA_KEY_YEAR), 4);
            String date = text(r, MediaMetadataRetriever.METADATA_KEY_DATE);
            // Where an MP4 has no date tag, Android gives the time the file was written, in this shape: not the record's year.
            if (year == 0 && !date.matches("\\d{8}T\\d{6}(\\.\\d+)?Z")) year = number(date, 4);
            ms = number(text(r, MediaMetadataRetriever.METADATA_KEY_DURATION), 12);
            if (Covers.embedded(r) != null) art = Covers.in(f.uri);
        } catch (IOException | RuntimeException e) {
            // Not a file Android can look into, or not now: it is tried again the next time. The player may still play it.
            stamp = "";
        }
        if (title.isEmpty()) title = f.name.contains(".") ? f.name.substring(0, f.name.lastIndexOf('.')) : f.name;
        if (artist.isEmpty()) artist = by;
        // One album may have many artists, and two artists an album of one name.
        String album = record.isEmpty() ? "" : "phone:" + (by.isEmpty() ? f.folder : by) + "/" + record;
        try {
            return new JSONObject().put("id", f.id).put("title", title).put("artist", artist).put("album", album).put("record", record)
                    .put("cover", art).put("number", number).put("year", year).put("ms", ms).put("added", Math.max(0, f.changed / 1000))
                    .put("stamp", stamp).put("uri", f.uri.toString());
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
    }

    private static String text(MediaMetadataRetriever from, int key) {
        String found = from.extractMetadata(key);
        return found == null ? "" : found.trim();
    }

    /** The number it begins with, as in "3/12" and "1997-05-21". */
    private static long number(String text, int most) {
        int n = 0;
        while (n < text.length() && n < most && text.charAt(n) >= '0' && text.charAt(n) <= '9') n++;
        return n == 0 ? 0 : Long.parseLong(text.substring(0, n));
    }

    static String name(Context app, Uri tree) {
        SharedPreferences names = app.getSharedPreferences("names", Context.MODE_PRIVATE);
        String id = DocumentsContract.getTreeDocumentId(tree);
        try (Cursor c = app.getContentResolver().query(DocumentsContract.buildDocumentUriUsingTree(tree, id), new String[] {Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToNext() && c.getString(0) != null) {
                names.edit().putString(tree.toString(), c.getString(0)).apply();
                return c.getString(0);
            }
        } catch (RuntimeException e) {
            // Its card is out.
        }
        // What it was last called: the root of a stick has no name in its address.
        return names.getString(tree.toString(), id.substring(Math.max(id.lastIndexOf('/'), id.lastIndexOf(':')) + 1));
    }

    private static void gone(String name) {
        Phone.tell(Phone.FOLDER, ("2" + name).getBytes(StandardCharsets.UTF_8));
    }

    private static void folder(String name, boolean busy) {
        Phone.tell(Phone.FOLDER, ((busy ? "1" : "0") + name).getBytes(StandardCharsets.UTF_8));
    }

    /** {@code all}: what is not among them is gone, and does not play. */
    private static void tell(Map<String, JSONObject> from, boolean all) {
        List<JSONObject> list = new ArrayList<>();
        Map<String, MediaItem> found = new HashMap<>();
        // An album's songs share one picture.
        Map<String, String> covers = new HashMap<>();
        try {
            for (JSONObject one : from.values()) list.add(new JSONObject(one, TOLD));
            // By the rules of the phone's language.
            Collator order = Collator.getInstance();
            list.sort((a, b) -> {
                int by = order.compare(a.optString("title"), b.optString("title"));
                return by != 0 ? by : a.optString("id").compareTo(b.optString("id"));
            });
            for (JSONObject one : list) {
                if (!one.optString("album").isEmpty() && !one.optString("cover").isEmpty()) covers.putIfAbsent(one.optString("album"), one.optString("cover"));
            }
            for (JSONObject one : list) {
                String id = one.getString("id"), cover = covers.getOrDefault(one.optString("album"), one.optString("cover"));
                one.put("cover", cover);
                MediaMetadata.Builder about = new MediaMetadata.Builder().setTitle(one.optString("title")).setArtist(one.optString("artist"));
                if (!cover.isEmpty()) about.setArtworkUri(Uri.parse(cover));
                found.put(id, new MediaItem.Builder().setMediaId(id).setUri(from.get(id).getString("uri")).setMediaMetadata(about.build()).build());
            }
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
        songs = found;
        Phone.tell(Phone.MUSIC, new JSONArray(list).toString().getBytes(StandardCharsets.UTF_8));
        // It names the song by what was read.
        main.post(all ? Playback::read : Playback::shown);
    }

    private static AtomicFile file(Context app) {
        return new AtomicFile(new File(app.getFilesDir(), "music.json"));
    }

    private static Map<String, JSONObject> recall(Context app, Uri tree) {
        Map<String, JSONObject> all = new ConcurrentHashMap<>();
        try {
            JSONObject kept = new JSONObject(new String(file(app).readFully(), StandardCharsets.UTF_8));
            if (!kept.getString("folder").equals(tree.toString())) return all;
            JSONArray list = kept.getJSONArray("songs");
            boolean old = kept.optInt("read") < READ;
            for (int i = 0; i < list.length(); i++) {
                JSONObject song = list.getJSONObject(i);
                // Read by rules that have changed since: shown as it was until its file is read again.
                if (old) song.put("stamp", "");
                all.put(song.getString("id"), song);
            }
        } catch (IOException | JSONException e) {
            // Nothing yet: the files are read again.
        }
        return all;
    }

    private static void keep(Context app, Uri tree, Map<String, JSONObject> all) {
        AtomicFile file = file(app);
        FileOutputStream out = null;
        try {
            out = file.startWrite();
            out.write(new JSONObject().put("folder", tree.toString()).put("read", READ).put("songs", new JSONArray(all.values())).toString()
                    .getBytes(StandardCharsets.UTF_8));
            file.finishWrite(out);
        } catch (IOException | JSONException e) {
            Log.w("bloodbeat", "what the files say was not kept", e);
            file.failWrite(out);
        }
    }
}
