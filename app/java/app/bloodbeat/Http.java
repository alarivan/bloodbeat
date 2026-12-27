package app.bloodbeat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.zip.GZIPInputStream;

/** The phone's HTTP wire, with no cookie store and no request details in diagnostics. */
final class Http {
    static final int CONNECT = 15_000, READ = 20_000;
    /** TorBox is asked first for every song, so it is waited for only this long. */
    static final int QUICK = 6_000;
    private static final int LIMIT = 8 * 1024 * 1024;
    private static final byte[] EMPTY = new byte[0];
    static final Reply OFFLINE = new Reply(0, EMPTY);
    private static final String TORBOX = "https://api.torbox.app/", LIST = TORBOX + "v1/api/torrents/mylist",
            LINK = TORBOX + "v1/api/torrents/requestdl", LYRICS = "https://lrclib.net/api/";
    private static final long LIST_NS = TimeUnit.MINUTES.toNanos(5), LYRICS_MS = TimeUnit.DAYS.toMillis(30), LYRICS_BYTES = 4 << 20;

    record Reply(int status, byte[] body) {}

    private record Listed(Reply reply, long until) {}
    /** An account's files by the key they were asked with; in memory only. */
    private static final Map<String, Listed> lists = new ConcurrentHashMap<>();
    private static volatile File lyrics;

    private Http() {}

    /** Lyrics are kept in here, so that they are there without a net. */
    static void keepIn(File cache) {
        lyrics = new File(cache, "lyrics");
    }

    /** An address from a list failed: the account's files may have changed. */
    static void forget() {
        lists.clear();
    }

    static boolean quick(JSONObject request) {
        return request.optString("url").startsWith(TORBOX);
    }

    static Map<String, String> headers(JSONObject message) throws JSONException {
        Map<String, String> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        JSONArray values = message.optJSONArray("headers");
        for (int i = 0; values != null && i < values.length(); i++) {
            JSONObject v = values.getJSONObject(i);
            all.put(v.getString("name"), v.getString("value"));
        }
        return all;
    }

    /** {@code own}: the host of the addon that is asked, or nothing. */
    static Reply send(JSONObject request, String own) {
        try {
            String text = request.getString("url");
            Map<String, String> headers = headers(request);
            String key = text.startsWith(LIST) ? headers.getOrDefault("Authorization", "") : null;
            if (key != null) {
                Listed had = lists.get(key);
                if (had != null && had.until - System.nanoTime() > 0) return had.reply;
            }
            File dir = lyrics;
            File kept = dir != null && text.startsWith(LYRICS) ? new File(dir, Covers.name(text)) : null;
            if (kept != null) {
                Reply had = recall(kept);
                if (had != null) return had;
            }
            boolean quick = quick(request);
            Reply reply = send(address(text), request.optString("method", "GET"), headers,
                    request.optString("body").getBytes(StandardCharsets.UTF_8), quick ? QUICK : CONNECT, quick ? QUICK : READ,
                    own::equalsIgnoreCase);
            // An answer whose body was lost on the way has none, and is not kept.
            if (key != null && reply.status == 200 && reply.body.length > 0) lists.put(key, new Listed(reply, System.nanoTime() + LIST_NS));
            if (kept != null && (reply.status == 200 || reply.status == 404) && reply.body.length > 0) keep(kept, reply);
            if (text.startsWith(LINK) && reply.status >= 400) forget();
            return reply;
        } catch (IOException | JSONException | IllegalArgumentException e) {
            return OFFLINE;
        }
    }

    /** A kept answer: when it was written, its status, then its body. */
    private static Reply recall(File file) {
        byte[] had = Covers.read(file);
        if (had == null || had.length < 12) return null;
        ByteBuffer in = ByteBuffer.wrap(had);
        if (System.currentTimeMillis() - in.getLong() > LYRICS_MS) return null;
        return new Reply(in.getInt(), Arrays.copyOfRange(had, 12, had.length));
    }

    private static void keep(File file, Reply reply) {
        Covers.write(file, ByteBuffer.allocate(12 + reply.body.length).putLong(System.currentTimeMillis()).putInt(reply.status)
                .put(reply.body).array(), LYRICS_BYTES);
    }

    /** A cover; {@code own} says which hosts are addons of the owner's. */
    static byte[] image(String url, Predicate<String> own) throws IOException {
        Reply r = send(address(url), "GET", new TreeMap<>(String.CASE_INSENSITIVE_ORDER), EMPTY, CONNECT, READ, own);
        return r.status >= 200 && r.status < 300 ? r.body : EMPTY;
    }

    /** A request that may not go where it was sent. */
    static final class Refused extends IOException {
        Refused() {
            super("Not an address this may ask");
        }
    }

    /**
     * An address on the phone itself or in a home network is asked only where it is the addon's own: no source may make
     * the phone ask a router, a lamp or another of its programs.
     */
    private static void allow(URL to, Predicate<String> own) throws Refused {
        if (own.test(to.getHost().toLowerCase(Locale.ROOT))) return;
        // shortcut: the name is looked up here and again by the connection, so a name whose answer changes between the two
        // gets through; asking by the looked-up number would break TLS.
        try {
            for (InetAddress a : InetAddress.getAllByName(to.getHost())) if (inward(a)) throw new Refused();
        } catch (UnknownHostException e) {
            // Nothing to reach; the connection says so.
        }
    }

    /** Also Tailscale's range, and the local ones of IPv6. */
    private static boolean inward(InetAddress a) {
        byte[] b = a.getAddress();
        return a.isLoopbackAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress() || a.isAnyLocalAddress() || a.isMulticastAddress()
                || b.length == 4 && (b[0] == 0 || b[0] == 100 && (b[1] & 0xc0) == 64) || b.length == 16 && (b[0] & 0xfe) == 0xfc;
    }

    static URL address(String text) throws IOException {
        URL url = new URL(text);
        if ((!"https".equals(url.getProtocol()) && !"http".equals(url.getProtocol())) || url.getHost().isEmpty() || url.getUserInfo() != null) {
            throw new MalformedURLException("Not an HTTP address");
        }
        return url;
    }

    /** The connection that answers, after its redirects: each is looked at, and https is not left for plain http. */
    static HttpURLConnection follow(URL url, String method, Map<String, String> headers, byte[] body, int connect, int read,
            Predicate<String> own) throws IOException {
        allow(url, own);
        for (int hop = 0; ; hop++) {
            HttpURLConnection conn = (HttpURLConnection) Wire.to(url).openConnection();
            boolean stays = false;
            try {
                conn.setConnectTimeout(connect);
                conn.setReadTimeout(read);
                conn.setUseCaches(false);
                conn.setInstanceFollowRedirects(false);
                conn.setRequestMethod(method);
                if (!headers.containsKey("Accept-Encoding")) conn.setRequestProperty("Accept-Encoding", "gzip");
                for (var e : headers.entrySet()) conn.setRequestProperty(e.getKey(), e.getValue());
                // An empty POST still says its length.
                if (body.length != 0 || method.equals("POST")) {
                    conn.setDoOutput(true);
                    conn.setFixedLengthStreamingMode(body.length);
                    try (OutputStream out = conn.getOutputStream()) { out.write(body); }
                }
                int status = conn.getResponseCode();
                String next = conn.getHeaderField("Location");
                if (next == null || status != 301 && status != 302 && status != 303 && status != 307 && status != 308) {
                    stays = true;
                    return conn;
                }
                if (hop == 10) throw new IOException("Too many redirects");
                URL to = address(new URL(url, next).toExternalForm());
                if (url.getProtocol().equals("https") && !to.getProtocol().equals("https")) throw new Refused();
                allow(to, own);
                if (!sameOrigin(url, to)) {
                    // An addon's redirect must not hand its credentials to another origin.
                    headers.remove("Authorization");
                    headers.remove("Proxy-Authorization");
                    headers.remove("Cookie");
                }
                if ((status == 303 && !method.equals("HEAD")) || ((status == 301 || status == 302) && method.equals("POST"))) {
                    method = "GET";
                    body = EMPTY;
                    headers.remove("Content-Length");
                    headers.remove("Content-Type");
                }
                url = to;
            } finally {
                if (!stays) conn.disconnect();
            }
        }
    }

    private static Reply send(URL url, String method, Map<String, String> headers, byte[] body, int connect, int read,
            Predicate<String> own) {
        int status = 0;
        HttpURLConnection conn = null;
        try {
            conn = follow(url, method, headers, body, connect, read, own);
            status = conn.getResponseCode();
            if (method.equals("HEAD")) return new Reply(status, EMPTY);
            try (InputStream raw = status >= 400 ? conn.getErrorStream() : conn.getInputStream()) {
                if (raw == null) return new Reply(status, EMPTY);
                if ("gzip".equalsIgnoreCase(conn.getContentEncoding())) {
                    try (InputStream zipped = new GZIPInputStream(raw)) { return new Reply(status, read(zipped)); }
                }
                return new Reply(status, read(raw));
            }
        } catch (Refused e) {
            return new Reply(403, EMPTY);
        } catch (IOException | IllegalArgumentException e) {
            return status > 0 ? new Reply(status, EMPTY) : OFFLINE;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static boolean sameOrigin(URL a, URL b) {
        int ap = a.getPort() == -1 ? a.getDefaultPort() : a.getPort();
        int bp = b.getPort() == -1 ? b.getDefaultPort() : b.getPort();
        return a.getProtocol().equals(b.getProtocol()) && a.getHost().equalsIgnoreCase(b.getHost()) && ap == bp;
    }

    private static byte[] read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] chunk = new byte[16 * 1024];
        int n;
        while ((n = in.read(chunk)) != -1) {
            if (n > LIMIT - out.size()) throw new IOException("Response too large");
            out.write(chunk, 0, n);
        }
        return out.toByteArray();
    }
}
