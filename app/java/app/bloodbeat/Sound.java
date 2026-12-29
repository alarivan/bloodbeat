package app.bloodbeat;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import androidx.annotation.OptIn;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.common.util.Util;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.database.StandaloneDatabaseProvider;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSourceException;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.FileDescriptorDataSource;
import androidx.media3.datasource.HttpDataSource;
import androidx.media3.datasource.HttpUtil;
import androidx.media3.datasource.ResolvingDataSource;
import androidx.media3.datasource.TransferListener;
import androidx.media3.datasource.cache.Cache;
import androidx.media3.datasource.cache.CacheDataSource;
import androidx.media3.datasource.cache.ContentMetadata;
import androidx.media3.datasource.cache.ContentMetadataMutations;
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor;
import androidx.media3.datasource.cache.SimpleCache;
import androidx.media3.exoplayer.source.MediaPeriod;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.exoplayer.source.WrappingMediaSource;
import androidx.media3.exoplayer.upstream.Allocator;
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy;

import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Opens online songs by asking for the address they have now, not the one they had when queued. No error from here
 * carries an address or a header: the player logs what it is thrown, and some addresses hold a key.
 */
@OptIn(markerClass = UnstableApi.class)
final class Sound {
    private static final long CACHE_BYTES = 512L * 1024 * 1024;
    private static final String SOURCE = "source";
    private static volatile SimpleCache cache;
    /** By the key the sound is kept under: the source whose address was last given, and those past TorBox. */
    private static final Map<String, String> tried = new ConcurrentHashMap<>();
    private static final Set<String> passed = ConcurrentHashMap.newKeySet();
    /** Which source each song's sound came from, by that key. */
    private static final Map<String, String> sources = new ConcurrentHashMap<>();

    private record Lease(Order.Stream stream, long until) {}
    private static final Map<String, Lease> addresses = new LinkedHashMap<>(16, 0.75f, true);
    private static final DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(Http.CONNECT).setReadTimeoutMs(Http.READ);
    private static final DefaultLoadErrorHandlingPolicy policy = new DefaultLoadErrorHandlingPolicy() {
        @Override public long getRetryDelayMsFor(LoadErrorInfo e) {
            boolean useless = e.exception instanceof Changed || e.exception instanceof Failure f && f.noStream;
            return useless ? C.TIME_UNSET : super.getRetryDelayMsFor(e);
        }
    };

    private Sound() {}

    static final class Failure extends DataSourceException {
        final boolean noStream;

        Failure(boolean offline, boolean noStream) {
            super(offline ? "No network for audio" : noStream ? "No stream for song" : "Audio could not be opened",
                    offline ? PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED : PlaybackException.ERROR_CODE_IO_UNSPECIFIED);
            this.noStream = noStream;
        }

        Failure(IOException error) {
            // Keep the reason, not the URL, headers or raw exception that the player would log.
            super("Audio I/O failed", error instanceof DataSourceException data ? data.reason : PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED);
            noStream = false;
        }
    }

    /** The address now gives another file than the one kept in part: it is to be fetched from the start. */
    static final class Changed extends IOException {
        Changed() {
            super("Audio changed");
        }
    }

    static boolean online(MediaItem item) {
        return item != null && item.localConfiguration != null && "bloodbeat".equals(item.localConfiguration.uri.getScheme());
    }

    private static final class Playing {
        final JSONObject song;
        volatile boolean local;

        Playing(JSONObject song) { this.song = song; }
    }

    static JSONObject song(MediaItem item) { return ((Playing) item.localConfiguration.tag).song; }

    /** The source that gave the song's sound; it is kept with the sound, as a song may play without asking again. */
    static String from(MediaItem item) {
        if (item.mediaId.startsWith("cast:")) return Podcasts.folder();
        if (downloaded(item)) return "Downloaded";
        SimpleCache kept = cache;
        if (!online(item) || kept == null) return "";
        String key = item.localConfiguration.customCacheKey;
        String name = sources.get(key);
        if (name == null) {
            name = kept.getContentMetadata(key).get(SOURCE, "");
            if (!name.isEmpty()) sources.put(key, name);
        }
        return name;
    }

    /**
     * Whether this song, whose TorBox file would not play, is to be opened again without TorBox: once for each queue,
     * with what was kept of that file dropped.
     */
    static boolean passTorbox(Context app, MediaItem item) {
        if (!online(item) || downloaded(item)) return false;
        String key = item.localConfiguration.customCacheKey;
        if (!"torbox".equals(tried.get(key)) && !"TorBox".equals(from(item)) || !passed.add(key)) return false;
        synchronized (addresses) {
            addresses.remove(key);
        }
        sources.remove(key);
        cache(app).removeResource(key);
        return true;
    }

    /** A queue begun anew tries TorBox first again. */
    static void forgetPassed() {
        passed.clear();
    }

    /** NOW is told again when the source is first known, or another. */
    private static void known(String id, String name) {
        if (!name.equals(sources.put(id, name))) Playback.tellSoon();
    }

    private static void came(Context app, String id, String name) {
        known(id, name);
        try {
            // The cache forgets it with the sound it drops.
            if (name.equals(cache(app).getContentMetadata(id).get(SOURCE, ""))) return;
            cache(app).applyContentMetadataMutations(id, new ContentMetadataMutations().set(SOURCE, name));
        } catch (Cache.CacheException e) {
            // It is known until the app ends.
        }
    }

    static boolean disconnected(Context app) {
        return app.getSystemService(ConnectivityManager.class).getActiveNetwork() == null;
    }

    private static boolean downloaded(MediaItem item) {
        return online(item) && ((Playing) item.localConfiguration.tag).local;
    }

    static Order.Stream forDownload(Order order) throws IOException {
        try {
            return order.resolveDownload(Sound::ask).stream();
        } catch (Failure e) {
            throw new DownloadBody.Fault("source_unreadable");
        }
    }

    static MediaSource source(Context app, Order order) {
        JSONObject song = order.song();
        String id = song.optString("id");
        Uri uri = new Uri.Builder().scheme("bloodbeat").opaquePart(id).build();
        MediaMetadata.Builder metadata = new MediaMetadata.Builder().setTitle(song.optString("title")).setArtist(song.optString("artist"));
        String cover = song.optString("cover");
        if (!cover.isEmpty()) metadata.setArtworkUri(Uri.parse(cover));
        // A sound from the net may carry no tags: a car has the album's name only from here.
        String record = song.optString("record");
        if (!record.isEmpty()) metadata.setAlbumTitle(record);
        // What is kept of one source's sound is never played as another's.
        String key = order.by().isEmpty() ? id : id + "\n" + order.by();
        Playing playing = new Playing(song);
        MediaItem item = new MediaItem.Builder().setUri(uri).setMediaId(id).setCustomCacheKey(key).setTag(playing)
                .setMediaMetadata(metadata.build()).build();
        DataSource.Factory cached = () -> new CacheDataSource.Factory().setCache(cache(app))
                .setUpstreamDataSourceFactory(() -> new Opening(app, order, key, uri))
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR).createDataSource();
        DataSource.Factory remote = () -> new ResolvingDataSource(new DefaultDataSource.Factory(app, cached).createDataSource(), spec -> {
            label(app, order, key);
            return spec;
        });
        if (!order.by().isEmpty()) return new ProgressiveMediaSource.Factory(remote).setLoadErrorHandlingPolicy(policy).createMediaSource(item);

        class LocalFirst implements DataSource.Factory {
            DownloadedCopy opened;

            @Override public DataSource createDataSource() {
                ParcelFileDescriptor descriptor;
                try {
                    descriptor = Downloads.openCopy(app, id);
                } catch (FileNotFoundException e) {
                    descriptor = null;
                }
                opened = descriptor == null ? null : new DownloadedCopy(descriptor);
                playing.local = opened != null;
                if (opened == null) return remote.createDataSource();
                Playback.tellSoon();
                return opened;
            }
        }
        LocalFirst localFirst = new LocalFirst();
        var source = new ProgressiveMediaSource.Factory(localFirst).setLoadErrorHandlingPolicy(policy).createMediaSource(item);
        return new WrappingMediaSource(source) {
            private final Map<MediaPeriod, DownloadedCopy> local = new IdentityHashMap<>();

            @Override public MediaPeriod createPeriod(MediaPeriodId id, Allocator allocator, long startPositionUs) {
                MediaPeriod period = super.createPeriod(id, allocator, startPositionUs);
                if (localFirst.opened != null) local.put(period, localFirst.opened);
                localFirst.opened = null;
                return period;
            }

            @Override public void releasePeriod(MediaPeriod period) {
                super.releasePeriod(period);
                DownloadedCopy copy = local.remove(period);
                if (copy != null) copy.release();
            }
        };
    }

    /** Keeps the same file through seeks and unlinks; period release only cancels the loader asynchronously. */
    private static final class DownloadedCopy extends FileDescriptorDataSource {
        private final ParcelFileDescriptor descriptor;
        // Only the loader changes inUse; the playback thread reads it under the lock.
        private boolean inUse, released;

        DownloadedCopy(ParcelFileDescriptor descriptor) {
            super(descriptor.getFileDescriptor(), 0, descriptor.getStatSize());
            this.descriptor = descriptor;
        }

        @Override public long open(DataSpec spec) throws DataSourceException {
            synchronized (this) {
                if (released) throw new DataSourceException(PlaybackException.ERROR_CODE_INVALID_STATE);
                assert !inUse;
                inUse = true;
            }
            return super.open(spec);
        }

        @Override public void close() throws DataSourceException {
            if (!inUse) return;
            try {
                super.close();
            } finally {
                synchronized (this) {
                    inUse = false;
                    if (released) Util.closeQuietly(descriptor);
                }
            }
        }

        synchronized void release() {
            released = true;
            if (!inUse) Util.closeQuietly(descriptor);
        }
    }

    /** Before the kept sound is read, on the loader's thread: its source is told, and one kept without is fetched anew. */
    private static void label(Context app, Order order, String id) throws IOException {
        SimpleCache kept = cache(app);
        String name = kept.getContentMetadata(id).get(SOURCE, "");
        if (!name.isEmpty()) {
            known(id, name);
            return;
        }
        // Kept by a version that did not say where from. It goes only once an address for another is there.
        if (sources.containsKey(id) || kept.getCachedSpans(id).isEmpty() || disconnected(app)) return;
        try {
            address(order, id);
        } catch (InterruptedIOException e) {
            throw e;
        } catch (IOException e) {
            return;
        }
        kept.removeResource(id);
    }

    private static synchronized SimpleCache cache(Context app) {
        if (cache == null) cache = new SimpleCache(new File(app.getCacheDir(), "sound"), new LeastRecentlyUsedCacheEvictor(CACHE_BYTES),
                new StandaloneDatabaseProvider(app));
        return cache;
    }

    private static JSONObject ask(JSONObject question) throws IOException {
        var answer = Talks.ask(Talks.bytes(question));
        try {
            return answer.get();
        } catch (InterruptedException e) {
            answer.cancel(false);
            Thread.currentThread().interrupt();
            throw new InterruptedIOException();
        } catch (ExecutionException e) {
            throw new Failure(false, true);
        }
    }

    private static Order.Stream address(Order order, String id) throws IOException {
        synchronized (addresses) {
            Lease old = addresses.get(id);
            if (old != null && old.until - System.nanoTime() > 0) return old.stream;
            addresses.remove(id);
        }
        Order.Result result = order.resolve(Sound::ask, passed.contains(id));
        Order.Stream stream = result.stream();
        if (stream == null) throw new Failure(result.offline(), true);
        tried.put(id, stream.source());
        long holds = stream.holds();
        // An addon that says nothing may give an address good only once; others are trusted for a few minutes.
        if (holds == 0 && !stream.source().equals("eclipse")) holds = 300;
        if (holds > 1) {
            long use = Math.min(holds - Math.min(30, Math.max(1, holds / 10)), 86400L);
            synchronized (addresses) {
                addresses.put(id, new Lease(stream, System.nanoTime() + TimeUnit.SECONDS.toNanos(use)));
                if (addresses.size() > 128) addresses.remove(addresses.keySet().iterator().next());
            }
        }
        return stream;
    }

    /** One opening of a song's sound, at the address it has now. */
    private static final class Opening implements DataSource {
        /** YouTube sends a range over 8 MB at a trickle. */
        private static final long PIECE = 8 << 20;
        private final Context app;
        private final Order order;
        private final String id;
        private final Uri uri;
        /** Made for each request: an addon's sound is fetched by {@link Watched}. */
        private DataSource from = http.createDataSource();
        private final List<TransferListener> listeners = new ArrayList<>();
        private DataSpec wanted;
        private Order.Stream using;
        private boolean pieces;
        /** In pieces only: how much came, and how much is left of this request and of all that was asked. */
        private long done, piece, left;

        Opening(Context app, Order order, String id, Uri uri) {
            this.app = app;
            this.order = order;
            this.id = id;
            this.uri = uri;
        }

        @Override public long open(DataSpec spec) throws IOException {
            wanted = spec;
            done = 0;
            long length = connect();
            if (!pieces) return length;
            long total = total();
            if (total == C.LENGTH_UNSET) throw new Failure(false, false);
            left = total - spec.position;
            if (spec.length != C.LENGTH_UNSET) left = Math.min(left, spec.length);
            piece = Math.min(PIECE, left);
            return left;
        }

        /** A 403 can mean an old address: the same bytes are asked for once more, at a fresh one. */
        private long connect() throws IOException {
            try {
                return request();
            } catch (HttpDataSource.InvalidResponseCodeException e) {
                // TorBox's address came from a list that may be out of date; the next source may have the song.
                boolean torbox = using.source().equals("torbox");
                if (torbox) Http.forget();
                if (e.responseCode != 403 && !torbox) throw new Failure(false, false);
                synchronized (addresses) {
                    Lease old = addresses.get(id);
                    if (old != null && old.stream == using) addresses.remove(id);
                }
                from.close();
                try {
                    return request();
                } catch (HttpDataSource.InvalidResponseCodeException again) {
                    if (using.source().equals("torbox")) Http.forget();
                    throw new Failure(false, false);
                }
            }
        }

        private long request() throws IOException {
            using = address(order, id);
            pieces = using.source().equals("youtube");
            from = using.source().equals("eclipse") ? new Watched(using.own()) : http.createDataSource();
            listeners.forEach(from::addTransferListener);
            long length = wanted.length == C.LENGTH_UNSET ? C.LENGTH_UNSET : wanted.length - done;
            if (pieces) length = length == C.LENGTH_UNSET ? PIECE : Math.min(length, PIECE);
            long got;
            try {
                DataSpec spec = wanted.buildUpon().setUri(Uri.parse(using.url())).setPosition(wanted.position + done)
                        .setLength(length).build().withAdditionalHeaders(using.headers());
                got = from.open(spec);
            } catch (HttpDataSource.InvalidResponseCodeException e) {
                throw e;
            } catch (Http.Refused e) {
                // The addon sent the phone where it may not go: that is no sound, and asking again changes nothing.
                throw new Failure(false, true);
            } catch (IOException e) {
                throw new Failure(e);
            } catch (IllegalArgumentException e) {
                throw new Failure(false, false);
            }
            long total = total();
            long had = ContentMetadata.getContentLength(cache(app).getContentMetadata(id));
            if (had != C.LENGTH_UNSET && total != C.LENGTH_UNSET && had != total) {
                cache(app).removeResource(id);
                // Forget the discarded file without naming the replacement before it plays.
                sources.remove(id);
                throw new Changed();
            }
            came(app, id, using.name());
            return got;
        }

        /** The whole file's size, as a ranged answer says it. */
        private long total() {
            List<String> range = from.getResponseHeaders().get("Content-Range");
            return range == null ? C.LENGTH_UNSET : HttpUtil.getDocumentSize(range.get(0));
        }

        @Override public int read(byte[] bytes, int at, int length) throws IOException {
            if (pieces) {
                if (left == 0) return C.RESULT_END_OF_INPUT;
                if (piece == 0) {
                    close();
                    connect();
                    piece = Math.min(PIECE, left);
                }
                length = (int) Math.min(length, piece);
            }
            int got;
            try {
                got = from.read(bytes, at, length);
            } catch (IOException e) {
                throw new Failure(e);
            }
            if (pieces && got != C.RESULT_END_OF_INPUT) {
                done += got;
                piece -= got;
                left -= got;
            }
            return got;
        }

        @Override public void close() throws IOException {
            try {
                from.close();
            } catch (IOException e) {
                throw new Failure(e);
            }
        }

        @Override public Uri getUri() { return uri; }
        @Override public Map<String, List<String>> getResponseHeaders() { return from.getResponseHeaders(); }
        @Override public void addTransferListener(TransferListener listener) {
            listeners.add(listener);
            from.addTransferListener(listener);
        }
    }
}
