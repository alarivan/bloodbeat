package app.bloodbeat;

import android.content.Context;
import android.os.Handler;

import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.decoder.DecoderInputBuffer;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlaybackException;
import androidx.media3.exoplayer.FormatHolder;
import androidx.media3.exoplayer.Renderer;
import androidx.media3.exoplayer.mediacodec.MediaCodecAdapter;
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo;
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector;
import androidx.media3.exoplayer.source.SampleStream;
import androidx.media3.exoplayer.video.MediaCodecVideoRenderer;
import androidx.media3.exoplayer.video.VideoRendererEventListener;

import java.nio.ByteBuffer;
import java.util.ArrayList;

/**
 * Decodes the picture only while there is somewhere to show it. The video track itself stays chosen: choosing it anew
 * makes the player seek, and the sound jumps back.
 */
final class Eye extends MediaCodecVideoRenderer {
    /** Whether a surface is given, and whether one was given since the last frame. On the player's thread, as all of this. */
    private boolean seen, returned;
    /** Pictures before this were past when the surface came: decoded on the way to the sound, not shown. */
    private long from = Long.MIN_VALUE;
    private final DecoderInputBuffer peeked = DecoderInputBuffer.newNoDataInstance();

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
        if (type == MSG_SET_VIDEO_OUTPUT) {
            returned |= !seen && message != null;
            seen = message != null;
        }
        super.handleMessage(type, message);
    }

    /**
     * Unseen, nothing is decoded. A decoder that is there is kept while it can go on from where it is: a new one can only
     * begin at a whole picture, and would show none until the next. Once a later whole picture has passed, the stream
     * goes on from that, and the decoder is let go.
     */
    @Override public void render(long position, long now) throws ExoPlaybackException {
        if (returned) {
            returned = false;
            from = position;
        }
        if (!seen && getCodec() != null) {
            // At the end all is read before all is due: the last pictures are still inside.
            if (skipSource(position) == 0 && !(atEnd() && position > getLargestQueuedPresentationTimeUs())) return;
            releaseCodec();
        }
        super.render(position, now);
        // Without a decoder Media3 only peeks, and never counts the stream as read: the player then stays on this item
        // when the next is asked for.
        if (!seen && !hasReadStreamToEnd() && atEnd()) read(SampleStream.FLAG_OMIT_SAMPLE_DATA);
    }

    private boolean atEnd() throws ExoPlaybackException {
        read(SampleStream.FLAG_OMIT_SAMPLE_DATA | SampleStream.FLAG_PEEK);
        return peeked.isEndOfStream();
    }

    private void read(int flags) throws ExoPlaybackException {
        FormatHolder holder = getFormatHolder();
        peeked.clear();
        if (readSource(holder, peeked, flags) == C.RESULT_FORMAT_READ) onInputFormatChanged(holder);
    }

    @Override protected void onPositionReset(long position, boolean joining, boolean toKeyFrame) throws ExoPlaybackException {
        from = Long.MIN_VALUE;
        super.onPositionReset(position, joining, toKeyFrame);
    }

    @Override protected boolean processOutputBuffer(long position, long now, MediaCodecAdapter codec, ByteBuffer buffer, int index,
            int flags, int samples, long time, boolean decodeOnly, boolean last, Format format) throws ExoPlaybackException {
        return super.processOutputBuffer(position, now, codec, buffer, index, flags, samples, time, decodeOnly || time < from, last, format);
    }

    @Override protected boolean shouldInitCodec(MediaCodecInfo codec) {
        return seen && super.shouldInitCodec(codec);
    }

    // Unseen there is no picture for the sound to wait for.
    @Override public boolean isReady() {
        return !seen || super.isReady();
    }
}
