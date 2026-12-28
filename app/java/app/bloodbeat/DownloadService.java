package app.bloodbeat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** A transfer requested in the app continues outside the screen, including when the app is in Recents. */
public final class DownloadService extends Service {
    private static final String CHANNEL = "downloads";
    private static final int FOREGROUND_ID = 14, OUTCOME_ID = 15;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private Downloads downloads;
    private PendingIntent openDownloads;
    private String said = "Preparing downloads";
    private String named = "";
    private String outcomeName = "";
    private String outcomeFault = "";
    private boolean destroyed;
    private final ConnectivityManager.NetworkCallback connection = new ConnectivityManager.NetworkCallback() {
        @Override public void onCapabilitiesChanged(Network net, NetworkCapabilities capabilities) { downloads.networkChanged(); }
        @Override public void onLost(Network net) { downloads.networkChanged(); }
    };

    static void begin(Context app) {
        main.post(() -> {
            try {
                app.startForegroundService(new Intent(app, DownloadService.class));
            } catch (IllegalStateException | SecurityException e) {
                Downloads.of(app).couldNotStart();
            }
        });
    }

    @Override public void onCreate() {
        super.onCreate();
        var notices = getSystemService(NotificationManager.class);
        notices.createNotificationChannel(new NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_LOW));
        // Two silent cards can be auto-grouped by Android under a summary that launches Home.
        notices.cancel(OUTCOME_ID);
        openDownloads = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class)
                .setAction(MainActivity.OPEN_DOWNLOADS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE);
        startForeground(FOREGROUND_ID, progressNotice(said, named));
        downloads = Downloads.of(this);
        getSystemService(ConnectivityManager.class).registerDefaultNetworkCallback(connection);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        downloads.attach(this, startId);
        return START_STICKY;
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public void onTimeout(int startId, int fgsType) {
        downloads.detach(this, true);
        stopSelf();
    }

    @Override public void onDestroy() {
        destroyed = true;
        getSystemService(ConnectivityManager.class).unregisterNetworkCallback(connection);
        downloads.detach(this, false);
        super.onDestroy();
    }

    void idle(int startId) {
        main.post(() -> {
            if (!stopSelfResult(startId)) return;
            stopForeground(STOP_FOREGROUND_REMOVE);
            if (outcomeName.isEmpty()) return;
            var notices = getSystemService(NotificationManager.class);
            if (notices.areNotificationsEnabled()) {
                notices.notify(OUTCOME_ID, notice(outcomeFault.isEmpty() ? "Download complete" : "Download failed")
                        .setCategory(Notification.CATEGORY_STATUS).setContentText(outcomeName).setAutoCancel(true).build());
            }
        });
    }

    void progress(String name, String waiting) {
        String status = !name.isEmpty() ? "Downloading" : switch (waiting) {
            case "wifi" -> "Waiting for Wi-Fi";
            case "offline" -> "Waiting for a connection";
            default -> "Preparing downloads";
        };
        main.post(() -> {
            if (destroyed || (status.equals(said) && name.equals(named))) return;
            said = status;
            named = name;
            getSystemService(NotificationManager.class).notify(FOREGROUND_ID, progressNotice(status, name));
        });
    }

    /** The latest finished job replaces the progress card once all pending work has stopped. */
    void outcome(String name, String fault) {
        main.post(() -> {
            outcomeName = name;
            outcomeFault = fault;
        });
    }

    private Notification.Builder notice(String status) {
        return new Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.download_mark)
                .setShowWhen(false).setContentTitle(status).setContentIntent(openDownloads).setOnlyAlertOnce(true);
    }

    private Notification progressNotice(String status, String name) {
        var notice = notice(status).setCategory(Notification.CATEGORY_PROGRESS).setOngoing(true);
        if (!name.isEmpty()) notice.setContentText(name).setProgress(0, 0, true);
        return notice.build();
    }
}
