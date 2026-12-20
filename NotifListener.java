package app.urielos;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Lit les notifications du téléphone pour les afficher dans notre panneau. */
public class NotifListener extends NotificationListenerService {
    static NotifListener inst;
    static Runnable onChange;
    private static final Handler H = new Handler(Looper.getMainLooper());

    @Override public void onListenerConnected() { inst = this; fire(); }
    @Override public void onListenerDisconnected() { inst = null; fire(); }
    @Override public void onNotificationPosted(StatusBarNotification s) { fire(); }
    @Override public void onNotificationRemoved(StatusBarNotification s) { fire(); }

    static void fire() {
        final Runnable r = onChange;
        if (r != null) H.post(r);
    }

    static boolean enabled(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(c.getPackageName());
    }

    static List<StatusBarNotification> list() {
        List<StatusBarNotification> out = new ArrayList<>();
        NotifListener l = inst;
        if (l != null) {
            try {
                StatusBarNotification[] arr = l.getActiveNotifications();
                if (arr != null) {
                    for (StatusBarNotification n : arr) {
                        if ((n.getNotification().flags & android.app.Notification.FLAG_GROUP_SUMMARY) == 0) {
                            out.add(n);
                        }
                    }
                }
            } catch (Exception ignored) { }
        }
        Collections.sort(out, new Comparator<StatusBarNotification>() {
            @Override public int compare(StatusBarNotification x, StatusBarNotification y) {
                return Long.compare(y.getPostTime(), x.getPostTime());
            }
        });
        return out;
    }
}
