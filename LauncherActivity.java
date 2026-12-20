package app.urielos;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Écran d'accueil : pages d'icônes, dock, recherche, centre de contrôle et notifications. */
public class LauncherActivity extends Activity {

    static final class App {
        String label, pkg, kind;
        ComponentName cn;
        Bitmap icon;
    }

    private static final String[] KINDS = {"phone", "browser", "messages", "camera", "photos", "settings",
            "clock", "calculator", "music", "notes", "calendar", "mail", "files", "weather", "store"};

    private final List<App> apps = new ArrayList<>();
    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private LinearLayout content, dock;
    private ViewPager pager;
    private Dots dots;
    private ControlCenter cc;
    private LockPanel notif;
    private FrameLayout searchView;
    private EditText searchBox;
    private LinearLayout searchList;
    private BroadcastReceiver pkgRx;
    private String sig = "";
    private int cols, rows, isz, insT, insB;
    private boolean labels;
    private int generation;

    // ------------------------------------------------------------------ cycle de vie
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Prefs.init(this);
        Torch.init(this);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULL_SCREEN);
        insT = Ui.statusBarH(this);
        insB = 0;
        root = new FrameLayout(this) {
            private float x0, y0;
            private boolean cand;

            @Override public boolean onInterceptTouchEvent(MotionEvent e) {
                if (panelOpen()) return false;
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        x0 = e.getX();
                        y0 = e.getY();
                        cand = true;
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if (!cand) break;
                        float dy = e.getY() - y0, dx = e.getX() - x0;
                        if (dy > Ui.dp(36) && dy > Math.abs(dx) * 1.5f) {
                            cand = false;
                            boolean topZone = y0 < insT + Ui.dp(44);
                            if (topZone) {
                                if (x0 > getWidth() * 0.6f) showPanel(cc); else showPanel(notif);
                            } else {
                                showSearch();
                            }
                            return true;
                        }
                        if (Math.abs(dx) > Ui.dp(36)) cand = false;
                        break;
                    default:
                        break;
                }
                return false;
            }

            @Override public boolean onTouchEvent(MotionEvent e) { return true; }
        };
        root.setOnApplyWindowInsetsListener((v, in) -> {
            insT = in.getSystemWindowInsetTop();
            insB = in.getSystemWindowInsetBottom();
            applyInsets();
            return in;
        });
        setContentView(root);
        buildChrome();
        loadApps();

        pkgRx = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { loadApps(); }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        registerReceiver(pkgRx, f);
    }

    @Override protected void onDestroy() {
        try { unregisterReceiver(pkgRx); } catch (Exception ignored) { }
        super.onDestroy();
    }

    @Override protected void onResume() {
        super.onResume();
        Prefs.init(this);
        if (!computeSig().equals(sig)) {
            buildChrome();
            loadApps();
        }
        cc.refresh();
        NotifListener.onChange = notif.reloader;
        notif.reload();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        // bouton Accueil : on revient à la première page
        closeAll();
        if (pager != null) pager.setCurrentItem(0, false);
    }

    @Override public void onBackPressed() {
        closeAll();
    }

    private String computeSig() {
        return Prefs.i("cols", 4) + "," + Prefs.i("rows", 6) + "," + Prefs.b("labels", true)
                + "," + Prefs.b("ios", true) + "," + Ui.dark;
    }

    // ------------------------------------------------------------------ interface
    private void buildChrome() {
        sig = computeSig();
        cols = Prefs.i("cols", 4);
        rows = Prefs.i("rows", 6);
        labels = Prefs.b("labels", true);
        int w = getResources().getDisplayMetrics().widthPixels;
        isz = Math.min(Ui.dp(62), Math.round(w / (float) cols * 0.72f));

        root.removeAllViews();
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        pager = new ViewPager(this);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        plp.topMargin = Ui.dp(36);
        content.addView(pager, plp);
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override public void onPageSelected(int p) {
                dots.set(pager.getAdapter() == null ? 1 : pager.getAdapter().getCount(), p);
            }
        });

        // pastille "Recherche" + points
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(Ui.dp(16), Ui.dp(7), Ui.dp(18), Ui.dp(7));
        pill.setBackground(Ui.rr(0x66303030, 20));
        ImageView mag = new ImageView(this);
        mag.setImageBitmap(Icons.glyphBitmap("search", Ui.dp(14), 0xFFFFFFFF));
        pill.addView(mag, new LinearLayout.LayoutParams(Ui.dp(14), Ui.dp(14)));
        TextView pt = Ui.tv(this, "Recherche", 13, 0xFFFFFFFF, false);
        pt.setPadding(Ui.dp(6), 0, 0, 0);
        pill.addView(pt);
        pill.setOnClickListener(v -> showSearch());
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillLp.gravity = Gravity.CENTER_HORIZONTAL;
        pillLp.topMargin = Ui.dp(4);
        content.addView(pill, pillLp);

        dots = new Dots(this);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.gravity = Gravity.CENTER_HORIZONTAL;
        dlp.topMargin = Ui.dp(8);
        content.addView(dots, dlp);

        // dock
        dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setBackground(Ui.rr(0x55FFFFFF, 30));
        dock.setPadding(Ui.dp(6), 0, Ui.dp(6), 0);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, isz + Ui.dp(26));
        klp.setMargins(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(10));
        content.addView(dock, klp);

        // panneaux
        cc = new ControlCenter(this, () -> hidePanel(cc));
        cc.setVisibility(View.GONE);
        root.addView(cc, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        notif = new LockPanel(this, false, false, 0xCC000000, () -> hidePanel(notif));
        notif.setVisibility(View.GONE);
        root.addView(notif, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        searchView = null;
        applyInsets();
        root.requestApplyInsets();
    }

    private void applyInsets() {
        if (content == null) return;
        content.setPadding(0, insT, 0, insB);
        cc.setPadding2(insT, insB);
        notif.setPadding2(insT + Ui.dp(10), insB + Ui.dp(10));
        if (searchView != null) searchView.setPadding(0, insT, 0, insB);
    }

    private boolean panelOpen() {
        return cc.getVisibility() == View.VISIBLE || notif.getVisibility() == View.VISIBLE
                || (searchView != null && searchView.getVisibility() == View.VISIBLE);
    }

    private void closeAll() {
        if (cc != null && cc.getVisibility() == View.VISIBLE) hidePanel(cc);
        if (notif != null && notif.getVisibility() == View.VISIBLE) hidePanel(notif);
        hideSearch();
    }

    private void showPanel(final View v) {
        if (v == cc) cc.refresh(); else notif.reload();
        v.setVisibility(View.VISIBLE);
        v.setAlpha(0f);
        v.setTranslationY(-Ui.dp(40));
        v.animate().alpha(1f).translationY(0f).setDuration(180).start();
    }

    private void hidePanel(final View v) {
        v.animate().alpha(0f).translationY(-Ui.dp(40)).setDuration(150)
                .withEndAction(() -> v.setVisibility(View.GONE)).start();
    }

    // ------------------------------------------------------------------ applications
    private void loadApps() {
        final int gen = ++generation;
        final int size = isz;
        final boolean ios = Prefs.b("ios", true);
        new Thread(() -> {
            final List<App> l = queryApps(size, ios);
            h.post(() -> {
                if (gen != generation) return;
                apps.clear();
                apps.addAll(l);
                populate();
            });
        }).start();
    }

    private List<App> queryApps(int size, boolean ios) {
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = pm.queryIntentActivities(q, 0);
        List<App> out = new ArrayList<>();
        for (ResolveInfo ri : ris) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals("com.android.settings")) continue;
            App a = new App();
            a.pkg = pkg;
            a.cn = new ComponentName(pkg, ri.activityInfo.name);
            CharSequence lab = ri.loadLabel(pm);
            a.label = lab == null ? pkg : lab.toString();
            boolean own = pkg.equals(getPackageName());
            a.kind = own ? "settings" : kindOf(pkg.toLowerCase());
            if (own) a.label = "Réglages";
            if (own || (ios && a.kind != null)) {
                a.icon = Icons.tile(a.kind, size);
                if (!own) a.label = nameOf(a.kind, a.label);
            } else {
                a.icon = Icons.fromDrawable(ri.loadIcon(pm), size);
            }
            out.add(a);
        }
        Collections.sort(out, new Comparator<App>() {
            @Override public int compare(App x, App y) {
                int rx = rank(x.kind), ry = rank(y.kind);
                if (rx != ry) return rx - ry;
                return x.label.compareToIgnoreCase(y.label);
            }
        });
        return out;
    }

    private static int rank(String kind) {
        if (kind == null) return 100;
        for (int i = 0; i < KINDS.length; i++) if (KINDS[i].equals(kind)) return i;
        return 100;
    }

    private static String kindOf(String p) {
        if (p.contains("dialer") || p.endsWith(".phone") || p.contains("incallui")) return "phone";
        if (p.contains("mms") || p.contains("messaging") || p.contains(".message")) return "messages";
        if (p.contains("camera")) return "camera";
        if (p.contains("gallery") || p.contains("photos")) return "photos";
        if (p.contains("calculator")) return "calculator";
        if (p.contains("deskclock") || p.contains("clock")) return "clock";
        if (p.equals("com.android.chrome") || p.contains("browser")) return "browser";
        if (p.contains("notes")) return "notes";
        if (p.contains("music")) return "music";
        if (p.contains("weather")) return "weather";
        if (p.contains("filemanager") || p.contains("fileexplorer") || p.contains("documentsui")
                || p.endsWith(".files")) return "files";
        if (p.contains("email")) return "mail";
        if (p.contains("calendar")) return "calendar";
        if (p.equals("com.android.vending")) return "store";
        return null;
    }

    private static String nameOf(String kind, String fallback) {
        switch (kind) {
            case "phone": return "Téléphone";
            case "messages": return "Messages";
            case "camera": return "Appareil photo";
            case "photos": return "Photos";
            case "clock": return "Horloge";
            case "calculator": return "Calculette";
            case "browser": return "Navigateur";
            case "notes": return "Notes";
            case "music": return "Musique";
            case "weather": return "Météo";
            case "files": return "Fichiers";
            case "mail": return "Mail";
            case "calendar": return "Calendrier";
            case "store": return "Boutique";
            default: return fallback;
        }
    }

    private void populate() {
        List<App> rest = new ArrayList<>(apps);
        List<App> dockApps = new ArrayList<>();
        for (String k : new String[]{"phone", "browser", "messages", "camera", "music"}) {
            if (dockApps.size() >= 4) break;
            for (App a : rest) {
                if (k.equals(a.kind)) { dockApps.add(a); rest.remove(a); break; }
            }
        }
        dock.removeAllViews();
        for (App a : dockApps) {
            dock.addView(cell(a, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
        final int per = cols * rows;
        final int n = Math.max(1, (rest.size() + per - 1) / per);
        final List<App> pages = rest;
        pager.setAdapter(new PagerAdapter() {
            @Override public int getCount() { return n; }
            @Override public boolean isViewFromObject(View v, Object o) { return v == o; }
            @Override public Object instantiateItem(ViewGroup c, int pos) {
                IconGrid g = new IconGrid(c.getContext(), cols, rows);
                for (int i = pos * per; i < Math.min(pages.size(), (pos + 1) * per); i++) {
                    g.addView(cell(pages.get(i), labels));
                }
                c.addView(g);
                return g;
            }
            @Override public void destroyItem(ViewGroup c, int pos, Object o) { c.removeView((View) o); }
        });
        dots.set(n, 0);
    }

    private View cell(final App a, boolean withLabel) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER);
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(a.icon);
        v.addView(iv, new LinearLayout.LayoutParams(isz, isz));
        if (withLabel) {
            TextView t = Ui.tv(this, a.label, 11, 0xFFFFFFFF, false);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            t.setShadowLayer(3f, 0f, 1f, 0x99000000);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = Ui.dp(5);
            tlp.leftMargin = Ui.dp(2);
            tlp.rightMargin = Ui.dp(2);
            v.addView(t, tlp);
        }
        v.setOnClickListener(x -> launch(a, x));
        v.setOnLongClickListener(x -> { menu(a); return true; });
        v.setOnTouchListener((x, e) -> {
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) x.animate().scaleX(0.92f).scaleY(0.92f).setDuration(70).start();
            else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL)
                x.animate().scaleX(1f).scaleY(1f).setDuration(90).start();
            return false;
        });
        return v;
    }

    private void launch(App a, View from) {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(a.cn)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            ActivityOptions o = ActivityOptions.makeScaleUpAnimation(from, 0, 0,
                    Math.max(1, from.getWidth()), Math.max(1, from.getHeight()));
            startActivity(i, o.toBundle());
        } catch (Exception e) {
            Ui.toast(this, "Impossible d'ouvrir " + a.label);
        }
    }

    private void menu(final App a) {
        new AlertDialog.Builder(this)
                .setTitle(a.label)
                .setItems(new String[]{"Informations sur l'app", "Désinstaller"}, (d, which) -> {
                    Uri u = Uri.parse("package:" + a.pkg);
                    if (which == 0) Ui.start(this, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, u));
                    else Ui.start(this, new Intent(Intent.ACTION_DELETE, u));
                })
                .show();
    }

    // ------------------------------------------------------------------ recherche
    private void showSearch() {
        if (searchView == null) {
            searchView = new FrameLayout(this);
            searchView.setBackgroundColor(0xE6101010);
            searchView.setClickable(true);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(Ui.dp(16), Ui.dp(16), Ui.dp(16), 0);
            searchBox = new EditText(this);
            searchBox.setHint("Rechercher une app");
            searchBox.setHintTextColor(0x99FFFFFF);
            searchBox.setTextColor(0xFFFFFFFF);
            searchBox.setTextSize(16);
            searchBox.setSingleLine(true);
            searchBox.setBackground(Ui.rr(0x33FFFFFF, 12));
            searchBox.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
            col.addView(searchBox, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(42)));
            ScrollView sv = new ScrollView(this);
            searchList = new LinearLayout(this);
            searchList.setOrientation(LinearLayout.VERTICAL);
            sv.addView(searchList);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            slp.topMargin = Ui.dp(12);
            col.addView(sv, slp);
            searchView.addView(col, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            root.addView(searchView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            searchBox.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void afterTextChanged(Editable e) { fillSearch(e.toString()); }
            });
            applyInsets();
        }
        searchView.setVisibility(View.VISIBLE);
        searchBox.setText("");
        fillSearch("");
        searchBox.requestFocus();
        InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (im != null) im.showSoftInput(searchBox, 0);
    }

    private void hideSearch() {
        if (searchView == null || searchView.getVisibility() != View.VISIBLE) return;
        InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (im != null) im.hideSoftInputFromWindow(searchBox.getWindowToken(), 0);
        searchView.setVisibility(View.GONE);
    }

    private void fillSearch(String q) {
        searchList.removeAllViews();
        String s = q.trim().toLowerCase();
        int shown = 0;
        for (final App a : apps) {
            if (!s.isEmpty() && !a.label.toLowerCase().contains(s)) continue;
            if (shown++ >= 10) break;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(6), 0, Ui.dp(6));
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(a.icon);
            row.addView(iv, new LinearLayout.LayoutParams(Ui.dp(44), Ui.dp(44)));
            TextView t = Ui.tv(this, a.label, 16, 0xFFFFFFFF, false);
            t.setPadding(Ui.dp(14), 0, 0, 0);
            row.addView(t);
            row.setOnClickListener(v -> {
                hideSearch();
                launch(a, v);
            });
            searchList.addView(row);
        }
    }
}
