package app.urielos;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.provider.MediaStore;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;

import java.util.List;

/**
 * Heure + date + notifications. Sert à la fois d'écran de verrouillage et de
 * panneau de notifications (glisser depuis le haut à gauche de l'écran d'accueil).
 */
final class LockPanel extends FrameLayout {
    private final boolean lock;
    private final boolean hideContent;
    private final Runnable onSwipeUp;
    private final LinearLayout list;
    private final Tile torchTile;
    private final Runnable torchListener;
    final Runnable reloader = new Runnable() {
        @Override public void run() { reload(); }
    };
    private float startY;
    private boolean startOk;

    LockPanel(Context c, boolean lock, boolean hideContent, int scrim, Runnable onSwipeUp) {
        super(c);
        this.lock = lock;
        this.hideContent = hideContent;
        this.onSwipeUp = onSwipeUp;
        setBackgroundColor(scrim);

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.dp(16), Ui.dp(40), Ui.dp(16), Ui.dp(16));
        addView(col, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextClock date = new TextClock(c);
        date.setFormat12Hour("EEEE d MMMM");
        date.setFormat24Hour("EEEE d MMMM");
        date.setTextColor(0xFFFFFFFF);
        date.setTextSize(19);
        date.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(date);

        TextClock time = new TextClock(c);
        time.setFormat12Hour("HH:mm");
        time.setFormat24Hour("HH:mm");
        time.setTextColor(0xFFFFFFFF);
        time.setTextSize(86);
        time.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        time.setIncludeFontPadding(false);
        col.addView(time);

        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.topMargin = Ui.dp(20);
        col.addView(sv, slp);

        if (lock) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            torchTile = new Tile(c, "flash", 0xFFFFFFFF, true, () -> Torch.toggle(getContext()));
            Tile cam = new Tile(c, "camera", 0xFF0A84FF, true, () -> {
                Ui.start(getContext(), new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
                if (this.onSwipeUp != null) this.onSwipeUp.run();
            });
            int sz = Ui.dp(52);
            row.addView(torchTile, new LinearLayout.LayoutParams(sz, sz));
            View sp = new View(c);
            row.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
            row.addView(cam, new LinearLayout.LayoutParams(sz, sz));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.leftMargin = Ui.dp(24);
            rlp.rightMargin = Ui.dp(24);
            rlp.topMargin = Ui.dp(8);
            col.addView(row, rlp);
        } else {
            torchTile = null;
        }
        TextView hint = Ui.tv(c, lock ? "Balayez vers le haut pour ouvrir"
                : "Balayez vers le haut pour fermer", 13, 0xCCFFFFFF, false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(10);
        col.addView(hint, hlp);

        torchListener = () -> post(() -> { if (torchTile != null) torchTile.set(Torch.on); });
        reload();
    }

    void setPadding2(int top, int bottom) {
        setPadding(0, top, 0, bottom);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        NotifListener.onChange = reloader;
        Torch.listeners.add(torchListener);
        if (torchTile != null) torchTile.set(Torch.on);
        reload();
    }

    @Override protected void onDetachedFromWindow() {
        if (NotifListener.onChange == reloader) NotifListener.onChange = null;
        Torch.listeners.remove(torchListener);
        super.onDetachedFromWindow();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startY = e.getY();
                startOk = e.getY() > getHeight() * 0.5f;
                break;
            case MotionEvent.ACTION_UP:
                if (startOk && startY - e.getY() > Ui.dp(100) && onSwipeUp != null) onSwipeUp.run();
                startOk = false;
                break;
            case MotionEvent.ACTION_CANCEL:
                startOk = false;
                break;
            default:
                break;
        }
        return super.dispatchTouchEvent(e);
    }

    // ------------------------------------------------------------------ notifications
    void reload() {
        Context c = getContext();
        list.removeAllViews();
        if (!NotifListener.enabled(c)) {
            TextView t = Ui.tv(c, "Touchez ici pour afficher vos notifications (autorisation requise)",
                    14, 0xFFFFFFFF, false);
            t.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(14));
            t.setBackground(Ui.rr(0x33FFFFFF, 18));
            t.setOnClickListener(v -> {
                Ui.start(c, new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                if (onSwipeUp != null) onSwipeUp.run();
            });
            list.addView(t, lp());
            return;
        }
        List<StatusBarNotification> l = NotifListener.list();
        if (l.isEmpty()) {
            TextView t = Ui.tv(c, "Aucune notification", 15, 0x99FFFFFF, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(24), 0, 0);
            list.addView(t, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }
        PackageManager pm = c.getPackageManager();
        int shown = 0;
        for (StatusBarNotification sbn : l) {
            if (shown++ >= 20) break;
            list.addView(card(c, pm, sbn), lp());
        }
        TextView clear = Ui.tv(c, "Tout effacer", 14, 0xFFFFFFFF, true);
        clear.setGravity(Gravity.CENTER);
        clear.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), Ui.dp(8));
        clear.setBackground(Ui.rr(0x33FFFFFF, 18));
        clear.setOnClickListener(v -> {
            NotifListener n = NotifListener.inst;
            if (n != null) n.cancelAllNotifications();
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.CENTER_HORIZONTAL;
        clp.topMargin = Ui.dp(6);
        list.addView(clear, clp);
    }

    private LinearLayout.LayoutParams lp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.bottomMargin = Ui.dp(8);
        return p;
    }

    private View card(Context c, PackageManager pm, final StatusBarNotification sbn) {
        final Notification n = sbn.getNotification();
        String app;
        try {
            app = pm.getApplicationLabel(pm.getApplicationInfo(sbn.getPackageName(), 0)).toString();
        } catch (Exception e) {
            app = sbn.getPackageName();
        }
        CharSequence title = n.extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = n.extras.getCharSequence(Notification.EXTRA_TEXT);

        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(12));
        box.setBackground(Ui.rr(0x38FFFFFF, 20));

        TextView head = Ui.tv(c, app.toUpperCase(), 11, 0xB3FFFFFF, true);
        head.setSingleLine(true);
        box.addView(head);
        if (hideContent) {
            box.addView(Ui.tv(c, "Notification", 15, 0xFFFFFFFF, true));
        } else {
            if (title != null) {
                TextView t = Ui.tv(c, title.toString(), 15, 0xFFFFFFFF, true);
                t.setSingleLine(true);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                box.addView(t);
            }
            if (text != null) {
                TextView t = Ui.tv(c, text.toString(), 14, 0xE6FFFFFF, false);
                t.setMaxLines(2);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                box.addView(t);
            }
        }
        box.setOnClickListener(v -> {
            try {
                if (n.contentIntent != null) n.contentIntent.send();
            } catch (PendingIntent.CanceledException ignored) { }
            NotifListener l = NotifListener.inst;
            if (l != null && (n.flags & Notification.FLAG_AUTO_CANCEL) != 0) {
                try { l.cancelNotification(sbn.getKey()); } catch (Exception ignored) { }
            }
            if (onSwipeUp != null) onSwipeUp.run();
        });
        return box;
    }
}
