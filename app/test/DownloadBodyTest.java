package app.bloodbeat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.zip.GZIPOutputStream;

/** Run with javac on DownloadBody.java and this file, then java app.bloodbeat.DownloadBodyTest. */
public final class DownloadBodyTest {
    private static final byte[] AUDIO = new byte[97_321];
    private static final int CAP = 32_000;

    private static void reply(HttpExchange x, int code, long length, byte[] bytes) throws IOException {
        x.sendResponseHeaders(code, length);
        try (var out = x.getResponseBody()) { out.write(bytes); }
    }

    private static void endpoint(HttpExchange x) throws IOException {
        try (x) {
            var h = x.getRequestHeaders();
            String path = x.getRequestURI().getPath();
            switch (path) {
                case "/cap", "/bad-range", "/wrong-size", "/changed" -> {
                    String range = h.getFirst("Range");
                    int start = range == null ? 0 : Integer.parseInt(range.substring(6, range.indexOf('-')));
                    if (path.equals("/bad-range")) start++;
                    int end = Math.min(start + CAP, AUDIO.length);
                    int size = AUDIO.length + (path.equals("/changed") && start != 0 ? 1 : 0);
                    x.getResponseHeaders().set("ETag", "\"audio\"");
                    x.getResponseHeaders().set("Content-Range", "bytes " + start + "-" + (end - 1) + "/" + size);
                    reply(x, 206, end - start + (path.equals("/wrong-size") ? 1 : 0), Arrays.copyOfRange(AUDIO, start, end));
                }
                case "/chunked" -> reply(x, 200, 0, AUDIO);
                case "/gzip" -> {
                    var zipped = new ByteArrayOutputStream();
                    try (var out = new GZIPOutputStream(zipped)) { out.write(AUDIO); }
                    x.getResponseHeaders().set("Content-Encoding", "gzip");
                    reply(x, 200, zipped.size(), zipped.toByteArray());
                }
                case "/short-gzip" -> {
                    x.getResponseHeaders().set("Content-Encoding", "gzip");
                    reply(x, 200, 2, new byte[] { 0x1f, (byte) 0x8b });
                }
                case "/short" -> reply(x, 200, AUDIO.length, Arrays.copyOf(AUDIO, CAP));
                case "/expired" -> reply(x, 403, -1, new byte[0]);
                case "/manifest" -> {
                    x.getResponseHeaders().set("Content-Type", "application/vnd.apple.mpegurl; charset=utf-8");
                    reply(x, 200, 1, new byte[1]);
                }
                case "/large" -> {
                    x.sendResponseHeaders(200, 1L << 42);
                    var out = x.getResponseBody();
                    out.write(0);
                    out.flush();
                }
                case "/delayed" -> {
                    x.sendResponseHeaders(200, 0);
                    try (var out = x.getResponseBody()) {
                        out.write(AUDIO, 0, CAP);
                        out.flush();
                        Thread.sleep(500);
                    } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                }
                default -> reply(x, 404, -1, new byte[0]);
            }
        }
    }

    private static DownloadBody body(int port, String path, boolean narrow) {
        return new DownloadBody(sent -> {
            var c = (HttpURLConnection) new URL("http://127.0.0.1:" + port + path).openConnection();
            c.setConnectTimeout(2000);
            c.setReadTimeout(path.equals("/delayed") ? 150 : 2000);
            sent.forEach(c::setRequestProperty);
            return c;
        }, Map.of(), narrow);
    }

    private static byte[] read(DownloadBody file) throws IOException {
        var bytes = new ByteArrayOutputStream();
        var buffer = new byte[8192];
        for (int n; (n = file.read(buffer)) != -1;) bytes.write(buffer, 0, n);
        return bytes.toByteArray();
    }

    private static void complete(int port, String path, long length, boolean narrow) throws IOException {
        try (var file = body(port, path, narrow)) {
            if (file.start() != length || !Arrays.equals(read(file), AUDIO)) throw new AssertionError(path);
        }
    }

    private static void fails(int port, String path, String code) throws IOException {
        try (var file = body(port, path, false)) {
            file.start();
            read(file);
            throw new AssertionError(path + " completed");
        } catch (DownloadBody.Fault fault) {
            if (!fault.code.equals(code)) throw new AssertionError(path + " returned " + fault.code);
        }
    }

    public static void main(String[] args) throws Exception {
        new java.util.Random(240).nextBytes(AUDIO);
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var threads = Executors.newCachedThreadPool();
        server.setExecutor(threads);
        server.createContext("/", DownloadBodyTest::endpoint);
        server.start();
        try {
            int port = server.getAddress().getPort();
            complete(port, "/cap", AUDIO.length, false);
            complete(port, "/cap", AUDIO.length, true);
            complete(port, "/gzip", -1, false);
            complete(port, "/chunked", -1, false);
            fails(port, "/bad-range", "range");
            fails(port, "/wrong-size", "range");
            fails(port, "/changed", "changed");
            fails(port, "/short", "truncated");
            fails(port, "/short-gzip", "truncated");
            fails(port, "/expired", "http:403");
            fails(port, "/manifest", "manifest");
            try (var file = body(port, "/large", false)) {
                if (file.start() != 1L << 42) throw new AssertionError("large length");
            }
            try (var file = body(port, "/delayed", false)) {
                file.start();
                if (file.read(new byte[CAP]) <= 0) throw new AssertionError("no progress before stall");
                read(file);
                throw new AssertionError("stalled response ended without timing out");
            } catch (SocketTimeoutException expected) { /* Idle read timeout is not an EOF. */ }
            System.out.println("13 loopback HTTP cases passed");
        } finally {
            server.stop(0);
            threads.shutdownNow();
        }
    }
}
