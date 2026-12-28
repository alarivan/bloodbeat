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
    private static final int ID = 14;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private Downloads downloads;
    private String said = "Preparing downloads";
    private String named = "";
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
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_LOW));
        startForeground(ID, notice(said, named));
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

    void idle(int startId) { main.post(() -> stopSelfResult(startId)); }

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
            getSystemService(NotificationManager.class).notify(ID, notice(status, name));
        });
    }

    private Notification notice(String status, String name) {
        var open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        var notice = new Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.download_mark)
                .setCategory(Notification.CATEGORY_PROGRESS).setShowWhen(false).setContentTitle(status)
                .setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true);
        if (!name.isEmpty()) notice.setContentText(name).setProgress(0, 0, true);
        return notice.build();
    }
}
