package app.urielos;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Application Réglages, en style iOS. Les pages "système" ouvrent les vrais réglages Android. */
public class SettingsActivity extends Activity {
    private final List<String> stack = new ArrayList<>();
    private LinearLayout page;
    private ScrollView scroll;
    private TextView back;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Prefs.init(this);
        int bg = Ui.bg();
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        if (!Ui.dark) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);

        back = Ui.tv(this, "", 17, Ui.BLUE, false);
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        back.setOnClickListener(v -> onBackPressed());
        root.addView(back, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(44)));

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, 0, 0, Ui.dp(40));
        scroll.addView(page, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        push("root");
    }

    @Override protected void onResume() {
        super.onResume();
        if (!stack.isEmpty()) render(false); // met à jour les valeurs (autorisations accordées, etc.)
    }

    @Override public void onBackPressed() {
        if (stack.size() > 1) {
            stack.remove(stack.size() - 1);
            render(true);
        } else {
            finish();
        }
    }

    private void push(String id) {
        stack.add(id);
        render(true);
    }

    private String top() { return stack.get(stack.size() - 1); }

    private static String title(String id) {
        switch (id) {
            case "root": return "Réglages";
            case "general": return "Général";
            case "display": return "Affichage et luminosité";
            case "home": return "Écran d'accueil";
            case "lock": return "Écran de verrouillage";
            case "cc": return "Centre de contrôle";
            case "notifs": return "Notifications";
            default: return "";
        }
    }

    private void render() { render(false); }

    private void render(boolean reset) {
        String id = top();
        page.removeAllViews();
        if (reset) scroll.scrollTo(0, 0);
        if (stack.size() > 1) {
            back.setVisibility(View.VISIBLE);
            back.setText("‹  " + title(stack.get(stack.size() - 2)));
        } else {
            back.setVisibility(View.INVISIBLE);
            back.setText(" ");
        }
        TextView t = Ui.tv(this, title(id), 32, Ui.text(), true);
        t.setPadding(Ui.dp(20), Ui.dp(4), Ui.dp(20), Ui.dp(8));
        page.addView(t);
        switch (id) {
            case "root": buildRoot(); break;
            case "general": buildGeneral(); break;
            case "display": buildDisplay(); break;
            case "home": buildHome(); break;
            case "lock": buildLock(); break;
            case "cc": buildCc(); break;
            case "notifs": buildNotifs(); break;
            default: break;
        }
    }

    // ------------------------------------------------------------------ pages
    private void buildRoot() {
        LinearLayout s1 = section(null);
        boolean air = Settings.Global.getInt(getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
        row(s1, "airplane", "Mode avion", air ? "Activé" : "Désactivé",
                () -> sys(Settings.ACTION_AIRPLANE_MODE_SETTINGS));
        row(s1, "wifi", "Wi-Fi", wifiState(), () -> sys(Settings.ACTION_WIFI_SETTINGS));
        row(s1, "bluetooth", "Bluetooth", null, () -> sys(Settings.ACTION_BLUETOOTH_SETTINGS));
        row(s1, "cellular", "Réseau mobile", null, () -> sys(Settings.ACTION_WIRELESS_SETTINGS));

        LinearLayout s2 = section(null);
        row(s2, "bell", "Notifications", null, () -> push("notifs"));
        row(s2, "sound", "Sons et vibrations", null, () -> sys(Settings.ACTION_SOUND_SETTINGS));
        row(s2, "moon", "Concentration", null,
                () -> sys(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));

        LinearLayout s3 = section(null);
        row(s3, "general", "Général", null, () -> push("general"));
        row(s3, "sliders", "Centre de contrôle", null, () -> push("cc"));
        row(s3, "sun", "Affichage et luminosité", Ui.dark ? "Sombre" : "Clair", () -> push("display"));
        row(s3, "grid", "Écran d'accueil", null, () -> push("home"));
        row(s3, "access", "Accessibilité", null, () -> sys(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        row(s3, "wallpaper", "Fond d'écran", null, () -> {
            try {
                startActivity(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), "Fond d'écran"));
            } catch (Exception e) {
                Ui.toast(this, "Indisponible sur ce téléphone");
            }
        });

        LinearLayout s4 = section(null);
        row(s4, "lock", "Écran de verrouillage", Prefs.b("lockOn", false) ? "Activé" : "Désactivé",
                () -> push("lock"));
        row(s4, "battery", "Batterie", null, () -> sys(Settings.ACTION_BATTERY_SAVER_SETTINGS));
        row(s4, "lock", "Confidentialité et sécurité", null, () -> sys(Settings.ACTION_SECURITY_SETTINGS));
        row(s4, "storage", "Applications", null, () -> sys(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS));

        LinearLayout s5 = section(null);
        row(s5, "settings", "Tous les réglages Android", null, () -> sys(Settings.ACTION_SETTINGS));
        footer("Les pages qui n'existent pas dans UrielOS ouvrent les vrais réglages de ton téléphone.");
    }

    private void buildGeneral() {
        LinearLayout s = section(null);
        row(s, "info", "Informations", Build.MODEL, () -> sys(Settings.ACTION_DEVICE_INFO_SETTINGS));
        row(s, "storage", "Stockage", null, () -> sys(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
        LinearLayout s2 = section(null);
        row(s2, "general", "Date et heure", null, () -> sys(Settings.ACTION_DATE_SETTINGS));
        row(s2, "general", "Langue et région", null, () -> sys(Settings.ACTION_LOCALE_SETTINGS));
        row(s2, "general", "Clavier", null, () -> sys(Settings.ACTION_INPUT_METHOD_SETTINGS));
        LinearLayout s3 = section(null);
        row(s3, "grid", "Application d'accueil par défaut", null, () -> sys(Settings.ACTION_HOME_SETTINGS));
    }

    private void buildDisplay() {
        LinearLayout s = section("Apparence");
        checkRow(s, "Clair", !Ui.dark, () -> setDark(false));
        checkRow(s, "Sombre", Ui.dark, () -> setDark(true));
        LinearLayout s2 = section(null);
        row(s2, "sun", "Luminosité et réglages d'écran", null, () -> sys(Settings.ACTION_DISPLAY_SETTINGS));
        footer("Le mode sombre s'applique à Réglages. Le fond d'écran de l'écran d'accueil reste celui de ton téléphone.");
    }

    private void setDark(boolean d) {
        Prefs.set("dark", d);
        recreate();
    }

    private void buildHome() {
        LinearLayout s = section("Icônes");
        toggle(s, "Icônes style iOS", "ios", true);
        toggle(s, "Afficher les noms", "labels", true);
        LinearLayout s2 = section("Grille");
        stepper(s2, "Colonnes", "cols", 3, 5, 4);
        stepper(s2, "Lignes", "rows", 4, 7, 6);
        LinearLayout s3 = section(null);
        row(s3, "grid", "Définir UrielOS comme écran d'accueil", null, () -> sys(Settings.ACTION_HOME_SETTINGS));
        footer("Moins de colonnes et de lignes = icônes plus grandes. Les changements s'appliquent dès que tu reviens à l'écran d'accueil.");
    }

    private void buildLock() {
        boolean overlay = Settings.canDrawOverlays(this);
        LinearLayout s = section(null);
        toggleCb(s, "Écran de verrouillage UrielOS", Prefs.b("lockOn", false), on -> {
            if (on && !Settings.canDrawOverlays(this)) {
                Ui.toast(this, "Autorise d'abord l'affichage par-dessus les autres apps");
                Ui.start(this, new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            }
            Prefs.set("lockOn", on);
            if (on) {
                try { LockService.start(this); } catch (Exception e) { Ui.toast(this, "Impossible de démarrer"); }
            } else {
                LockService.stop(this);
            }
            render();
        });
        LinearLayout s2 = section("Autorisations");
        row(s2, "lock", "Affichage par-dessus les autres apps", overlay ? "Autorisé" : "À autoriser",
                () -> Ui.start(this, new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()))));
        row(s2, "bell", "Accès aux notifications", NotifListener.enabled(this) ? "Autorisé" : "À autoriser",
                () -> sys(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        row(s2, "settings", "Démarrage auto et fenêtres (Xiaomi)", null, () -> appDetails());
        LinearLayout s3 = section(null);
        row(s3, "lock", "Essayer l'écran de verrouillage", null,
                () -> Ui.start(this, new Intent(this, LockActivity.class)));
        footer("Il s'affiche quand l'écran s'éteint, au-dessus du verrouillage d'Android. Si tu as un code ou une empreinte, "
                + "Android te les demande quand tu glisses vers le haut, et le contenu des notifications est masqué.\n\n"
                + "Sur Xiaomi (HyperOS/MIUI), ouvre « Démarrage auto et fenêtres », puis Autres autorisations : "
                + "active « Afficher des fenêtres pop-up en arrière-plan » et « Démarrage automatique », "
                + "et mets la batterie en « Aucune restriction ».");
    }

    private void buildCc() {
        boolean w = Settings.System.canWrite(this);
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        boolean dnd = nm.isNotificationPolicyAccessGranted();
        LinearLayout s = section("Autorisations");
        row(s, "sun", "Modifier les réglages système", w ? "Autorisé" : "À autoriser",
                () -> Ui.start(this, new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + getPackageName()))));
        row(s, "moon", "Accès à Ne pas déranger", dnd ? "Autorisé" : "À autoriser",
                () -> sys(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        footer("Sur l'écran d'accueil, glisse vers le bas depuis le coin en haut à droite pour ouvrir le centre de contrôle, "
                + "et depuis le haut à gauche pour les notifications.\n\n"
                + "La luminosité et la rotation ont besoin de la première autorisation. "
                + "Android ne permet pas à une app d'activer le Wi-Fi ou le Bluetooth d'un geste : ces boutons ouvrent le panneau Android.");
    }

    private void buildNotifs() {
        LinearLayout s = section(null);
        row(s, "bell", "Afficher dans UrielOS", NotifListener.enabled(this) ? "Autorisé" : "À autoriser",
                () -> sys(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        row(s, "storage", "Gérer les applications", null,
                () -> sys(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS));
        footer("Autorise UrielOS à lire les notifications pour les voir dans le panneau (glisser depuis le haut à gauche) "
                + "et sur l'écran de verrouillage.");
    }

    // ------------------------------------------------------------------ helpers d'action
    private void sys(String action) {
        Ui.start(this, new Intent(action));
    }

    private void appDetails() {
        Ui.start(this, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName())));
    }

    private String wifiState() {
        try {
            WifiManager w = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            return w != null && w.isWifiEnabled() ? "Activé" : "Désactivé";
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ éléments d'interface
    private LinearLayout section(String header) {
        if (header != null) {
            TextView h = Ui.tv(this, header.toUpperCase(), 13, Ui.GRAY, false);
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hp.setMargins(Ui.dp(32), Ui.dp(18), Ui.dp(16), Ui.dp(6));
            page.addView(h, hp);
        }
        LinearLayout s = new LinearLayout(this);
        s.setOrientation(LinearLayout.VERTICAL);
        s.setBackground(Ui.rr(Ui.card(), 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(16), header == null ? Ui.dp(18) : 0, Ui.dp(16), 0);
        page.addView(s, lp);
        return s;
    }

    private void footer(String text) {
        TextView t = Ui.tv(this, text, 13, Ui.GRAY, false);
        t.setPadding(Ui.dp(32), Ui.dp(8), Ui.dp(32), 0);
        page.addView(t);
    }

    private void sepIfNeeded(LinearLayout sec, boolean icon) {
        if (sec.getChildCount() > 0) {
            View v = new View(this);
            v.setBackgroundColor(Ui.sep());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(0.5f)));
            lp.leftMargin = icon ? Ui.dp(60) : Ui.dp(16);
            sec.addView(v, lp);
        }
    }

    private LinearLayout baseRow(boolean clickable) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(48));
        r.setPadding(Ui.dp(16), Ui.dp(6), Ui.dp(14), Ui.dp(6));
        if (clickable) {
            StateListDrawable sl = new StateListDrawable();
            sl.addState(new int[]{android.R.attr.state_pressed}, new ColorDrawable(Ui.press()));
            sl.addState(new int[]{}, new ColorDrawable(0x00000000));
            r.setBackground(sl);
        }
        return r;
    }

    private void row(LinearLayout sec, String kind, String title, String value, Runnable click) {
        sepIfNeeded(sec, kind != null);
        LinearLayout r = baseRow(true);
        if (kind != null) {
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(Icons.tile(kind, Ui.dp(29)));
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Ui.dp(29), Ui.dp(29));
            ip.rightMargin = Ui.dp(14);
            r.addView(iv, ip);
        }
        TextView t = Ui.tv(this, title, 17, Ui.text(), false);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null) {
            TextView v = Ui.tv(this, value, 17, Ui.GRAY, false);
            v.setPadding(Ui.dp(8), 0, Ui.dp(6), 0);
            r.addView(v);
        }
        TextView ch = Ui.tv(this, "›", 24, 0xFFC7C7CC, false);
        r.addView(ch);
        r.setOnClickListener(v -> click.run());
        sec.addView(r, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void checkRow(LinearLayout sec, String title, boolean checked, Runnable click) {
        sepIfNeeded(sec, false);
        LinearLayout r = baseRow(true);
        r.addView(Ui.tv(this, title, 17, Ui.text(), false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (checked) r.addView(Ui.tv(this, "✓", 20, Ui.BLUE, true));
        r.setOnClickListener(v -> click.run());
        sec.addView(r);
    }

    private void toggle(LinearLayout sec, String title, final String key, boolean def) {
        toggleCb(sec, title, Prefs.b(key, def), on -> Prefs.set(key, on));
    }

    private void toggleCb(LinearLayout sec, String title, boolean value, IosSwitch.Cb cb) {
        sepIfNeeded(sec, false);
        LinearLayout r = baseRow(false);
        r.addView(Ui.tv(this, title, 17, Ui.text(), false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        IosSwitch sw = new IosSwitch(this, value);
        sw.cb = cb;
        r.addView(sw);
        sec.addView(r);
    }

    private void stepper(LinearLayout sec, String title, final String key, final int min, final int max, int def) {
        sepIfNeeded(sec, false);
        LinearLayout r = baseRow(false);
        r.addView(Ui.tv(this, title, 17, Ui.text(), false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView val = Ui.tv(this, String.valueOf(Prefs.i(key, def)), 17, Ui.GRAY, false);
        val.setGravity(Gravity.CENTER);
        TextView minus = Ui.tv(this, "–", 26, Ui.BLUE, true);
        TextView plus = Ui.tv(this, "+", 26, Ui.BLUE, true);
        minus.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        plus.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        minus.setTypeface(Typeface.DEFAULT_BOLD);
        final int d = def;
        minus.setOnClickListener(v -> {
            int n = Math.max(min, Prefs.i(key, d) - 1);
            Prefs.set(key, n);
            val.setText(String.valueOf(n));
        });
        plus.setOnClickListener(v -> {
            int n = Math.min(max, Prefs.i(key, d) + 1);
            Prefs.set(key, n);
            val.setText(String.valueOf(n));
        });
        r.addView(minus);
        r.addView(val, new LinearLayout.LayoutParams(Ui.dp(28), ViewGroup.LayoutParams.WRAP_CONTENT));
        r.addView(plus);
        sec.addView(r);
    }
}
