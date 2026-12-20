package app.urielos;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;

/** Petit service qui affiche notre écran de verrouillage quand l'écran s'éteint. */
public class LockService extends Service {
    private BroadcastReceiver rx;

    static void start(Context c) {
        Intent i = new Intent(c, LockService.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    }

    static void stop(Context c) { c.stopService(new Intent(c, LockService.class)); }

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel("lock", "Écran de verrouillage",
                NotificationManager.IMPORTANCE_MIN));
        Notification n = new Notification.Builder(this, "lock")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("Écran de verrouillage actif")
                .setOngoing(true)
                .build();
        startForeground(1, n);
        rx = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                if (Settings.canDrawOverlays(c)) {
                    Intent l = new Intent(c, LockActivity.class);
                    l.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    try { c.startActivity(l); } catch (Exception ignored) { }
                }
            }
        };
        registerReceiver(rx, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

    @Override public int onStartCommand(Intent i, int flags, int id) { return START_STICKY; }

    @Override public void onDestroy() {
        try { unregisterReceiver(rx); } catch (Exception ignored) { }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
