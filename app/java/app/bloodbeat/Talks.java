package app.bloodbeat;

import org.json.JSONException;
import org.json.JSONObject;

import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Speaks to Blood on one thread, lending the time between turns to a few HTTP workers. */
final class Talks {
    /** Blood reads deeply nested answers on this stack, so it is larger than a thread's usual one. */
    private static final ScheduledExecutorService blood = Executors.newSingleThreadScheduledExecutor(r -> new Thread(null, r, "source talks", 8 << 20));
    private static final ExecutorService net = Executors.newFixedThreadPool(4, r -> new Thread(r, "source HTTP"));

    // Also a process with no screen asks, for a queue taken up again.
    static {
        System.loadLibrary("bloodbeat");
    }

    private Talks() {}

    private static native long open(byte[] question);
    private static native long orders(byte[] kept, byte[] songs);
    private static native byte[] says(long handle);
    private static native boolean hear(long handle, int status, byte[] body);
    private static native void close(long handle);

    static byte[] bytes(JSONObject value) { return value.toString().getBytes(StandardCharsets.UTF_8); }

    /** What the player is given for these online songs, a line each, by what is written down. Waits for it. */
    static String[] renewed(byte[] kept, byte[] songs) {
        try {
            return blood.submit(() -> {
                long handle = orders(kept, songs);
                byte[] lines = handle == 0 ? null : says(handle);
                if (handle != 0) close(handle);
                return lines == null ? new String[0] : new String(lines, StandardCharsets.UTF_8).split("\n", -1);
            }).get();
        } catch (InterruptedException | ExecutionException e) {
            throw new AssertionError(e);
        }
    }

    static CompletableFuture<JSONObject> ask(byte[] question) {
        CompletableFuture<JSONObject> out = new CompletableFuture<>();
        String own = own(question);
        blood.execute(() -> {
            if (!out.isCancelled()) turn(open(question), own, out);
        });
        return out;
    }

    /** The host of the addon a question is put to, which may be one at home; nothing for another source. */
    private static String own(byte[] question) {
        try {
            JSONObject addon = new JSONObject(new String(question, StandardCharsets.UTF_8)).optJSONObject("addon");
            return addon == null ? "" : new URL(addon.getString("base")).getHost();
        } catch (JSONException | MalformedURLException e) {
            return "";
        }
    }

    private static void turn(long handle, String own, CompletableFuture<JSONObject> out) {
        if (handle != 0 && !out.isCancelled()) {
            byte[] wire = says(handle);
            if (wire != null) {
                try {
                    JSONObject turn = new JSONObject(new String(wire, StandardCharsets.UTF_8));
                    JSONObject answer = turn.optJSONObject("done");
                    if (answer != null) {
                        close(handle);
                        out.complete(answer);
                        return;
                    }
                    JSONObject request = turn.getJSONObject("send");
                    boolean[] heard = {false};
                    // On `blood` only; whichever comes first.
                    Consumer<Http.Reply> answered = reply -> {
                        if (heard[0]) return;
                        heard[0] = true;
                        if (!out.isCancelled() && hear(handle, reply.status(), reply.body())) turn(handle, own, out);
                        else unreadable(handle, out);
                    };
                    net.execute(() -> {
                        Http.Reply reply = Http.send(request, own);
                        blood.execute(() -> answered.accept(reply));
                    });
                    // The next source goes on; a list that comes later is still kept for the next song.
                    if (Http.quick(request)) blood.schedule(() -> answered.accept(Http.OFFLINE), Http.QUICK, TimeUnit.MILLISECONDS);
                    return;
                } catch (JSONException e) {
                    // No valid turn.
                }
            }
        }
        unreadable(handle, out);
    }

    private static void unreadable(long handle, CompletableFuture<JSONObject> out) {
        if (handle != 0) close(handle);
        if (!out.isCancelled()) out.complete(new JSONObject(java.util.Map.of("trouble", "unreadable")));
    }
}
