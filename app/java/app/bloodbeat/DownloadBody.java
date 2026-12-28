package app.bloodbeat;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.ProtocolException;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/** Reads a complete direct audio representation, including servers that cap each byte-range reply. */
final class DownloadBody implements Closeable {
    private static final long PIECE = 8L << 20;
    private static final Pattern FIRST_RANGE = Pattern.compile("bytes=0+-[0-9]*", Pattern.CASE_INSENSITIVE);
    private static final Pattern RANGE = Pattern.compile("bytes (\\d+)-(\\d+)/(\\d+)", Pattern.CASE_INSENSITIVE);

    interface Open { HttpURLConnection get(Map<String, String> headers) throws IOException; }

    static final class Fault extends IOException {
        final String code;

        Fault(String code) { super(code); this.code = code; }
        boolean expired() { return code.equals("http:401") || code.equals("http:403") || code.equals("http:410"); }
    }

    private final Open open;
    private final Map<String, String> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final boolean narrow;
    private HttpURLConnection connection;
    private InputStream in;
    private long size = -1, position, end;
    private boolean partial;
    private String etag;

    DownloadBody(Open open, Map<String, String> sent, boolean narrow) {
        this.open = open;
        this.narrow = narrow;
        headers.putAll(sent);
        headers.put("Accept-Encoding", "identity");
        // Like playback, honor a source's initial range when it starts the file. Continuations use our own offsets.
        String first = headers.get("Range");
        if (narrow || first == null || !FIRST_RANGE.matcher(first).matches()) headers.remove("Range");
        headers.remove("If-Range");
    }

    long start() throws IOException { request(); return size; }

    private void request() throws IOException {
        // Http.follow may strip credentials on redirect. Each range starts with the original headers.
        Map<String, String> sent = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        sent.putAll(headers);
        if (narrow || position != 0) {
            String to = narrow ? Long.toString(position + Math.min(PIECE - 1, Long.MAX_VALUE - position)) : "";
            sent.put("Range", "bytes=" + position + "-" + to);
            if (etag != null && !etag.startsWith("W/")) sent.put("If-Range", etag);
        }
        connection = open.get(sent);
        int status = connection.getResponseCode();
        if (status != 200 && status != 206) throw new Fault(status >= 100 && status <= 599 ? "http:" + status : "network");
        if (manifest(connection.getContentType(), connection.getURL().getPath())) throw new Fault("manifest");
        String coding = connection.getContentEncoding();
        boolean gzip = "gzip".equalsIgnoreCase(coding) || "x-gzip".equalsIgnoreCase(coding);
        if (coding != null && !coding.equalsIgnoreCase("identity") && !gzip) throw new Fault("encoding");
        long length = connection.getContentLengthLong();
        partial = status == 206;
        if (partial) {
            if (gzip) throw new Fault("encoding");
            String range = connection.getHeaderField("Content-Range");
            var match = RANGE.matcher(range == null ? "" : range.trim());
            if (!match.matches()) throw new Fault("range");
            try {
                long first = Long.parseLong(match.group(1)), last = Long.parseLong(match.group(2)), total = Long.parseLong(match.group(3));
                if (first != position || last < first || last >= total || length >= 0 && length != last - first + 1) throw new Fault("range");
                String tag = connection.getHeaderField("ETag");
                if (position != 0 && (size != total || etag != null && !etag.equals(tag))) throw new Fault("changed");
                size = total;
                end = last + 1;
                etag = tag;
            } catch (NumberFormatException e) {
                throw new Fault("range");
            }
        } else {
            if (position != 0) throw new Fault("changed");
            size = end = gzip ? -1 : length;
        }
        in = connection.getInputStream();
        if (gzip) {
            try {
                in = new GZIPInputStream(in);
            } catch (java.io.EOFException | ProtocolException e) {
                throw new Fault("truncated");
            } catch (java.util.zip.ZipException e) {
                throw new Fault("encoding");
            }
        }
    }

    int read(byte[] into) throws IOException {
        if (partial && position == end) {
            if (position == size) return -1;
            close();
            request();
        }
        int n;
        try {
            n = in.read(into, 0, partial ? (int) Math.min(into.length, end - position) : into.length);
        } catch (java.io.EOFException | ProtocolException e) {
            throw new Fault("truncated");
        } catch (java.util.zip.ZipException e) {
            throw new Fault("encoding");
        } catch (java.io.InterruptedIOException | javax.net.ssl.SSLException e) {
            throw e;
        } catch (IOException e) {
            // Some HTTP stacks report premature EOF as plain IOException, not EOFException.
            if (end >= 0 && position < end) throw new Fault("truncated");
            throw e;
        }
        if (n < 0) {
            if (position == 0 || end >= 0 && position != end) throw new Fault("truncated");
        } else {
            position += n;
            if (end >= 0 && position > end) throw new Fault("range");
        }
        return n;
    }

    static boolean manifest(String type, String path) {
        String mime = type == null ? "" : type.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        String file = path.toLowerCase(Locale.ROOT);
        return mime.endsWith("mpegurl") || mime.equals("application/dash+xml") || file.endsWith(".m3u8") || file.endsWith(".mpd");
    }

    @Override public void close() {
        try {
            if (in != null) in.close();
        } catch (IOException ignored) {
            // A read or range check already established whether the body was complete.
        } finally {
            in = null;
            if (connection != null) connection.disconnect();
            connection = null;
        }
    }
}
