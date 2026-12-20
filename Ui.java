package app.urielos;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;
import android.widget.Toast;

/** Couleurs et petites aides d'interface. */
final class Ui {
    static float d = 1f;
    static boolean dark;

    static final int GRAY = 0xFF8E8E93;
    static final int BLUE = 0xFF0A84FF;
    static final int GREEN = 0xFF34C759;

    private Ui() {}

    static void init(Context c) { d = c.getResources().getDisplayMetrics().density; }

    static int dp(float v) { return Math.round(v * d); }

    static int bg() { return dark ? 0xFF000000 : 0xFFF2F2F7; }
    static int card() { return dark ? 0xFF1C1C1E : 0xFFFFFFFF; }
    static int text() { return dark ? 0xFFFFFFFF : 0xFF000000; }
    static int sep() { return dark ? 0xFF38383A : 0xFFD1D1D6; }
    static int press() { return dark ? 0xFF2C2C2E : 0xFFE5E5EA; }

    static GradientDrawable rr(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    static TextView tv(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }

    static void start(Context c, Intent i) {
        try {
            if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) {
            toast(c, "Indisponible sur ce téléphone");
        }
    }

    static int statusBarH(Context c) {
        int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(24);
    }
}
