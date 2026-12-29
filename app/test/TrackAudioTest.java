package app.bloodbeat;

import androidx.annotation.OptIn;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.TrackGroup;
import androidx.media3.common.Tracks;
import androidx.media3.common.util.UnstableApi;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/** Regression cases on the Android runtime using Media3's actual Format and Tracks types. */
@OptIn(markerClass = UnstableApi.class)
public final class TrackAudioTest {
    private static Format audio(String id, String type, int hz) {
        return new Format.Builder().setId(id).setSampleMimeType(type).setSampleRate(hz).build();
    }

    private static Tracks.Group group(String id, boolean adaptive, Format[] formats, boolean... selected) {
        int[] supported = new int[formats.length];
        Arrays.fill(supported, C.FORMAT_HANDLED);
        return new Tracks.Group(new TrackGroup(id, formats), adaptive, supported, selected);
    }

    private static void details(Format format, String expected, int rate) {
        if (format == null) throw new AssertionError("No format for " + expected);
        TrackAudio.Details actual = TrackAudio.describe(format);
        if (!expected.equals(new String(actual.codec(), StandardCharsets.UTF_8)) || actual.rate() != rate) {
            throw new AssertionError("Wrong selected format: " + format);
        }
    }

    public static void main(String[] args) {
        Format a = audio("a", MimeTypes.AUDIO_FLAC, 44_100);
        Format b = audio("b", MimeTypes.AUDIO_AAC, 48_000);
        Tracks switched = new Tracks(List.of(group("a", false, new Format[]{a}, false), group("b", false, new Format[]{b}, true)));
        // Tracks changed in the same period before the next renderer input callback.
        details(TrackAudio.formatForSelection(switched, a, true), "AAC", 48_000);
        details(TrackAudio.formatForSelection(switched, a.buildUpon().setSampleRate(96_000).build(), false), "AAC", 48_000);
        details(TrackAudio.formatForSelection(switched, b.buildUpon().setSampleRate(96_000).build(), false), "AAC", 96_000);

        Format anonymous = audio(null, MimeTypes.AUDIO_FLAC, 44_100);
        Tracks removed = new Tracks(List.of(group("b", false, new Format[]{b}, true)));
        details(TrackAudio.formatForSelection(removed, anonymous, false), "AAC", 48_000);
        Tracks unknown = new Tracks(List.of(group("other", false, new Format[]{audio("other", "audio/x-unknown", Format.NO_VALUE)}, true)));
        details(TrackAudio.formatForSelection(unknown, a, false), "", 0);

        Format low = audio(null, MimeTypes.AUDIO_AAC, 22_050);
        Format high = audio(null, MimeTypes.AUDIO_AAC, 48_000);
        Tracks adaptive = new Tracks(List.of(group("adaptive", true, new Format[]{low, high}, true, true)));
        if (TrackAudio.formatForSelection(adaptive, null, false) != null) throw new AssertionError("Guessed adaptive format");
        details(TrackAudio.formatForSelection(adaptive, high, false), "AAC", 48_000);
        details(TrackAudio.formatForSelection(adaptive, high.buildUpon().setSampleRate(96_000).build(), true), "AAC", 96_000);
        if (TrackAudio.formatForSelection(Tracks.EMPTY, high, true) != null) throw new AssertionError("Kept deselected audio");
        System.out.println("TrackAudio selection regressions passed");
    }
}
