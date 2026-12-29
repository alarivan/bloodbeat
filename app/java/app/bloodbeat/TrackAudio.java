package app.bloodbeat;

import androidx.annotation.OptIn;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.Tracks;
import androidx.media3.common.util.Clock;
import androidx.media3.common.util.CodecSpecificDataUtil;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.DecoderReuseEvaluation;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.analytics.DefaultAnalyticsCollector;
import androidx.media3.exoplayer.source.MediaSource.MediaPeriodId;
import androidx.media3.extractor.FlacStreamMetadata;

import java.nio.charset.StandardCharsets;

/** Source audio only: the selected track or the format fed into the audio renderer, not the audio sink. Main thread. */
@OptIn(markerClass = UnstableApi.class)
final class TrackAudio extends DefaultAnalyticsCollector implements AnalyticsListener {
    record Details(byte[] codec, boolean lossless, int depth, int rate, int channels) {}
    static final Details NONE = new Details(new byte[0], false, 0, 0, 0);

    private record Input(MediaPeriodId period, Format format, Tracks tracks) {}
    private Input current, ahead;
    private boolean dirty = true;
    private Tracks lastTracks;
    private Format lastFormat;
    private Details details = NONE;

    TrackAudio() {
        super(Clock.DEFAULT);
        addListener(this);
    }

    @Override public void onAudioInputFormatChanged(EventTime time, Format format, DecoderReuseEvaluation reuse) {
        MediaPeriodId period = time.mediaPeriodId;
        if (period == null) return;
        // The renderer may read the next item before it becomes current.
        if (period.equals(time.currentMediaPeriodId)) {
            var player = Playback.player();
            current = new Input(period, format, player == null ? null : player.getCurrentTracks());
            if (ahead != null && ahead.period.equals(period)) ahead = null;
        } else ahead = new Input(period, format, null);
        changed();
        Playback.tellSoon();
    }

    void changed() { dirty = true; }

    void clear() {
        current = ahead = null;
        changed();
    }

    Details selected(Tracks tracks) {
        if (!dirty && tracks == lastTracks) return details;
        dirty = false;
        lastTracks = tracks;
        Input input = null;
        if (current != null || ahead != null) {
            MediaPeriodId period = generateCurrentPlayerMediaPeriodEventTime().currentMediaPeriodId;
            if (ahead != null && ahead.period.equals(period)) {
                current = ahead;
                ahead = null;
            }
            if (current != null && current.period.equals(period)) input = current;
        }
        Format format = formatForSelection(tracks, input == null ? null : input.format, input != null && input.tracks == tracks);
        if (input != null && input.format != format) current = null;
        if (format != lastFormat) {
            lastFormat = format;
            details = format == null ? NONE : describe(format);
        }
        return details;
    }

    /** A renderer input describes the current selection, not just the current period. */
    static Format formatForSelection(Tracks tracks, Format input, boolean sameSnapshot) {
        Format first = null;
        int count = 0;
        boolean deselected = false, selectedId = false, deselectedId = false;
        for (Tracks.Group group : tracks.getGroups()) {
            if (group.getType() != C.TRACK_TYPE_AUDIO) continue;
            for (int i = 0; i < group.length; i++) {
                Format format = group.getTrackFormat(i);
                boolean chosen = group.isTrackSelected(i);
                if (chosen && count++ == 0) first = format;
                if (input == null) continue;
                if (input.equals(format)) {
                    if (chosen) return input;
                    deselected = true;
                }
                if (input.id != null && input.id.equals(format.id)) {
                    if (chosen) selectedId = true;
                    else deselectedId = true;
                }
            }
        }
        // The renderer can refine a format in-band. Prefer an unambiguous track ID, or an anonymous format
        // heard with the same selection, but never one known to be deselected.
        if (input != null && count > 0 && !deselected && !deselectedId
                && (selectedId || input.id == null && sameSnapshot)) return input;
        return count == 1 ? first : null;
    }

    static Details describe(Format format) {
        String mime = format.sampleMimeType == null ? "" : format.sampleMimeType;
        // The WAV passthrough extractor identifies its container; the extractor that decodes IMA ADPCM to PCM does not.
        boolean pcm = mime.equals(MimeTypes.AUDIO_RAW) && MimeTypes.AUDIO_WAV.equals(format.containerMimeType);
        String codec = switch (mime) {
            case MimeTypes.AUDIO_FLAC -> "FLAC";
            case MimeTypes.AUDIO_ALAC -> "ALAC";
            case MimeTypes.AUDIO_RAW -> pcm ? "PCM" : "";
            case MimeTypes.AUDIO_TRUEHD -> "TrueHD";
            case MimeTypes.AUDIO_AAC -> "AAC";
            case MimeTypes.AUDIO_MPEG -> "MP3";
            case MimeTypes.AUDIO_MPEG_L1 -> "MP1";
            case MimeTypes.AUDIO_MPEG_L2 -> "MP2";
            case MimeTypes.AUDIO_OPUS -> "Opus";
            case MimeTypes.AUDIO_VORBIS -> "Vorbis";
            case MimeTypes.AUDIO_AC3 -> "AC-3";
            case MimeTypes.AUDIO_E_AC3 -> "E-AC-3";
            case MimeTypes.AUDIO_E_AC3_JOC -> "E-AC-3 JOC";
            case MimeTypes.AUDIO_AC4 -> "AC-4";
            case MimeTypes.AUDIO_DTS -> "DTS";
            case MimeTypes.AUDIO_DTS_HD -> "DTS-HD";
            case MimeTypes.AUDIO_DTS_EXPRESS -> "DTS Express";
            case MimeTypes.AUDIO_DTS_X -> "DTS:X";
            case MimeTypes.AUDIO_ALAW -> "G.711 A-law";
            case MimeTypes.AUDIO_MLAW -> "G.711 μ-law";
            case MimeTypes.AUDIO_AMR_NB -> "AMR-NB";
            case MimeTypes.AUDIO_AMR_WB -> "AMR-WB";
            case MimeTypes.AUDIO_DSD -> "DSD";
            default -> "";
        };
        boolean lossless = pcm || switch (mime) {
            case MimeTypes.AUDIO_FLAC, MimeTypes.AUDIO_ALAC, MimeTypes.AUDIO_TRUEHD -> true;
            default -> false;
        };
        return new Details(codec.isEmpty() ? NONE.codec : codec.getBytes(StandardCharsets.UTF_8), lossless,
                sourceDepth(format, mime, pcm), Math.max(0, format.sampleRate), Math.max(0, format.channelCount));
    }

    private static int sourceDepth(Format format, String mime, boolean pcm) {
        if (pcm) return switch (format.pcmEncoding) {
            case C.ENCODING_PCM_8BIT -> 8;
            case C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> 16;
            case C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> 24;
            case C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN,
                    C.ENCODING_PCM_FLOAT, C.ENCODING_PCM_FLOAT_BIG_ENDIAN -> 32;
            case C.ENCODING_PCM_DOUBLE, C.ENCODING_PCM_DOUBLE_BIG_ENDIAN -> 64;
            case C.ENCODING_INVALID, Format.NO_VALUE -> 0;
            default -> 0;
        };
        if (format.initializationData.isEmpty()) return 0;
        byte[] config = format.initializationData.get(0);
        // Read the stream's encoded bit depth, not the decoder's PCM representation.
        if (mime.equals(MimeTypes.AUDIO_FLAC) && config.length >= 42 && config[0] == 'f' && config[1] == 'L'
                && config[2] == 'a' && config[3] == 'C' && (config[4] & 0x7f) == 0
                && config[5] == 0 && config[6] == 0 && config[7] == 34) {
            int bits = new FlacStreamMetadata(config, 8).bitsPerSample;
            return bits >= 4 ? bits : 0;
        }
        if (mime.equals(MimeTypes.AUDIO_ALAC) && config.length == 24 && config[4] == 0) {
            int bits = CodecSpecificDataUtil.parseAlacAudioSpecificConfig(config)[2];
            if (bits == 16 || bits == 20 || bits == 24 || bits == 32) return bits;
        }
        return 0;
    }
}
