package app.bloodbeat;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.util.AtomicFile;
import android.util.Log;

import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** The podcasts in their own folder: what is in it, where each episode was left, and their deleting. */
final class Podcasts {
    /** How long a deletion can be taken back, and how often a playing episode's position is written. */
    private static final long WAIT_MS = 10_500, KEEP_MS = 5_000;
    private static final ExecutorService thread = Executors.newSingleThreadExecutor();
    /** Positions only: they must not wait for a folder to be read. */
    private static final ExecutorService writer = Executors.newSingleThreadExecutor();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final AtomicBoolean due = new AtomicBoolean();
    /** The deletions not yet carried out. Main thread only. */
    private static final Map<String, Runnable> waiting = new HashMap<>();
    private static volatile Context app;
    /** A newer reading ends the one before it. */
    private static volatile int turn;
    /** What {@link #items} holds is all there is. */
    private static volatile boolean listed;
    private static volatile String folder = "";
    /** The episodes as the player takes them, and their lengths, by their ids. */
    private static volatile Map<String, MediaItem> items = Map.of();
    private static volatile Map<String, Long> lengths = Map.of();
    /** Those of a queue taken up again, which {@link #items} may not have yet, or not now. */
    private static final Map<String, MediaItem> stood = new ConcurrentHashMap<>();
    /** Where each was left, or {@link Rules#HEARD}; loaded when first asked for. */
    private static Map<String, Long> marks;
    /**
     * The file's size when its mark was made: another size is another recording under that name, which the mark is not for.
     * Beside the marks, so that an older build still reads them. Loaded with them.
     */
    private static Map<String, Long> markedSizes;
    private static volatile Map<String, Long> sizes = Map.of();
    /**
     * The episode the player holds, its file's size when it took it and its length as the player has it, 0 until then:
     * another may stand under its name by now.
     */
    private static String held;
    private static Long heldSize;
    private static long heldLength;

    /** As it is now, which the last reading of the folder may not know; else as that had it. */
    private static Long size(Context app, MediaItem item) {
        Uri file = item.localConfiguration.uri;
        // Asked on the main thread, so only of the phone's own storage: another provider may take as long as its network.
        if ("com.android.externalstorage.documents".equals(file.getAuthority())) {
            try (Cursor c = app.getContentResolver().query(file, new String[] {Document.COLUMN_SIZE}, null, null, null)) {
                if (c != null && c.moveToNext() && !c.isNull(0)) return c.getLong(0);
            } catch (RuntimeException e) {
                // Gone, or its card is out: it will not play either.
            }
        }
        return sizes.get(item.mediaId);
    }

    /** The size of the file a mark of {@code id} is made in: of the one the player holds, else of the one there. */
    private static Long sizeOf(String id) {
        return id.equals(held) && heldSize != null ? heldSize : sizes.get(id);
    }

    private record Dir(String id, String name, String within) {}

    private record Episode(String id, String title, String dir, String stamp) {}

    private record Length(String stamp, long ms) {}

    // On `thread` only: the folder and what was found in it.
    private static Uri of;
    private static List<Dir> dirs = List.of();
    private static List<Episode> episodes = List.of();
    private static Map<String, Length> measured = new HashMap<>();
    private static boolean reading;
    /** The folder could not be read the last time. */
    private static boolean unreadable;
    private static String told = "";

    private Podcasts() {}

    /** The chosen folder; null when none is. */
    static Uri tree(Context context) {
        String kept = context.getSharedPreferences("podcasts", Context.MODE_PRIVATE).getString("tree", null);
        return kept == null ? null : Uri.parse(kept);
    }

    private static final int BOTH = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;

    /**
     * From now on the podcasts come from here. It is written to as well, to delete from it. False, with nothing changed,
     * for a folder that holds the music: its songs would be listed with a bin each.
     */
    static boolean choose(Context context, Intent chosen) {
        Uri tree = chosen.getData(), old = tree(context), music = Music.tree(context);
        // One that is gone, its leave with it, holds nothing any more.
        boolean held = context.getContentResolver().getPersistedUriPermissions().stream().anyMatch(p -> p.getUri().equals(music));
        if (held && Objects.equals(music.getAuthority(), tree.getAuthority())
                && Rules.within(DocumentsContract.getTreeDocumentId(tree), DocumentsContract.getTreeDocumentId(music))) return false;
        ContentResolver resolver = context.getContentResolver();
        resolver.takePersistableUriPermission(tree, chosen.getFlags() & BOTH);
        context.getSharedPreferences("podcasts", Context.MODE_PRIVATE).edit().putString("tree", tree.toString()).apply();
        if (old != null && !old.equals(tree)) {
            try {
                resolver.releasePersistableUriPermission(old, BOTH);
            } catch (SecurityException e) {
                // It is not held any more.
            }
        }
        read(context);
        return true;
    }

    /** No podcast folder any more; where its episodes were left stays. */
    static void forget(Context context) {
        Uri old = tree(context);
        context.getSharedPreferences("podcasts", Context.MODE_PRIVATE).edit().remove("tree").apply();
        try {
            context.getContentResolver().releasePersistableUriPermission(old, BOTH);
        } catch (SecurityException e) {
            // It is not held any more.
        }
        read(context);
    }

    /** Whether this document of that tree lies in the podcast folder, which the music leaves out. Any thread. */
    static boolean inside(Context context, Uri tree, String id) {
        Uri casts = tree(context);
        return casts != null && Objects.equals(casts.getAuthority(), tree.getAuthority())
                && Rules.within(DocumentsContract.getTreeDocumentId(casts), id);
    }

    /** The folder's name; empty when none is chosen. */
    static String folder() {
        return folder;
    }

    static boolean has(String id) {
        return items.containsKey(id);
    }

    /** Not in the folder that was read; one not read yet, or not readable, says nothing of what is in it. */
    static boolean gone(String id) {
        return listed && !items.containsKey(id);
    }

    /** Before the folder is read: an episode of a queue taken up again. False where no folder is chosen. */
    static boolean standIn(Context context, String id, String title, String artist) {
        // The player's marks ask it for the file's size before anything is read.
        app = context.getApplicationContext();
        Uri tree = tree(context);
        if (tree == null) return false;
        stood.put(id, new MediaItem.Builder().setMediaId(id).setUri(uri(tree, id))
                .setMediaMetadata(new MediaMetadata.Builder().setTitle(title).setArtist(artist).build()).build());
        return true;
    }

    static MediaItem item(String id) {
        MediaItem found = items.get(id);
        if (found == null) found = stood.get(id);
        // One that is gone keeps its place in the queue and fails to open.
        return found != null ? found : new MediaItem.Builder().setMediaId(id).setUri("file:///gone").build();
    }

    /** Reads the folder and tells Blood: first what it knew, then what has changed. Main thread only. */
    static void read(Context context) {
        app = context.getApplicationContext();
        int mine = ++turn;
        thread.execute(() -> scan(app, mine));
    }

    private static void scan(Context app, int mine) {
        Uri tree = tree(app);
        if (!Objects.equals(tree, of)) {
            of = tree;
            listed = false;
            unreadable = false;
            dirs = List.of();
            episodes = List.of();
            measured = tree == null ? new HashMap<>() : recall(app, tree);
        }
        folder = tree == null ? "" : Music.name(app, tree);
        reading = tree != null && episodes.isEmpty();
        tell(app, true);
        if (tree == null) {
            listed = true;
            return;
        }
        List<Dir> foundDirs = new ArrayList<>();
        List<Episode> found = new ArrayList<>();
        // A card taken out, or the leave gone: the list is empty, and what was kept stays.
        boolean read = list(app, tree, mine, foundDirs, found);
        if (mine != turn) return;
        dirs = read ? foundDirs : List.of();
        episodes = read ? found : List.of();
        reading = false;
        unreadable = !read;
        tell(app, false);
        listed = read;
        if (read) main.post(Playback::listed);
        ArrayDeque<Episode> left = new ArrayDeque<>();
        for (Episode e : episodes) {
            Length known = measured.get(e.id);
            if (known == null || !known.stamp.equals(e.stamp)) left.add(e);
        }
        if (!left.isEmpty()) measure(app, tree, mine, left, SystemClock.elapsedRealtime());
    }

    /** Every audio file and directory in the folder and below, empty ones too; false when it cannot be read. */
    private static boolean list(Context app, Uri tree, int mine, List<Dir> dirs, List<Episode> episodes) {
        String root = DocumentsContract.getTreeDocumentId(tree);
        String[] columns = {Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED};
        Set<String> seen = new HashSet<>();
        ArrayDeque<String> left = new ArrayDeque<>();
        left.add(root);
        seen.add(root);
        while (!left.isEmpty()) {
            if (mine != turn) return false;
            String folder = left.remove(), dir = folder.equals(root) ? "" : folder;
            try (Cursor c = app.getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, folder), columns, null, null, null)) {
                if (c == null) throw new IllegalStateException("no answer");
                while (c.moveToNext()) {
                    String id = c.getString(0), name = c.getString(1), mime = c.getString(2);
                    // The player is given ids a line each.
                    if (id == null || name == null || mime == null || Rules.hidden(name) || id.contains("\n")) continue;
                    if (mime.equals(Document.MIME_TYPE_DIR)) {
                        if (seen.add(id)) {
                            left.add(id);
                            dirs.add(new Dir(id, name, dir));
                        }
                    } else if (Rules.playable(name, mime)) {
                        episodes.add(new Episode("cast:" + id, Rules.title(name), dir, c.getLong(4) + " " + c.getLong(3)));
                    }
                }
            } catch (RuntimeException e) {
                if (folder.equals(root)) return false;
            }
        }
        return true;
    }

    /** One file's length at a time, so that a deletion does not wait for all of them. */
    private static void measure(Context app, Uri tree, int mine, ArrayDeque<Episode> left, long last) {
        if (mine != turn) return;
        Episode one = left.poll();
        if (one == null) {
            keep(app, tree);
            tell(app, false);
            return;
        }
        String stamp = one.stamp;
        long ms = 0;
        try (MediaMetadataRetriever r = new MediaMetadataRetriever()) {
            r.setDataSource(app, uri(tree, one.id));
            String found = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (found != null) ms = Long.parseLong(found);
        } catch (IOException | RuntimeException e) {
            // Not now: it is tried again the next time.
            stamp = "";
        }
        measured.put(one.id, new Length(stamp, ms));
        long now = SystemClock.elapsedRealtime();
        if (now - last > 2_000) {
            tell(app, false);
            last = now;
        }
        long then = last;
        thread.execute(() -> measure(app, tree, mine, left, then));
    }

    private static Uri uri(Uri tree, String id) {
        return DocumentsContract.buildDocumentUriUsingTree(tree, id.substring("cast:".length()));
    }

    /** Tells Blood what is known; {@code always}, or only when it is not what was told last. On `thread`. */
    private static void tell(Context app, boolean always) {
        Map<String, Long> marks = marks(app);
        Map<String, String> names = new HashMap<>();
        Map<String, MediaItem> found = new HashMap<>();
        Map<String, Long> times = new HashMap<>();
        Map<String, Long> big = new HashMap<>();
        boolean adopted = false;
        for (Episode e : episodes) {
            long size = Long.parseLong(e.stamp.substring(e.stamp.indexOf(' ') + 1));
            big.put(e.id, size);
            // A mark from before sizes were kept is taken to be of the file that is there now.
            if (marks.containsKey(e.id)) adopted |= markedSizes.putIfAbsent(e.id, size) == null;
        }
        sizes = big;
        if (adopted) writeMarks(app);
        String all;
        try {
            JSONArray in = new JSONArray(), list = new JSONArray();
            for (Dir d : dirs) {
                names.put(d.id, d.name);
                in.put(new JSONObject().put("id", d.id).put("name", d.name).put("within", d.within));
            }
            for (Episode e : episodes) {
                Length known = measured.get(e.id);
                long ms = known != null && known.stamp.equals(e.stamp) ? known.ms : 0;
                long mark = mark(app, e.id, sizes.get(e.id));
                times.put(e.id, ms);
                long changed = Long.parseLong(e.stamp.substring(0, e.stamp.indexOf(' ')));
                list.put(new JSONObject().put("id", e.id).put("title", e.title).put("dir", e.dir).put("ms", ms)
                        .put("at", Math.max(0, mark)).put("heard", mark == Rules.HEARD).put("added", Math.max(0, changed / 1000)));
                found.put(e.id, new MediaItem.Builder().setMediaId(e.id).setUri(uri(of, e.id))
                        .setMediaMetadata(new MediaMetadata.Builder().setTitle(e.title).setArtist(names.getOrDefault(e.dir, folder)).build()).build());
            }
            all = new JSONObject().put("folder", folder).put("reading", reading).put("gone", unreadable).put("dirs", in).put("episodes", list).toString();
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
        if (!always && all.equals(told)) return;
        told = all;
        items = found;
        lengths = times;
        Phone.tell(Phone.PODCASTS, all.getBytes(StandardCharsets.UTF_8));
        // NOW names an episode by what was told.
        main.post(Playback::shown);
    }

    /** What the lengths were, by the files' change stamps. */
    private static Map<String, Length> recall(Context app, Uri tree) {
        Map<String, Length> all = new HashMap<>();
        try {
            JSONObject kept = new JSONObject(new String(file(app, "podcasts.json").readFully(), StandardCharsets.UTF_8));
            if (!kept.getString("folder").equals(tree.toString())) return all;
            JSONObject found = kept.getJSONObject("lengths");
            for (Iterator<String> ids = found.keys(); ids.hasNext(); ) {
                String id = ids.next();
                JSONArray one = found.getJSONArray(id);
                all.put(id, new Length(one.getString(0), one.getLong(1)));
            }
        } catch (IOException | JSONException e) {
            // Nothing yet: the files are read again.
        }
        return all;
    }

    private static void keep(Context app, Uri tree) {
        try {
            JSONObject found = new JSONObject();
            for (Episode e : episodes) {
                Length one = measured.get(e.id);
                if (one != null) found.put(e.id, new JSONArray().put(one.stamp).put(one.ms));
            }
            write(file(app, "podcasts.json"), new JSONObject().put("folder", tree.toString()).put("lengths", found).toString());
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
    }

    private static AtomicFile file(Context app, String name) {
        return new AtomicFile(new File(app.getFilesDir(), name));
    }

    /** Whole or not at all. */
    private static void write(AtomicFile file, String text) {
        FileOutputStream out = null;
        try {
            out = file.startWrite();
            out.write(text.getBytes(StandardCharsets.UTF_8));
            file.finishWrite(out);
        } catch (IOException e) {
            Log.w("bloodbeat", file.getBaseFile().getName() + " not written", e);
            file.failWrite(out);
        }
    }

    private static synchronized Map<String, Long> marks(Context app) {
        if (marks != null) return marks;
        markedSizes = numbers(app, "sizes.json");
        marks = numbers(app, "positions.json");
        return marks;
    }

    private static Map<String, Long> numbers(Context app, String name) {
        Map<String, Long> all = new ConcurrentHashMap<>();
        try {
            JSONObject kept = new JSONObject(new String(file(app, name).readFully(), StandardCharsets.UTF_8));
            for (Iterator<String> ids = kept.keys(); ids.hasNext(); ) {
                String id = ids.next();
                all.put(id, kept.getLong(id));
            }
        } catch (FileNotFoundException e) {
            // Nothing was heard yet.
        } catch (IOException | JSONException e) {
            Log.w("bloodbeat", name + " not read", e);
        }
        return all;
    }

    /** Where it was left, or {@link Rules#HEARD}; 0 when that was in another file of this name. */
    private static long mark(Context app, String id, Long is) {
        Long mark = marks(app).get(id), of = markedSizes.get(id);
        return mark == null || of != null && is != null && !of.equals(is) ? 0 : mark;
    }

    /** One write waits at the most, and takes what is there when its turn comes: the newest wins. */
    private static void writeMarks(Context app) {
        if (due.getAndSet(true)) return;
        writer.execute(() -> {
            due.set(false);
            write(file(app, "positions.json"), new JSONObject(marks(app)).toString());
            write(file(app, "sizes.json"), new JSONObject(markedSizes).toString());
        });
    }

    /** The episode was left at {@code ms}, or {@code ended}. */
    private static void left(String id, long ms, long length, boolean ended) {
        Map<String, Long> all = marks(app);
        Long size = sizeOf(id);
        long before = mark(app, id, size), now = Rules.mark(before, ms, length, ended);
        if (now == before) return;
        if (now == 0) all.remove(id);
        else all.put(id, now);
        if (now == 0 || size == null) markedSizes.remove(id);
        else markedSizes.put(id, size);
        writeMarks(app);
    }

    private static boolean cast(MediaItem item) {
        return item != null && item.mediaId.startsWith("cast:");
    }

    private static void here(Player player, boolean ended) {
        MediaItem item = player.getCurrentMediaItem();
        // The length is negative while it is not known.
        if (cast(item)) left(item.mediaId, player.getCurrentPosition(), Math.max(0, player.getDuration()), ended);
    }

    /**
     * Each episode starts where it was left and stops at its end. Where it is gets written on pause, change, seek, stop,
     * and every few seconds while it plays.
     */
    static void follow(ExoPlayer player) {
        Runnable keeping = new Runnable() {
            @Override public void run() {
                here(player, false);
                main.postDelayed(this, KEEP_MS);
            }
        };
        player.addListener(new Player.Listener() {
            @Override public void onPositionDiscontinuity(Player.PositionInfo from, Player.PositionInfo to, int reason) {
                if (!cast(from.mediaItem)) return;
                String id = from.mediaItem.mediaId;
                long length = id.equals(held) ? heldLength : lengths.getOrDefault(id, 0L);
                if (!Objects.equals(from.windowUid, to.windowUid)) {
                    left(id, from.positionMs, length, reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION);
                } else if (reason == Player.DISCONTINUITY_REASON_SEEK) left(id, to.positionMs, length, false);
            }

            // After the one before it was written down, and before anything is said of this one.
            @Override public void onMediaItemTransition(MediaItem item, int reason) {
                player.setPauseAtEndOfMediaItems(cast(item));
                held = cast(item) ? item.mediaId : null;
                heldSize = held == null ? null : size(app, item);
                heldLength = 0;
                if (!cast(item)) return;
                long at = mark(app, item.mediaId, heldSize);
                if (at > 0) player.seekTo(at);
            }

            // After the others, so that a change of items is written down with the length of the one left.
            @Override public void onEvents(Player p, Player.Events events) {
                MediaItem now = p.getCurrentMediaItem();
                if (now != null && now.mediaId.equals(held) && p.getDuration() != C.TIME_UNSET) heldLength = p.getDuration();
            }

            @Override public void onIsPlayingChanged(boolean playing) {
                main.removeCallbacks(keeping);
                if (playing) main.postDelayed(keeping, KEEP_MS);
                else here(player, false);
            }

            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_ENDED) here(player, true);
            }
        });
    }

    /** It is gone for the owner at once; the file is deleted after a wait. Main thread only. */
    static void erase(Context context, String id) {
        ExoPlayer player = Playback.player();
        // All of the queue goes with what plays; its position is written on the way out.
        if (player != null && player.getCurrentMediaItem() != null && player.getCurrentMediaItem().mediaId.equals(id)) {
            Playback.drop(0, player.getMediaItemCount());
        }
        Context app = context.getApplicationContext();
        Runnable deleting = () -> {
            waiting.remove(id);
            thread.execute(() -> delete(app, id));
        };
        Runnable before = waiting.put(id, deleting);
        if (before != null) main.removeCallbacks(before);
        main.postDelayed(deleting, WAIT_MS);
    }

    /** Taken back in time: the file stays. Main thread only. */
    static void spare(String id) {
        Runnable deleting = waiting.remove(id);
        if (deleting != null) main.removeCallbacks(deleting);
    }

    private static void delete(Context app, String id) {
        if (!deleted(app, id)) {
            Phone.tell(Phone.REFUSED, id.getBytes(StandardCharsets.UTF_8));
            return;
        }
        marks(app).remove(id);
        markedSizes.remove(id);
        writeMarks(app);
        episodes.removeIf(e -> e.id.equals(id));
        main.post(() -> read(app));
    }

    /** Only an audio file that was found in the chosen folder, never a directory, and only where the provider allows it. */
    private static boolean deleted(Context app, String id) {
        Uri tree = tree(app);
        if (tree == null || !tree.equals(of) || episodes.stream().noneMatch(e -> e.id.equals(id))) return false;
        Uri file = uri(tree, id);
        String[] columns = {Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_FLAGS};
        ContentResolver resolver = app.getContentResolver();
        try (Cursor c = resolver.query(file, columns, null, null, null)) {
            return c != null && c.moveToNext() && Rules.playable(c.getString(0), c.getString(1))
                    && (c.getInt(2) & Document.FLAG_SUPPORTS_DELETE) != 0 && DocumentsContract.deleteDocument(resolver, file);
        } catch (FileNotFoundException | RuntimeException e) {
            Log.w("bloodbeat", "episode not deleted", e);
            return false;
        }
    }

    /** What needs no phone, so that it can be tried on its own. */
    static final class Rules {
        static final long HEARD = -1;

        private Rules() {}

        /** Where an episode stands after it was left at {@code ms}: there, 0, or HEARD; as `Episode.left` in Blood. */
        static long mark(long before, long ms, long length, boolean ended) {
            if (ended) return HEARD;
            if (ms < 5_000) return before == HEARD ? HEARD : 0;
            return length > 0 && ms + 15_000 >= length ? HEARD : ms;
        }

        /** Sound or video, by its type or its ending. Playlists call themselves sound too. */
        static boolean playable(String name, String mime) {
            if (name == null || mime == null || mime.equals(Document.MIME_TYPE_DIR)) return false;
            return mime.equals("application/ogg") || mime.startsWith("audio/") && !mime.contains("url") && !mime.contains("scpl") && !mime.contains("midi")
                    || mime.startsWith("video/") || name.matches("(?i).*\\.(mp3|m4a|m4b|aac|ogg|oga|opus|flac|wav|mka|mkv|mp4|m4v|webm|mov)");
        }

        /** Hidden ones, and what desktops leave of the trash on a card. */
        static boolean hidden(String name) {
            return name.startsWith(".") || name.equalsIgnoreCase("$RECYCLE.BIN") || name.equalsIgnoreCase("LOST.DIR");
        }

        static String title(String name) {
            int dot = name.lastIndexOf('.');
            return dot > 0 ? name.substring(0, dot) : name;
        }

        /** Whether the document {@code id} is the folder or lies in it, as far as ids are paths. */
        static boolean within(String folder, String id) {
            return id.equals(folder) || id.startsWith(folder.endsWith(":") ? folder : folder + "/");
        }
    }
}
