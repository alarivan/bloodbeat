package app.bloodbeat;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.util.AtomicFile;

import org.bloodlang.ui.BloodView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.SSLException;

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
    private final Map<Long, Removal> removals = new HashMap<>();
    private Map<String, File> copies = Map.of();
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
        long removed;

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

    private record Removal(List<Job> jobs, Map<String, File> files, BloodView screen) {}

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

    static ParcelFileDescriptor openCopy(Context app, String id) throws FileNotFoundException {
        Downloads store = of(app);
        synchronized (store) {
            File file = store.copies.get(id);
            return file == null ? null : ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        }
    }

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

    private synchronized void reindex() {
        Map<String, File> all = new HashMap<>();
        for (Job job : jobs.values()) if (job.removed == 0) for (String id : job.songs.keySet()) {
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
            for (Job job : jobs.values()) if (job.removed == 0) all.put(job.json());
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

    void screenGone(BloodView screen) {
        control.execute(() -> {
            String before = error;
            for (long ticket : List.copyOf(removals.keySet())) {
                if (removals.get(ticket).screen == screen) commit(ticket);
            }
            if (!before.equals(error)) tell();
        });
    }

    void request(byte[] packet, BloodView screen) {
        control.execute(() -> {
            long removal = 0;
            String commandError = "";
            try {
                JSONObject json = new JSONObject(new String(packet, StandardCharsets.UTF_8));
                String key = json.optString("key");
                Job job = active(key);
                switch (json.getString("op")) {
                    case "wifi" -> {
                        wifi = !wifi;
                        if (!save()) wifi = !wifi;
                    }
                    case "add" -> {
                        if (job != null) break;
                        Job fresh = new Job(json, true);
                        Job held = jobs.put(key, fresh);
                        if (!save()) {
                            if (held != null) jobs.put(key, held); else jobs.remove(key);
                            break;
                        }
                        reindex();
                        if (held != null) replaceHeld(held);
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
                    case "sources" -> {
                        pausePending("paused");
                        for (Removal held : removals.values()) for (Job removed : held.jobs) {
                            if (!removed.fault.isEmpty() || removed.missing != 0) continue;
                            for (String id : removed.songs.keySet()) {
                                if (held.files.containsKey(id) || copies.containsKey(id)) continue;
                                removed.fault = "paused";
                                break;
                            }
                        }
                    }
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
                    case "remove" -> {
                        removal = json.getLong("ticket");
                        commandError = remove(removal, json.getJSONArray("keys"), screen);
                    }
                    case "restore" -> commandError = restore(json.getLong("ticket"));
                    case "commit" -> {
                        String before = error;
                        commit(json.getLong("ticket"));
                        if (!before.equals(error)) tell();
                        return;
                    }
                    default -> throw new JSONException("Unknown download command");
                }
            } catch (JSONException e) {
                commandError = "Could not read the download request.";
            }
            if (service == null && next() != null) DownloadService.begin(app);
            pump(removal, commandError);
        });
    }

    private Job active(String key) {
        Job job = jobs.get(key);
        return job == null || job.removed != 0 ? null : job;
    }

    private String remove(long ticket, JSONArray keys, BloodView screen) throws JSONException {
        List<Job> taken = new ArrayList<>(keys.length());
        for (int i = 0; i < keys.length(); i++) {
            Job job = active(keys.getString(i));
            if (job == null) return "Could not remove downloads. The selection changed.";
            taken.add(job);
        }
        for (Job job : taken) job.removed = ticket;
        // Only active jobs go in the index. A restart never restores a removed job.
        if (!save()) {
            for (Job job : taken) job.removed = 0;
            return "";
        }
        Map<String, File> files = new HashMap<>();
        for (Job job : taken) for (String id : job.songs.keySet()) {
            File file = copies.get(id);
            if (file != null) files.put(id, file);
        }
        removals.put(ticket, new Removal(taken, files, screen));
        reindex();
        if (!Phone.shows(screen)) commit(ticket);
        return "";
    }

    private String restore(long ticket) {
        Removal removal = removals.get(ticket);
        if (removal == null) return "Could not restore the download. Its Undo has expired.";
        for (Job job : removal.jobs) job.removed = 0;
        if (!save()) {
            for (Job job : removal.jobs) job.removed = ticket;
            return "Could not restore the download. Check free space.";
        }
        removals.remove(ticket);
        reindex();
        return "";
    }

    private void replaceHeld(Job replaced) {
        Removal removal = removals.get(replaced.removed);
        removal.jobs.remove(replaced);
        if (removal.jobs.isEmpty()) {
            commit(replaced.removed);
            return;
        }
        files: for (String id : replaced.songs.keySet()) {
            File file = removal.files.get(id);
            if (file == null) continue;
            for (Job job : removal.jobs) if (job.songs.containsKey(id)) continue files;
            removal.files.remove(id);
            free(id, file);
        }
    }

    private void commit(long ticket) {
        Removal removal = removals.remove(ticket);
        if (removal == null) return;
        for (Job job : removal.jobs) jobs.remove(job.key, job);
        for (var file : removal.files.entrySet()) free(file.getKey(), file.getValue());
    }

    private static boolean sameOrder(Job first, Job next) {
        if (first.songs.size() != next.songs.size()) return false;
        var other = next.songs.keySet().iterator();
        for (String id : first.songs.keySet()) if (!id.equals(other.next())) return false;
        return true;
    }

    private void release(Map<String, File> before) {
        reindex();
        for (var entry : before.entrySet()) free(entry.getKey(), entry.getValue());
    }

    private synchronized void free(String id, File file) {
        if (copies.containsKey(id)) return;
        for (Removal removal : removals.values()) if (removal.files.containsKey(id)) return;
        if (!file.delete() && file.exists()) error = "Could not free all the download space. Restart Bloodbeat to try again.";
    }

    void attach(DownloadService owner, int id) {
        control.execute(() -> { service = owner; startId = id; pump(); });
    }

    void detach(DownloadService owner, boolean timeout) {
        control.execute(() -> {
            if (service != owner) return;
            service = null;
            if (running != null) running.cancel();
            if (timeout) pausePending("service_limit");
            tell();
        });
    }

    void networkChanged() { control.execute(this::pump); }

    void couldNotStart() {
        control.execute(() -> { pausePending("service_start"); tell(); });
    }

    private void pausePending(String fault) {
        boolean changed = false;
        for (Job job : jobs.values()) if (job.removed == 0 && pending(job)) {
            job.fault = fault;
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
        for (Job job : jobs.values()) if (job.removed == 0 && pending(job)) return job;
        return null;
    }

    private void pump() { pump(0, ""); }

    private void pump(long removal, String commandError) {
        String wait = waiting();
        if (running != null && (service == null || !wait.isEmpty() || active(running.job.key) != running.job || !running.job.fault.isEmpty())) {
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
        tell(removal, commandError);
    }

    private void tell() { tell(0, ""); }

    private void tell(long removal, String commandError) {
        try {
            String wait = waiting();
            JSONArray all = new JSONArray();
            for (Job job : jobs.values()) {
                if (job.removed != 0) continue;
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
                    .put("copies", new JSONArray(copies.keySet())).put("error", commandError.isEmpty() ? error : commandError)
                    .put("removal", removal)));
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
        if (!work.cancelled && active(work.job.key) == work.job) {
            if (fault.isEmpty()) {
                try {
                    Files.move(part.toPath(), file(work.id).toPath(), StandardCopyOption.ATOMIC_MOVE);
                    reindex();
                } catch (IOException e) {
                    fault = hasSpace(0) ? "storage" : "space";
                }
            }
            if (!fault.isEmpty() && waiting().isEmpty()) {
                work.job.fault = fault;
                work.job.at = work.id;
                save();
                if (service != null) service.outcome(work.job.name, fault);
            } else if (fault.isEmpty() && unfinished(work.job).isEmpty() && service != null) {
                service.outcome(work.job.name, "");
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
            } catch (DownloadBody.Fault e) {
                fault = e.code;
            } catch (SocketTimeoutException e) {
                fault = "timeout";
            } catch (Http.Refused e) {
                fault = "blocked";
            } catch (Http.Redirects e) {
                fault = "redirect";
            } catch (UnknownHostException e) {
                fault = "dns";
            } catch (SSLException e) {
                fault = "tls";
            } catch (IOException e) {
                fault = "network";
            } catch (JSONException | RuntimeException e) {
                fault = "internal";
            } finally {
                synchronized (this) { thread = null; }
                Thread.interrupted();
            }
            String result = fault;
            control.execute(() -> finished(this, part, result));
        }

        private String fetch(File part) throws IOException, JSONException {
            if (!hasSpace(0)) return "space";
            JSONObject song = new JSONObject(job.songs.get(id).toString());
            String inline = job.inline.get(id);
            if (inline != null) song.put("url", inline);
            byte[] tracks = new JSONArray().put(song).toString().getBytes(StandardCharsets.UTF_8);
            String[] lines = Talks.renewedInterruptibly(Kept.now(app), tracks);
            if (lines.length != 1 || !lines[0].startsWith("{")) return "internal";
            Order order = Order.read(lines[0]);
            allowed();
            Order.Stream stream = Sound.forDownload(order);
            if (stream == null) return "missing";
            try {
                return saveAudio(part, stream);
            } catch (DownloadBody.Fault e) {
                if (!e.expired()) throw e;
                allowed();
                if (stream.source().equals("torbox")) Http.forget();
                // Ask only the same source; a renewed URL need not represent the same bytes.
                Order.Stream renewed = Sound.forDownload(new Order(order.song(), new JSONArray().put(stream.question()), order.by()));
                if (renewed == null) throw e;
                control.execute(() -> {
                    if (running != this || cancelled) return;
                    bytes = expected = 0;
                    progress();
                });
                return saveAudio(part, renewed);
            }
        }

        private String saveAudio(File part, Order.Stream stream) throws IOException {
            URL url = Http.address(stream.url());
            if (DownloadBody.manifest(stream.mime(), url.getPath())) return "manifest";
            byte[] empty = new byte[0];
            try (DownloadBody source = new DownloadBody(headers -> {
                allowed();
                return Http.follow(url, "GET", headers, empty, Http.CONNECT, Http.READ, stream.own());
            }, stream.headers(), stream.source().equals("youtube"))) {
                long length = source.start();
                if (length >= 0 && !hasSpace(length)) return "space";
                byte[] buffer = new byte[64 << 10];
                long done = 0, checked = 0, said = 0;
                try (FileOutputStream out = new FileOutputStream(part)) {
                    for (;;) {
                        allowed();
                        int n = source.read(buffer);
                        if (n < 0) break;
                        if (done >= checked) {
                            if (!hasSpace(n)) return "space";
                            checked = done + (1 << 20);
                        }
                        try {
                            out.write(buffer, 0, n);
                        } catch (IOException e) {
                            return hasSpace(0) ? "storage" : "space";
                        }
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
                    try {
                        out.getFD().sync();
                    } catch (IOException e) {
                        return hasSpace(0) ? "storage" : "space";
                    }
                } catch (FileNotFoundException e) {
                    return hasSpace(0) ? "storage" : "space";
                }
                return audio(part);
            }
        }
    }

    private static String audio(File part) {
        MediaExtractor extractor = new MediaExtractor();
        try {
            extractor.setDataSource(part.getPath());
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                String mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) return "";
            }
        } catch (IOException | IllegalArgumentException e) {
            // A mislabeled playlist or unusable media response is not a finished download.
        } finally {
            extractor.release();
        }
        try (FileInputStream in = new FileInputStream(part)) {
            byte[] prefix = new byte[4096];
            int count = in.read(prefix);
            if (count > 0) {
                String text = new String(prefix, 0, count, StandardCharsets.UTF_8).replace("\uFEFF", "").trim();
                if (text.startsWith("#EXTM3U") || text.startsWith("<MPD") || text.startsWith("<?xml") && text.contains("<MPD")) return "manifest";
            }
        } catch (IOException e) {
            return "storage";
        }
        return "invalid_audio";
    }
}
