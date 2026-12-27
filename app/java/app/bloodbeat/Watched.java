package app.bloodbeat;

import android.net.Uri;

import androidx.media3.common.C;
import androidx.media3.common.util.Util;
import androidx.media3.datasource.BaseDataSource;
import androidx.media3.datasource.DataSourceException;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.HttpDataSource;
import androidx.media3.datasource.HttpUtil;
import androidx.media3.common.PlaybackException;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

/** An addon's sound. As {@code DefaultHttpDataSource}, but it looks at each redirect, which that one follows unseen. */
final class Watched extends BaseDataSource {
    private final Predicate<String> own;
    private HttpURLConnection connection;
    private InputStream in;
    private Uri uri;
    private boolean opened;
    /** What is left of what was asked; {@link C#LENGTH_UNSET} when the server does not say. */
    private long left;

    Watched(Predicate<String> own) {
        super(true);
        this.own = own;
    }

    @Override public long open(DataSpec spec) throws IOException {
        uri = spec.uri;
        transferInitializing(spec);
        Map<String, String> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        headers.putAll(spec.httpRequestHeaders);
        headers.put("Accept-Encoding", "identity");
        String range = HttpUtil.buildRangeRequestHeader(spec.position, spec.length);
        if (range != null) headers.put("Range", range);
        connection = Http.follow(new URL(spec.uri.toString()), "GET", headers, new byte[0], Http.CONNECT, Http.READ, own);
        int status = connection.getResponseCode();
        // Asked from the very end: there is nothing more.
        if (status == 416 && spec.position == HttpUtil.getDocumentSize(connection.getHeaderField("Content-Range"))) {
            opened = true;
            transferStarted(spec);
            left = 0;
            return 0;
        }
        if (status < 200 || status > 299) {
            throw new HttpDataSource.InvalidResponseCodeException(status, connection.getResponseMessage(), null,
                    connection.getHeaderFields(), spec, Util.EMPTY_BYTE_ARRAY);
        }
        in = connection.getInputStream();
        // A server that takes no notice of the range sends all from the start.
        long past = status == 200 ? spec.position : 0;
        for (long skipped = 0; skipped < past; ) {
            long n = in.skip(past - skipped);
            if (n <= 0) throw new DataSourceException(PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE);
            skipped += n;
        }
        long length = connection.getContentLengthLong();
        left = spec.length != C.LENGTH_UNSET ? spec.length : length < 0 ? C.LENGTH_UNSET : length - past;
        opened = true;
        transferStarted(spec);
        return left;
    }

    @Override public int read(byte[] bytes, int at, int length) throws IOException {
        if (length == 0) return 0;
        if (left == 0) return C.RESULT_END_OF_INPUT;
        int got = in.read(bytes, at, left == C.LENGTH_UNSET ? length : (int) Math.min(length, left));
        if (got < 0) return C.RESULT_END_OF_INPUT;
        if (left != C.LENGTH_UNSET) left -= got;
        bytesTransferred(got);
        return got;
    }

    @Override public Uri getUri() {
        return uri;
    }

    @Override public Map<String, List<String>> getResponseHeaders() {
        Map<String, List<String>> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (connection != null) {
            connection.getHeaderFields().forEach((name, values) -> {
                if (name != null) all.put(name, values);
            });
        }
        return all;
    }

    @Override public void close() {
        in = null;
        if (connection != null) connection.disconnect();
        connection = null;
        if (opened) {
            opened = false;
            transferEnded();
        }
    }
}
