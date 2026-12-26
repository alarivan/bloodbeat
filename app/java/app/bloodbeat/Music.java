package app.bloodbeat;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore.Audio.Media;

import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The music on the phone, as Android's own index has it. */
final class Music {
    /** The songs as the player takes them, by their ids. */
    private static volatile Map<String, MediaItem> songs = Map.of();

    private Music() {}

    static boolean has(String id) {
        return songs.containsKey(id);
    }

    static MediaItem song(String id) {
        MediaItem found = songs.get(id);
        // A song that is gone keeps its place in the queue, so the others keep theirs; it fails to open and is passed over.
        return found != null ? found : new MediaItem.Builder().setMediaId(id).setUri("file:///gone").build();
    }

    /** Reads it, by title, and tells Blood. Not on the main thread. */
    static void read(Context context) {
        List<JSONObject> list = new ArrayList<>();
        Map<String, MediaItem> found = new HashMap<>();
        String[] columns = {Media._ID, Media.TITLE, Media.ARTIST, Media.ALBUM_ID, Media.ALBUM, Media.TRACK, Media.YEAR,
                Media.DURATION, Media.DATE_ADDED};
        try (Cursor c = context.getContentResolver().query(Media.EXTERNAL_CONTENT_URI, columns, Media.IS_MUSIC + " != 0", null, null)) {
            while (c != null && c.moveToNext()) {
                long number = c.getLong(0), album = c.getLong(3);
                String id = "phone:" + number, title = c.getString(1), artist = c.getString(2);
                if (title == null) title = "";
                // Android's name for none.
                if (artist == null || artist.equals("<unknown>")) artist = "";
                Uri file = ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI, number);
                Uri cover = Covers.of(album);
                // A null is left out; a number below zero would spoil the whole list.
                list.add(new JSONObject().put("id", id).put("title", title).put("artist", artist).put("album", "phone:" + album)
                        .put("record", c.getString(4)).put("cover", cover.toString()).put("number", Math.max(0, c.getLong(5) % 1000))
                        .put("year", Math.max(0, c.getLong(6))).put("ms", Math.max(0, c.getLong(7))).put("added", Math.max(0, c.getLong(8))));
                found.put(id, new MediaItem.Builder().setMediaId(id).setUri(file).setMediaMetadata(new MediaMetadata.Builder()
                        .setTitle(title).setArtist(artist).setArtworkUri(cover).build()).build());
            }
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
        // By the rules of the phone's language; Android's index cannot.
        Collator order = Collator.getInstance();
        list.sort((a, b) -> order.compare(a.optString("title"), b.optString("title")));
        songs = found;
        Phone.tell(Phone.MUSIC, new JSONArray(list).toString().getBytes(StandardCharsets.UTF_8));
    }
}
