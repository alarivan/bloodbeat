package app.bloodbeat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;

/** The phone's HTTP wire, with no cookie store and no request details in diagnostics. */
final class Http {
    static final int CONNECT = 15_000, READ = 20_000;
    private static final int LIMIT = 8 * 1024 * 1024;
    private static final byte[] EMPTY = new byte[0];
    private static final Reply OFFLINE = new Reply(0, EMPTY);

    record Reply(int status, byte[] body) {}

    private Http() {}

    static Map<String, String> headers(JSONObject message) throws JSONException {
        Map<String, String> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        JSONArray values = message.optJSONArray("headers");
        for (int i = 0; values != null && i < values.length(); i++) {
            JSONObject v = values.getJSONObject(i);
            all.put(v.getString("name"), v.getString("value"));
        }
        return all;
    }

    static Reply send(JSONObject request) {
        try {
            URL url = address(request.getString("url"));
            return send(url, request.optString("method", "GET"), headers(request), request.optString("body").getBytes(StandardCharsets.UTF_8));
        } catch (IOException | JSONException | IllegalArgumentException e) {
            return OFFLINE;
        }
    }

    static byte[] image(String url) throws IOException {
        Reply r = send(address(url), "GET", new TreeMap<>(String.CASE_INSENSITIVE_ORDER), EMPTY);
        return r.status >= 200 && r.status < 300 ? r.body : EMPTY;
    }

    static URL address(String text) throws IOException {
        URL url = new URL(text);
        if ((!"https".equals(url.getProtocol()) && !"http".equals(url.getProtocol())) || url.getHost().isEmpty() || url.getUserInfo() != null) {
            throw new MalformedURLException("Not an HTTP address");
        }
        return url;
    }

    private static Reply send(URL url, String method, Map<String, String> headers, byte[] body) {
        int status = 0;
        for (int hop = 0; hop <= 10; hop++) {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(CONNECT);
                conn.setReadTimeout(READ);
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
                status = conn.getResponseCode();
                String next = conn.getHeaderField("Location");
                if (next != null && (status == 301 || status == 302 || status == 303 || status == 307 || status == 308)) {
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
                    url = to;
                    continue;
                }
                if (method.equals("HEAD")) return new Reply(status, EMPTY);
                try (InputStream raw = status >= 400 ? conn.getErrorStream() : conn.getInputStream()) {
                    if (raw == null) return new Reply(status, EMPTY);
                    if ("gzip".equalsIgnoreCase(conn.getContentEncoding())) {
                        try (InputStream zipped = new GZIPInputStream(raw)) { return new Reply(status, read(zipped)); }
                    }
                    return new Reply(status, read(raw));
                }
            } catch (IOException | IllegalArgumentException e) {
                break;
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
        return status > 0 ? new Reply(status, EMPTY) : OFFLINE;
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
