package app.urielos;

import android.app.Activity;
import android.app.KeyguardManager;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;

/** Écran de verrouillage par-dessus celui d'Android (le code PIN reste géré par Android). */
public class LockActivity extends Activity {
    private LockPanel panel;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Prefs.init(this);
        Torch.init(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULL_SCREEN);
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        boolean secure = km != null && km.isDeviceSecure();
        panel = new LockPanel(this, true, secure, 0x55000000, this::unlock);
        panel.setPadding2(Ui.statusBarH(this) + Ui.dp(10), Ui.dp(24));
        setContentView(panel);
    }

    private void unlock() {
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (km != null && km.isKeyguardLocked()) {
            km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override public void onDismissSucceeded() { finish(); }
                @Override public void onDismissError() { finish(); }
            });
        } else {
            finish();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        panel.reload();
    }

    @Override public void onBackPressed() {
        // volontairement ignoré : on déverrouille en glissant vers le haut
    }
}
