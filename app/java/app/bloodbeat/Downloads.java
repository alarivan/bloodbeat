package app.bloodbeat;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.SystemClock;
import android.util.AtomicFile;

import androidx.annotation.OptIn;
import androidx.media3.common.C;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A permanent, private store. The control thread owns the index; only the transfer thread writes partial media. */
final class Downloads {
    private static final long RESERVE = 32L << 20;
    @SuppressLint("StaticFieldLeak") // The store holds only the application context.
    private static Downloads store;
    private final Context app;
    private final File dir;
    private final AtomicFile index;
    private final ConnectivityManager network;
    private final ExecutorService control = Executors.newSingleThreadExecutor();
    private final ExecutorService transfer = Executors.newSingleThreadExecutor();
    private final Map<String, Job> jobs = new LinkedHashMap<>();
    private volatile Map<String, File> copies = Map.of();
    private volatile boolean wifi = true;
    private DownloadService service;
    private int startId;
    private Work running;
    private long bytes, expected;
    private String error = "";
    private boolean unreadable;

    private static final class Job {
        final String key, name;
        final Map<String, JSONObject> songs = new LinkedHashMap<>();
        final Map<String, String> inline = new HashMap<>();
        final int missing;
        String fault, at;

        Job(JSONObject json, boolean fresh) throws JSONException {
            key = json.getString("key");
            name = json.getString("name");
            missing = json.optInt("missing");
            fault = fresh ? "" : json.optString("fault");
            at = fresh ? "" : json.optString("at");
            JSONArray all = json.getJSONArray("songs");
            for (int i = 0; i < all.length(); i++) {
                JSONObject song = all.getJSONObject(i);
                String id = song.getString("id");
                if (fresh) {
                    // Inline addresses are usable in this process only. Neither they nor artwork URLs go in the index.
                    if (!song.optString("url").isEmpty()) inline.put(id, song.getString("url"));
                    song.remove("url");
                    song.remove("cover");
                    JSONArray artists = song.optJSONArray("artists");
                    for (int j = 0; artists != null && j < artists.length(); j++) artists.getJSONObject(j).remove("cover");
                }
                songs.putIfAbsent(id, song);
            }
        }

        JSONObject json() throws JSONException {
            return new JSONObject().put("key", key).put("name", name).put("songs", new JSONArray(songs.values()))
                    .put("missing", missing).put("fault", fault).put("at", at);
        }
    }

    static synchronized Downloads of(Context context) {
        if (store == null) store = new Downloads(context.getApplicationContext());
        return store;
    }

    private Downloads(Context app) {
        this.app = app;
        dir = new File(app.getFilesDir(), "offline");
        index = new AtomicFile(new File(dir, "index.json"));
        network = app.getSystemService(ConnectivityManager.class);
        try {
            JSONObject data = new JSONObject(new String(index.readFully(), StandardCharsets.UTF_8));
            wifi = data.getBoolean("wifi");
            JSONArray all = data.getJSONArray("jobs");
            for (int i = 0; i < all.length(); i++) {
                Job job = new Job(all.getJSONObject(i), false);
                jobs.put(job.key, job);
            }
        } catch (FileNotFoundException e) {
            if (index.getBaseFile().exists()) lostIndex();
        } catch (JSONException | IOException e) {
            lostIndex();
        }
        reindex();
        if (!unreadable) {
            var kept = new java.util.HashSet<>(copies.values());
            File[] leftovers = dir.listFiles((d, name) -> name.endsWith(".audio") || name.endsWith(".part"));
            if (leftovers != null) for (File file : leftovers) if (!kept.contains(file)) file.delete();
        }
    }

    private void lostIndex() {
        jobs.clear();
        unreadable = true;
        error = "Could not read downloads. The files were left unchanged.";
    }

    static File copy(Context app, String id) { return of(app).copies.get(id); }

    private File file(String id) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(id.getBytes(StandardCharsets.UTF_8));
            char[] name = new char[64];
            String hex = "0123456789abcdef";
            for (int i = 0; i < hash.length; i++) {
                name[i * 2] = hex.charAt((hash[i] & 255) >>> 4);
                name[i * 2 + 1] = hex.charAt(hash[i] & 15);
            }
            return new File(dir, new String(name) + ".audio");
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    private void reindex() {
        Map<String, File> all = new HashMap<>();
        for (Job job : jobs.values()) for (String id : job.songs.keySet()) {
            if (all.containsKey(id)) continue;
            File file = file(id);
            if (file.length() > 0) all.put(id, file);
        }
        copies = all;
    }

    private boolean save() {
        if (unreadable) return false;
        try {
            JSONArray all = new JSONArray();
            for (Job job : jobs.values()) all.put(job.json());
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException();
            Kept.replace(index.getBaseFile(), Talks.bytes(new JSONObject().put("wifi", wifi).put("jobs", all)));
            error = "";
            return true;
        } catch (IOException | JSONException e) {
            error = "Could not save downloads. Check free space and try again.";
            return false;
        }
    }

    void shown() {
        control.execute(() -> {
            tell();
            if (next() != null && service == null) DownloadService.begin(app);
        });
    }

    void request(byte[] packet) {
        control.execute(() -> {
            try {
                JSONObject json = new JSONObject(new String(packet, StandardCharsets.UTF_8));
                String key = json.optString("key");
                Job job = jobs.get(key);
                switch (json.getString("op")) {
                    case "wifi" -> {
                        wifi = !wifi;
                        if (!save()) wifi = !wifi;
                    }
                    case "add" -> {
                        if (job != null) break;
                        jobs.put(key, new Job(json, true));
                        if (!save()) jobs.remove(key);
                    }
                    case "update" -> {
                        if (job == null) break;
                        Job updated = new Job(json, true);
                        if (job.name.equals(updated.name) && sameOrder(job, updated)) break;
                        for (var entry : job.inline.entrySet()) {
                            if (updated.songs.containsKey(entry.getKey())) updated.inline.putIfAbsent(entry.getKey(), entry.getValue());
                        }
                        if (pending(updated) && (job.at.isEmpty() || updated.songs.containsKey(job.at))) {
                            updated.fault = job.fault;
                            updated.at = job.at;
                        }
                        Map<String, File> before = copies;
                        jobs.put(key, updated);
                        if (save()) release(before); else jobs.put(key, job);
                    }
                    case "sources" -> pausePending();
                    case "retry", "cancel" -> {
                        if (job == null) break;
                        boolean cancel = json.getString("op").equals("cancel");
                        if (cancel && !pending(job)) break;
                        String fault = job.fault, at = job.at;
                        job.fault = cancel ? "cancelled" : "";
                        job.at = "";
                        if (!save()) { job.fault = fault; job.at = at; }
                    }
                    case "delete" -> {
                        if (job == null) break;
                        Map<String, File> before = copies;
                        jobs.remove(key);
                        if (!save()) { jobs.put(key, job); break; }
                        release(before);
                    }
                    default -> throw new JSONException("Unknown download command");
                }
            } catch (JSONException e) {
                error = "Could not read the download request.";
            }
            if (service == null && next() != null) DownloadService.begin(app);
            pump();
        });
    }

    private static boolean sameOrder(Job first, Job next) {
        if (first.songs.size() != next.songs.size()) return false;
        var other = next.songs.keySet().iterator();
        for (String id : first.songs.keySet()) if (!id.equals(other.next())) return false;
        return true;
    }

    private void release(Map<String, File> before) {
        reindex();
        for (var entry : before.entrySet()) {
            File file = entry.getValue();
            if (!copies.containsKey(entry.getKey()) && !file.delete() && file.exists()) {
                error = "Could not free all the download space. Restart Bloodbeat to try again.";
            }
        }
    }

    void attach(DownloadService owner, int id) {
        control.execute(() -> { service = owner; startId = id; pump(); });
    }

    void detach(DownloadService owner, boolean timeout) {
        control.execute(() -> {
            if (service != owner) return;
            service = null;
            if (running != null) running.cancel();
            if (timeout) pausePending();
            tell();
        });
    }

    void networkChanged() { control.execute(this::pump); }

    void couldNotStart() {
        control.execute(() -> { pausePending(); tell(); });
    }

    private void pausePending() {
        boolean changed = false;
        for (Job job : jobs.values()) if (pending(job)) {
            job.fault = "paused";
            changed = true;
        }
        if (changed) save();
    }

    private String waiting() {
        Network active = network.getActiveNetwork();
        NetworkCapabilities cap = active == null ? null : network.getNetworkCapabilities(active);
        if (cap == null) return "offline";
        return wifi && !cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "wifi" : "";
    }

    private String unfinished(Job job) {
        for (String id : job.songs.keySet()) if (!copies.containsKey(id)) return id;
        return "";
    }

    private boolean pending(Job job) { return job.fault.isEmpty() && job.missing == 0 && !unfinished(job).isEmpty(); }

    private Job next() {
        for (Job job : jobs.values()) if (pending(job)) return job;
        return null;
    }

    private void pump() {
        String wait = waiting();
        if (running != null && (service == null || !wait.isEmpty() || jobs.get(running.job.key) != running.job || !running.job.fault.isEmpty())) {
            running.cancel();
        }
        Job job = next();
        if (service != null && running == null) {
            if (job == null) {
                service.idle(startId);
                service = null;
            } else if (wait.isEmpty()) {
                bytes = expected = 0;
                running = new Work(job, unfinished(job));
                transfer.execute(running);
            }
        }
        tell();
    }

    private void tell() {
        try {
            String wait = waiting();
            JSONArray all = new JSONArray();
            for (Job job : jobs.values()) {
                int done = 0;
                long size = 0;
                for (String id : job.songs.keySet()) {
                    File file = copies.get(id);
                    if (file != null) { done++; size += file.length(); }
                }
                boolean active = running != null && running.job == job && !running.cancelled;
                String state = job.missing == 0 && done == job.songs.size() ? done == 0 ? "empty" : "done"
                        : !job.fault.isEmpty() ? job.fault : job.missing != 0 ? "missing"
                        : !wait.isEmpty() ? wait : active ? "running" : "queued";
                all.put(new JSONObject().put("key", job.key).put("name", job.name).put("songs", new JSONArray(job.songs.values()))
                        .put("total", job.songs.size() + job.missing).put("state", state).put("done", done).put("size", size)
                        .put("at", active ? running.id : job.at));
            }
            Phone.tell(Phone.DOWNLOADS, Talks.bytes(new JSONObject().put("jobs", all).put("wifi", wifi)
                    .put("copies", new JSONArray(copies.keySet())).put("error", error)));
            progress();
            if (service != null) service.progress(running != null && !running.cancelled ? running.job.name : "", wait);
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
    }

    private void progress() {
        try {
            Phone.tell(Phone.DOWNLOAD_PROGRESS, Talks.bytes(new JSONObject()
                    .put("key", running != null && !running.cancelled ? running.job.key : "")
                    .put("bytes", bytes).put("expected", expected)));
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
    }

    private void finished(Work work, File part, String fault) {
        if (!work.cancelled && jobs.get(work.job.key) == work.job) {
            if (fault.isEmpty()) {
                try {
                    Files.move(part.toPath(), file(work.id).toPath(), StandardCopyOption.ATOMIC_MOVE);
                    reindex();
                } catch (IOException e) {
                    fault = hasSpace(0) ? "failed" : "space";
                }
            }
            if (!fault.isEmpty() && waiting().isEmpty()) {
                work.job.fault = fault;
                work.job.at = work.id;
                save();
            }
        }
        part.delete();
        running = null;
        pump();
    }

    @SuppressLint("UsableSpace") // Do not evict Android's caches to make room; keep an explicit free-space reserve.
    private boolean hasSpace(long more) { return dir.getUsableSpace() - RESERVE >= more; }

    private final class Work implements Runnable {
        final Job job;
        final String id;
        volatile boolean cancelled;
        private Thread thread;

        Work(Job job, String id) { this.job = job; this.id = id; }

        synchronized void cancel() {
            cancelled = true;
            if (thread != null) thread.interrupt();
        }

        private void allowed() throws InterruptedIOException {
            if (cancelled || !waiting().isEmpty()) throw new InterruptedIOException();
        }

        @Override public void run() {
            synchronized (this) { thread = Thread.currentThread(); }
            File part = new File(file(id).getPath() + ".part");
            String fault;
            try {
                allowed();
                fault = fetch(part);
            } catch (IOException | JSONException e) {
                fault = hasSpace(0) ? "failed" : "space";
            } finally {
                synchronized (this) { thread = null; }
                Thread.interrupted();
            }
            String result = fault;
            control.execute(() -> finished(this, part, result));
        }

        @OptIn(markerClass = UnstableApi.class)
        private String fetch(File part) throws IOException, JSONException {
            if (!hasSpace(0)) return "space";
            JSONObject song = new JSONObject(job.songs.get(id).toString());
            String inline = job.inline.get(id);
            if (inline != null) song.put("url", inline);
            byte[] tracks = new JSONArray().put(song).toString().getBytes(StandardCharsets.UTF_8);
            String[] lines = Talks.renewedInterruptibly(Kept.now(app), tracks);
            if (lines.length != 1 || !lines[0].startsWith("{")) return "missing";
            allowed();
            DataSource source = Sound.forDownload(app, Order.read(lines[0]), this::allowed);
            if (source == null) return "missing";
            try {
                long length = source.open(new DataSpec(Uri.EMPTY));
                if (length != C.LENGTH_UNSET && !hasSpace(length)) return "space";
                byte[] buffer = new byte[64 << 10];
                long done = 0, checked = 0, said = 0;
                try (FileOutputStream out = new FileOutputStream(part)) {
                    for (;;) {
                        allowed();
                        int n = source.read(buffer, 0, buffer.length);
                        if (n < 0) break;
                        if (done >= checked) {
                            if (!hasSpace(n)) return "space";
                            checked = done + (1 << 20);
                        }
                        out.write(buffer, 0, n);
                        done += n;
                        long now = SystemClock.elapsedRealtime();
                        if (now - said >= 300) {
                            said = now;
                            long count = done;
                            control.execute(() -> {
                                if (running != this || cancelled) return;
                                bytes = count;
                                expected = Math.max(length, 0);
                                progress();
                            });
                        }
                    }
                    if (done == 0 || length != C.LENGTH_UNSET && done != length) return "failed";
                    out.getFD().sync();
                }
                return audio(part) ? "" : "failed";
            } finally {
                source.close();
            }
        }
    }

    private static boolean audio(File part) {
        MediaExtractor extractor = new MediaExtractor();
        try {
            extractor.setDataSource(part.getPath());
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                String mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) return true;
            }
            return false;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        } finally {
            extractor.release();
        }
    }
}
