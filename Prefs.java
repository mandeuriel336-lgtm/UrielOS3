package app.urielos;

import android.content.Context;
import android.content.SharedPreferences;

/** Petits réglages sauvegardés (colonnes, lignes, thème...). */
final class Prefs {
    private static SharedPreferences sp;

    private Prefs() {}

    static void init(Context c) {
        if (sp == null) sp = c.getApplicationContext().getSharedPreferences("p", Context.MODE_PRIVATE);
        Ui.init(c);
        Ui.dark = sp.getBoolean("dark", false);
    }

    static boolean b(String k, boolean d) { return sp.getBoolean(k, d); }
    static void set(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); }
    static int i(String k, int d) { return sp.getInt(k, d); }
    static void set(String k, int v) { sp.edit().putInt(k, v).apply(); }
}
