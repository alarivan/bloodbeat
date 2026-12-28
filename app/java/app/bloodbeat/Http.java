package app.bloodbeat;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.MalformedURLException;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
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

    /** {@code own}: {@link #authority} of the addon that is asked, or nothing. */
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
                    request.optString("body").getBytes(StandardCharsets.UTF_8), quick ? QUICK : CONNECT, quick ? QUICK : READ, own);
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

    /**
     * A cover. {@code from} is the addon that named it, where that is known; a cover saved earlier does not say, and then
     * it is one of the owner's addons only when it is at that very host and port.
     */
    static byte[] image(String url, String from) throws IOException {
        URL to = address(url);
        if (from == null) from = addons.contains(authority(to)) ? authority(to) : "";
        Reply r = send(to, "GET", new TreeMap<>(String.CASE_INSENSITIVE_ORDER), EMPTY, CONNECT, READ, from);
        return r.status >= 200 && r.status < 300 ? r.body : EMPTY;
    }

    static final class Redirects extends IOException {
        Redirects() { super("Too many redirects"); }
    }

    /** A request that may not go where it was sent. */
    static final class Refused extends IOException {
        Refused() {
            super("Not an address this may ask");
        }
    }

    /** {@link #authority} of each addon the owner added; {@link Kept} hands them over. */
    static volatile Set<String> addons = Set.of();
    /** For each addon asked so far, whether its name led home when it was first seen. */
    static volatile SharedPreferences notes;

    /** Set with {@link #notes}, to say a word with. */
    static volatile Context app;
    private static final Set<String> hinted = ConcurrentHashMap.newKeySet();

    /**
     * An addon's own name leads home, though it did not when it was added or first asked, maybe away from home: once, he
     * is told what to do about it, if it is his.
     */
    private static void hint(String host) {
        Context on = app;
        if (on == null || !hinted.add(host)) return;
        new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(on,
                host + " now leads into your home network. If it is yours, add the addon again at home.", Toast.LENGTH_LONG).show());
    }

    /** An addon's host and port, the host as {@link Reach#spelled}. */
    static String authority(URL url) throws MalformedURLException {
        URL spelled = Reach.spelled(url);
        return spelled.getHost() + ":" + Reach.port(spelled);
    }

    /**
     * The addon at {@code at}. Whether it is at home is noted the first time it is asked and again when it is added, so that
     * a name that is pointed home later gets nothing by it.
     */
    private static Reach.Own own(String at) {
        if (at.isEmpty()) return null;
        int colon = at.lastIndexOf(':');
        String host = at.substring(0, colon);
        int port = Integer.parseInt(at.substring(colon + 1));
        SharedPreferences noted = notes;
        if (noted != null && noted.contains(at)) return new Reach.Own(host, port, noted.getBoolean(at, false));
        boolean home;
        try {
            home = Reach.home(Wire.lookup(host), near());
        } catch (UnknownHostException e) {
            return null;
        }
        if (noted != null) noted.edit().putBoolean(at, home).apply();
        return new Reach.Own(host, port, home);
    }

    /** The IPv6 networks the phone is in. */
    private static List<Reach.Net> near() {
        List<Reach.Net> near = new ArrayList<>();
        try {
            for (NetworkInterface face : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (InterfaceAddress a : face.getInterfaceAddresses()) {
                    if (a.getAddress() instanceof Inet6Address && a.getNetworkPrefixLength() > 0) {
                        near.add(new Reach.Net(a.getAddress(), a.getNetworkPrefixLength()));
                    }
                }
            }
        } catch (SocketException | NullPointerException e) {
            // Android has been seen to fail so; the other rules stand.
        }
        return near;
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
            String own) throws IOException {
        Reach.Own addon = own(own);
        URL from = null;
        for (int hop = 0; ; hop++) {
            url = Reach.spelled(url);
            // shortcut: the name is looked up here and again by the connection, so a name whose answer changes between the
            // two gets through; asking by the looked-up number would break TLS.
            if (!Wire.lets(url) && !Reach.may(from, url, addon, Wire::lookup, near())) {
                if (addon != null && !addon.home() && url.getHost().equals(addon.host())) hint(addon.host());
                throw new Refused();
            }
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
                if (hop == 10) throw new Redirects();
                URL to = address(new URL(url, next).toExternalForm());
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
                from = url;
                url = to;
            } finally {
                if (!stays) conn.disconnect();
            }
        }
    }

    private static Reply send(URL url, String method, Map<String, String> headers, byte[] body, int connect, int read, String own) {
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
