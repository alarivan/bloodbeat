package app.bloodbeat;

import android.content.ContentUris;
import android.content.Context;
import android.graphics.Bitmap;
import android.provider.MediaStore;
import android.net.Uri;
import android.util.Size;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Reads the covers Blood asks for, on threads of its own. An album without one stays blank. */
final class Covers {
    /** As in {@code exports.blood}. */
    private static final int SIDE = 144, LARGE_SIDE = 720;
    private static final long LARGE = 1L << 63;
    private static final ExecutorService threads = Executors.newFixedThreadPool(2);

    private Covers() {}

    static Uri of(long album) {
        return ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, album);
    }

    static void want(Context context, long key) {
        threads.execute(() -> {
            int side = (key & LARGE) != 0 ? LARGE_SIDE : SIDE;
            try {
                Bitmap found = context.getContentResolver().loadThumbnail(of(key & ~LARGE), new Size(side, side), null);
                int edge = Math.min(found.getWidth(), found.getHeight());
                Bitmap square = Bitmap.createBitmap(found, (found.getWidth() - edge) / 2, (found.getHeight() - edge) / 2, edge, edge);
                Bitmap fit = Bitmap.createScaledBitmap(square, side, side, true).copy(Bitmap.Config.ARGB_8888, false);
                ByteBuffer out = ByteBuffer.allocate(8 + side * side * 4).order(ByteOrder.LITTLE_ENDIAN).putLong(key);
                fit.copyPixelsToBuffer(out);
                Phone.tell(Phone.COVER, out.array());
            } catch (IOException e) {
                // No cover.
            }
        });
    }
}
