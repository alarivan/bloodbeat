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
    private static volatile Map<Long, MediaItem> songs = Map.of();

    private Music() {}

    static MediaItem song(long id) {
        return songs.get(id);
    }

    /** Reads it, by title, and tells Blood. Not on the main thread. */
    static void read(Context context) {
        List<JSONObject> list = new ArrayList<>();
        Map<Long, MediaItem> found = new HashMap<>();
        String[] columns = {Media._ID, Media.TITLE, Media.ARTIST, Media.ALBUM_ID};
        try (Cursor c = context.getContentResolver().query(Media.EXTERNAL_CONTENT_URI, columns, Media.IS_MUSIC + " != 0", null, null)) {
            while (c != null && c.moveToNext()) {
                long id = c.getLong(0), album = c.getLong(3);
                String title = c.getString(1), artist = c.getString(2);
                // Android's name for none.
                if (artist == null || artist.equals("<unknown>")) artist = "";
                Uri file = ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI, id);
                list.add(new JSONObject().put("id", id).put("title", title == null ? "" : title).put("artist", artist).put("album", album));
                found.put(id, new MediaItem.Builder().setMediaId(Long.toString(id)).setUri(file).setMediaMetadata(new MediaMetadata.Builder()
                        .setTitle(title).setArtist(artist).setArtworkUri(Covers.of(album)).build()).build());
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
