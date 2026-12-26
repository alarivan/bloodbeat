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
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Reads the covers Blood asks for, on threads of its own. An album without one stays blank. */
final class Covers {
    private static final ExecutorService threads = Executors.newFixedThreadPool(2);

    private Covers() {}

    static Uri of(long album) {
        return ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, album);
    }

    /** A picture's name is a digit for its size, as {@code core/app.blood} has them, then the cover's address. */
    static void want(Context context, String key) {
        threads.execute(() -> {
            char kind = key.charAt(0);
            int side = kind == '0' ? 144 : kind == '3' ? 720 : 288;
            try {
                Bitmap found = context.getContentResolver().loadThumbnail(Uri.parse(key.substring(1)), new Size(side, side), null);
                int edge = Math.min(found.getWidth(), found.getHeight());
                Bitmap square = Bitmap.createBitmap(found, (found.getWidth() - edge) / 2, (found.getHeight() - edge) / 2, edge, edge);
                Bitmap fit = Bitmap.createScaledBitmap(square, side, side, true).copy(Bitmap.Config.ARGB_8888, false);
                byte[] name = key.getBytes(StandardCharsets.UTF_8);
                ByteBuffer out = ByteBuffer.allocate(4 + name.length + side * side * 4).order(ByteOrder.LITTLE_ENDIAN).putInt(name.length).put(name);
                if (kind == '2') round(fit, side, out);
                else fit.copyPixelsToBuffer(out);
                Phone.tell(Phone.COVER, out.array());
            } catch (IOException e) {
                // No cover.
            }
        });
    }

    /** Cut to a circle with a soft edge; the alpha is straight, and nothing is left outside. */
    private static void round(Bitmap from, int side, ByteBuffer out) {
        int[] pixels = new int[side * side];
        from.getPixels(pixels, 0, side, 0, 0, side, side);
        float half = side / 2f;
        for (int i = 0; i < pixels.length; i++) {
            float inside = half - (float) Math.hypot(i % side + 0.5f - half, i / side + 0.5f - half);
            int c = pixels[i];
            int alpha = Math.round((c >>> 24) * Math.max(0, Math.min(1, inside + 0.5f)));
            if (alpha == 0) out.putInt(0);
            else out.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) alpha);
        }
    }
}
