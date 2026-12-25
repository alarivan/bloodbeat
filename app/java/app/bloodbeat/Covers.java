package app.bloodbeat;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.Log;

import org.bloodlang.ui.BloodView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Reads the covers Blood asks for, on threads of its own. For now they are made up, as JPEG files of the usual size. */
final class Covers {
    /** As in {@code exports.blood}. */
    private static final int COVER = 1, SIDE = 144;
    private static final int FULL = 600;
    private static final ExecutorService threads = Executors.newFixedThreadPool(2);
    private static volatile BloodView screen;
    private static volatile File folder;

    private Covers() {}

    static void shownOn(BloodView view, File cache) {
        folder = cache;
        screen = view;
    }

    /** Called by Blood while it draws. */
    static void want(long album) {
        BloodView asking = screen;
        threads.execute(() -> {
            try {
                asking.postEvent(COVER, read(album));
            } catch (IOException e) {
                Log.w("Bloodbeat", "no cover", e);
            }
        });
    }

    private static byte[] read(long album) throws IOException {
        File file = new File(folder, album + ".jpg");
        if (!file.exists()) make(file, album);
        BitmapFactory.Options half = new BitmapFactory.Options();
        half.inSampleSize = Integer.highestOneBit(FULL / SIDE);
        Bitmap small = Bitmap.createScaledBitmap(BitmapFactory.decodeFile(file.getPath(), half), SIDE, SIDE, true);
        ByteBuffer out = ByteBuffer.allocate(8 + SIDE * SIDE * 4).order(ByteOrder.LITTLE_ENDIAN).putLong(album);
        small.copyPixelsToBuffer(out);
        return out.array();
    }

    private static void make(File file, long album) throws IOException {
        Bitmap cover = Bitmap.createBitmap(FULL, FULL, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(cover);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float hue = album * 47 % 360;
        paint.setShader(new LinearGradient(0, 0, FULL, FULL, Color.HSVToColor(new float[] { hue, .7f, .8f }),
                Color.HSVToColor(new float[] { (hue + 60) % 360, .8f, .25f }), Shader.TileMode.CLAMP));
        canvas.drawPaint(paint);
        paint.setShader(null);
        paint.setColor(0xCCFFFFFF);
        paint.setTextSize(260);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(Long.toString(album), FULL / 2f, 390, paint);
        try (OutputStream out = new FileOutputStream(file)) {
            cover.compress(Bitmap.CompressFormat.JPEG, 88, out);
        }
    }
}
