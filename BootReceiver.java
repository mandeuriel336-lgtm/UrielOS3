package app.urielos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Prefs.init(c);
        if (Prefs.b("lockOn", false)) {
            try { LockService.start(c); } catch (Exception ignored) { }
        }
    }
}
