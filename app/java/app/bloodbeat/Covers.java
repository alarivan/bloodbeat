package app.bloodbeat;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ColorSpace;
import android.graphics.ImageDecoder;
import android.graphics.Rect;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.util.Base64;
import android.util.Size;

import androidx.media3.common.util.BitmapLoader;
import androidx.media3.common.util.Util;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.ListeningExecutorService;
import com.google.common.util.concurrent.MoreExecutors;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.Executors;

/** Reads the covers Blood asks for, on threads of its own. An album without one stays blank. */
final class Covers {
    private static final ListeningExecutorService threads = MoreExecutors.listeningDecorator(Executors.newFixedThreadPool(2));
    private static final long DISK_BYTES = 100L * 1024 * 1024;
    /** The most pixels a picture may have: what is larger is taken for a trick, being beyond any camera's cover. */
    private static final long PIXELS = 40_000_000;
    /** In a web cover's fragment, before {@link Http#authority} of the addon that named it. */
    static final String FROM = "from=";

    private Covers() {}

    /** The address of the picture inside a sound file. */
    static String in(Uri sound) {
        return sound.buildUpon().fragment("inside").build().toString();
    }

    /** A picture's name is a digit for its size, as {@code core/app.blood} has them, then the cover's address. */
    static void want(Context context, String key) {
        threads.execute(() -> {
            char kind = key.charAt(0);
            int side = kind == '0' ? 144 : kind == '3' ? 720 : 288;
            try {
                Bitmap found = load(context, Uri.parse(key.substring(1)), side);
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

    /** The session reads the same cache rather than downloading a cover a second time. */
    static BitmapLoader forSession(Context context) {
        Context app = context.getApplicationContext();
        return new BitmapLoader() {
            @Override public boolean supportsMimeType(String mimeType) { return Util.isBitmapFactorySupportedMimeType(mimeType); }

            @Override public ListenableFuture<Bitmap> decodeBitmap(byte[] data) {
                return threads.submit(() -> decode(data, 288));
            }

            @Override public ListenableFuture<Bitmap> loadBitmap(Uri uri) {
                return threads.submit(() -> load(app, uri, 288));
            }
        };
    }

    private static Bitmap load(Context app, Uri uri, int side) throws IOException {
        if ("content".equals(uri.getScheme())) return onPhone(app, uri, side);
        // Plain http too: an addon on a home network has its covers there.
        if (!"https".equals(uri.getScheme()) && !"http".equals(uri.getScheme())) throw new IOException("No cover");
        File file = new File(new File(app.getCacheDir(), "covers"), name(uri.toString()));
        byte[] cached = read(file);
        if (cached != null) return decode(cached, side);
        String mark = uri.getFragment();
        byte[] fresh = Http.image(uri.buildUpon().fragment(null).toString(),
                mark != null && mark.startsWith(FROM) ? mark.substring(FROM.length()) : null);
        Bitmap result = decode(fresh, side);
        write(file, fresh, DISK_BYTES);
        return result;
    }

    /**
     * A picture inside a sound file, which may be of any size; one too large for the app's memory is none. One at a time,
     * so that several large ones do not fill it together.
     */
    static synchronized byte[] embedded(MediaMetadataRetriever r) {
        try {
            return r.getEmbeddedPicture();
        } catch (OutOfMemoryError e) {
            return null;
        }
    }

    private static Bitmap onPhone(Context app, Uri uri, int side) throws IOException {
        Uri file = uri.buildUpon().fragment(null).build();
        // The folder may have been taken back since, or the file be gone.
        try {
            // A file of its own is decoded as it is read, at the size wanted, however large it is.
            if (uri.getFragment() == null) return decode(ImageDecoder.createSource(app.getContentResolver(), file), side);
            try (MediaMetadataRetriever r = new MediaMetadataRetriever()) {
                r.setDataSource(app, file);
                byte[] picture = embedded(r);
                return decode(picture == null ? new byte[0] : picture, side);
            }
        } catch (RuntimeException | OutOfMemoryError e) {
            throw new IOException("No cover");
        }
    }

    private static Bitmap decode(byte[] data, int side) throws IOException {
        if (data.length == 0) throw new IOException("No cover");
        return decode(ImageDecoder.createSource(ByteBuffer.wrap(data)), side);
    }

    private static Bitmap decode(ImageDecoder.Source from, int side) throws IOException {
        try {
            return ImageDecoder.decodeBitmap(from, (decoder, info, source) -> {
                Size size = info.getSize();
                // A file of a few kilobytes can claim a picture that no phone holds, even to make it small.
                if ((long) size.getWidth() * size.getHeight() > PIXELS) throw new IllegalArgumentException("Too large");
                double scale = Math.min(1.0, (double) side / Math.min(size.getWidth(), size.getHeight()));
                int w = Math.max(1, (int) Math.round(size.getWidth() * scale));
                int h = Math.max(1, (int) Math.round(size.getHeight() * scale));
                int edge = Math.min(w, h), x = (w - edge) / 2, y = (h - edge) / 2;
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
                decoder.setTargetSize(w, h);
                decoder.setCrop(new Rect(x, y, x + edge, y + edge));
            });
        } catch (IOException | IllegalArgumentException e) {
            throw new IOException("No cover");
        }
    }

    /** A file's name for an address; with {@link #read} and {@link #write}, also for what {@code Http} keeps. */
    static String name(String url) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(digest, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    static synchronized byte[] read(File file) {
        if (!file.isFile()) return null;
        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            file.setLastModified(System.currentTimeMillis());
            return bytes;
        } catch (IOException e) {
            return null;
        }
    }

    /** The oldest in its folder make way when all there is more than {@code most}. */
    static synchronized void write(File file, byte[] bytes, long most) {
        File dir = file.getParentFile();
        File temp = null;
        try {
            Files.createDirectories(dir.toPath());
            temp = File.createTempFile("cover", ".new", dir);
            Files.write(temp.toPath(), bytes);
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            File[] files = dir.listFiles(File::isFile);
            if (files == null) return;
            long total = 0;
            for (File f : files) total += f.length();
            if (total > most) {
                Arrays.sort(files, Comparator.comparingLong(File::lastModified));
                for (File f : files) {
                    long size = f.length();
                    if (f.delete()) total -= size;
                    if (total <= most) break;
                }
            }
        } catch (IOException e) {
            // The picture can still be shown when the cache cannot be written.
        } finally {
            if (temp != null) temp.delete();
        }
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
