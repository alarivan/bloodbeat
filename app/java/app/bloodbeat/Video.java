package app.bloodbeat;

import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.media3.common.C;
import androidx.media3.common.VideoSize;
import androidx.media3.exoplayer.ExoPlayer;

/**
 * An episode's picture, over the player's cover: the one thing on the screen Blood does not draw. Blood says where the
 * cover stands; the picture is there only while what plays has one. Sound goes on without it. Main thread only.
 */
final class Video {
    private static TextureView view;
    /** The cover's x, y, width and height in dp, 16 bits each from the lowest; 0 for none. */
    private static long at;
    /** The player the picture comes from; null while there is none. */
    private static ExoPlayer from;

    private Video() {}

    static void on(FrameLayout whole) {
        from = null;
        at = 0;
        view = new TextureView(whole.getContext());
        view.setContentDescription("Video");
        view.setVisibility(View.GONE);
        whole.addView(view, new FrameLayout.LayoutParams(0, 0));
    }

    static void gone(ViewGroup whole) {
        if (view == null || view.getParent() != whole) return;
        hide();
        view = null;
    }

    static void at(long value) {
        at = value;
        show();
    }

    static void show() {
        ExoPlayer player = Playback.player();
        if (view == null) return;
        if (at == 0 || player == null || !player.getCurrentTracks().isTypeSelected(C.TRACK_TYPE_VIDEO)) {
            hide();
            return;
        }
        float dp = view.getResources().getDisplayMetrics().density;
        int x = (int) ((at & 0xffff) * dp), y = (int) ((at >>> 16 & 0xffff) * dp);
        int width = (int) ((at >>> 32 & 0xffff) * dp), height = (int) ((at >>> 48) * dp);
        // Whole, inside the cover's place, in its own shape.
        VideoSize size = player.getVideoSize();
        float shape = size.width > 0 && size.height > 0 ? size.width * size.pixelWidthHeightRatio / size.height : 16f / 9;
        int w = Math.min(width, Math.round(height * shape)), h = Math.min(height, Math.round(width / shape));
        FrameLayout.LayoutParams now = (FrameLayout.LayoutParams) view.getLayoutParams();
        int left = x + (width - w) / 2, top = y + (height - h) / 2;
        if (now.width != w || now.height != h || now.leftMargin != left || now.topMargin != top) {
            now.width = w;
            now.height = h;
            now.leftMargin = left;
            now.topMargin = top;
            view.setLayoutParams(now);
        }
        if (from != player) {
            from = player;
            player.setVideoTextureView(view);
        }
        view.setKeepScreenOn(player.isPlaying());
        view.setVisibility(View.VISIBLE);
    }

    private static void hide() {
        if (from != null) from.clearVideoTextureView(view);
        from = null;
        view.setVisibility(View.GONE);
    }
}
