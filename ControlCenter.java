package app.urielos;

import android.app.Activity;
import android.app.NotificationManager;
import android.bluetooth.BluetoothAdapter;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.media.AudioManager;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

/** Centre de contrôle : bascules, luminosité, volume, raccourcis. */
final class ControlCenter extends ViewGroup {
    private static final class Cell {
        View v;
        float c, r, cs, rs;
    }

    private final Activity a;
    private final Runnable close;
    private final List<Cell> cells = new ArrayList<>();
    private final Tile air, cell, wifi, bt, dnd, rot, torch;
    private final VSlider bright, vol;
    private final AudioManager am;
    private boolean askedWrite;
    private int padT, padB;
    private final Runnable torchListener;

    ControlCenter(Activity act, Runnable close) {
        super(act);
        this.a = act;
        this.close = close;
        this.am = (AudioManager) act.getSystemService(Context.AUDIO_SERVICE);
        setBackgroundColor(0xC8000000);
        setClickable(true);
        setOnClickListener(v -> close.run());

        View card = new View(act);
        card.setBackground(Ui.rr(0x33FFFFFF, 28));
        add(card, 0, 0, 2, 2);

        air = new Tile(act, "airplane", 0xFFFF9F0A, true,
                () -> go(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)));
        cell = new Tile(act, "cellular", 0xFF30D158, true,
                () -> go(new Intent(Settings.ACTION_WIRELESS_SETTINGS)));
        wifi = new Tile(act, "wifi", 0xFF0A84FF, true, () -> go(new Intent(
                android.os.Build.VERSION.SDK_INT >= 29
                        ? Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                        : Settings.ACTION_WIFI_SETTINGS)));
        bt = new Tile(act, "bluetooth", 0xFF0A84FF, true,
                () -> go(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        Tile[] four = {air, cell, wifi, bt};
        for (int i = 0; i < 4; i++) {
            four[i].setScaleX(0.82f);
            four[i].setScaleY(0.82f);
            add(four[i], i % 2, i / 2, 1, 1);
        }

        bright = new VSlider(act, "sun", this::setBrightness);
        vol = new VSlider(act, "sound", v -> {
            int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(v * max), 0);
        });
        add(bright, 2, 0, 1, 2);
        add(vol, 3, 0, 1, 2);

        dnd = new Tile(act, "moon", 0xFF5E5CE6, true, this::toggleDnd);
        rot = new Tile(act, "rotate", 0xFFFF453A, true, this::toggleRotation);
        Tile settings = new Tile(act, "sliders", 0xFF0A84FF, false, () -> {
            go(new Intent(a, SettingsActivity.class));
        });
        settings.label = "Réglages";
        torch = new Tile(act, "flash", 0xFFFFFFFF, true, () -> Torch.toggle(a));
        Tile timer = new Tile(act, "timer", 0xFF0A84FF, true,
                () -> go(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
        Tile calc = new Tile(act, "calc", 0xFF0A84FF, true, () -> go(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR)));
        Tile cam = new Tile(act, "camera", 0xFF0A84FF, true,
                () -> go(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));
        add(dnd, 0, 2, 1, 1);
        add(rot, 1, 2, 1, 1);
        add(settings, 2, 2, 2, 1);
        add(torch, 0, 3, 1, 1);
        add(timer, 1, 3, 1, 1);
        add(calc, 2, 3, 1, 1);
        add(cam, 3, 3, 1, 1);

        torchListener = () -> torch.post(() -> torch.set(Torch.on));
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        Torch.listeners.add(torchListener);
    }

    @Override protected void onDetachedFromWindow() {
        Torch.listeners.remove(torchListener);
        super.onDetachedFromWindow();
    }

    private void add(View v, float c, float r, float cs, float rs) {
        Cell x = new Cell();
        x.v = v; x.c = c; x.r = r; x.cs = cs; x.rs = rs;
        cells.add(x);
        addView(v);
    }

    void setPadding2(int top, int bottom) {
        padT = top;
        padB = bottom;
        requestLayout();
    }

    private void go(Intent i) {
        Ui.start(a, i);
        close.run();
    }

    // ------------------------------------------------------------------ actions
    private void setBrightness(float v) {
        if (!Settings.System.canWrite(a)) {
            if (!askedWrite) {
                askedWrite = true;
                Ui.toast(a, "Autorise la modification des réglages système");
                Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + a.getPackageName()));
                Ui.start(a, i);
            }
            return;
        }
        ContentResolver cr = a.getContentResolver();
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS,
                Math.max(1, Math.round(v * 255)));
    }

    private void toggleDnd() {
        NotificationManager nm = (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
        if (!nm.isNotificationPolicyAccessGranted()) {
            go(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            return;
        }
        boolean isOn = nm.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL;
        nm.setInterruptionFilter(isOn ? NotificationManager.INTERRUPTION_FILTER_ALL
                : NotificationManager.INTERRUPTION_FILTER_PRIORITY);
        refresh();
    }

    private void toggleRotation() {
        if (!Settings.System.canWrite(a)) {
            go(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + a.getPackageName())));
            return;
        }
        ContentResolver cr = a.getContentResolver();
        int auto = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1);
        Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, auto == 1 ? 0 : 1);
        refresh();
    }

    /** Relit l'état réel du téléphone. */
    void refresh() {
        askedWrite = false;
        ContentResolver cr = a.getContentResolver();
        try {
            air.set(Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0) == 1);
        } catch (Exception ignored) { }
        try {
            WifiManager w = (WifiManager) a.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            wifi.set(w != null && w.isWifiEnabled());
        } catch (Exception ignored) { }
        try {
            BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
            bt.set(ba != null && ba.isEnabled());
        } catch (Exception ignored) { }
        try {
            ConnectivityManager cm = (ConnectivityManager) a.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            NetworkCapabilities nc = n == null ? null : cm.getNetworkCapabilities(n);
            cell.set(nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
        } catch (Exception ignored) { }
        try {
            NotificationManager nm = (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
            dnd.set(nm.isNotificationPolicyAccessGranted()
                    && nm.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL);
        } catch (Exception ignored) { }
        try {
            rot.set(Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1) == 0);
            bright.setV(Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f);
        } catch (Exception ignored) { }
        try {
            vol.setV(am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    / (float) am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        } catch (Exception ignored) { }
        torch.set(Torch.on);
    }

    // ------------------------------------------------------------------ mise en page
    @Override protected void onMeasure(int wms, int hms) {
        setMeasuredDimension(MeasureSpec.getSize(wms), MeasureSpec.getSize(hms));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l, h = b - t;
        int m = Ui.dp(24), gap = Ui.dp(14);
        int u = (w - 2 * m - 3 * gap) / 4;
        int gh = 4 * u + 3 * gap;
        int usable = h - padT - padB;
        int top = padT + Math.max(Ui.dp(16), (usable - gh) / 3);
        for (Cell x : cells) {
            int px = Math.round(m + x.c * (u + gap));
            int py = Math.round(top + x.r * (u + gap));
            int pw = Math.round(x.cs * u + (x.cs - 1) * gap);
            int ph = Math.round(x.rs * u + (x.rs - 1) * gap);
            x.v.measure(MeasureSpec.makeMeasureSpec(pw, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(ph, MeasureSpec.EXACTLY));
            x.v.layout(px, py, px + pw, py + ph);
        }
    }
}
