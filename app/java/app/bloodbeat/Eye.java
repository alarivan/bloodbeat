package app.bloodbeat;

import android.content.Context;
import android.os.Handler;

import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlaybackException;
import androidx.media3.exoplayer.Renderer;
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo;
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector;
import androidx.media3.exoplayer.video.MediaCodecVideoRenderer;
import androidx.media3.exoplayer.video.VideoRendererEventListener;

import java.util.ArrayList;

/**
 * Decodes the picture only while there is somewhere to show it. The video track itself stays chosen: choosing it anew
 * makes the player seek, and the sound jumps back.
 */
final class Eye extends MediaCodecVideoRenderer {
    /** Whether a surface is given. On the player's thread, as all of this. */
    private boolean seen;

    private Eye(Builder builder) {
        super(builder);
    }

    /** What an ExoPlayer is made of, with this for the picture. */
    static DefaultRenderersFactory factory(Context context) {
        return new DefaultRenderersFactory(context) {
            @Override protected void buildVideoRenderers(Context context, int extensions, MediaCodecSelector selector, boolean fallback,
                    Handler handler, VideoRendererEventListener listener, long joining, ArrayList<Renderer> out) {
                out.add(new Eye(new Builder(context).setCodecAdapterFactory(getCodecAdapterFactory()).setMediaCodecSelector(selector)
                        .setEnableDecoderFallback(fallback).setEventHandler(handler).setEventListener(listener)
                        .setMaxDroppedFramesToNotify(MAX_DROPPED_VIDEO_FRAME_COUNT_TO_NOTIFY).setAllowedJoiningTimeMs(joining)));
            }
        };
    }

    @Override public void handleMessage(int type, Object message) throws ExoPlaybackException {
        if (type == MSG_SET_VIDEO_OUTPUT) seen = message != null;
        super.handleMessage(type, message);
    }

    /**
     * Unseen, nothing is decoded. A decoder that is there is kept while it can go on from where it is: a new one can only
     * begin at a whole picture, and would show none until the next. Once a later whole picture has passed, the stream
     * goes on from that, and the decoder is let go.
     */
    @Override public void render(long position, long now) throws ExoPlaybackException {
        if (!seen && getCodec() != null) {
            if (skipSource(position) == 0) return;
            releaseCodec();
        }
        super.render(position, now);
    }

    @Override protected boolean shouldInitCodec(MediaCodecInfo codec) {
        return seen && super.shouldInitCodec(codec);
    }

    // Unseen there is no picture to wait for, at the start or at the end. Media3 alone would never see the end of a
    // stream that no decoder reads, and the clock would run past it.
    @Override public boolean isReady() {
        return !seen || super.isReady();
    }

    @Override public boolean isEnded() {
        return !seen || super.isEnded();
    }
}
