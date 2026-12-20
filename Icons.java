package app.urielos;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Toutes les icônes sont dessinées ici, en code (aucune image, aucun logo copié).
 * Chaque icône est dessinée une seule fois puis gardée en mémoire : léger pour un petit processeur.
 */
final class Icons {
    private Icons() {}

    // ---------------------------------------------------------------- couleurs de fond
    static int[] pal(String k) {
        switch (k) {
            case "phone": case "messages": return new int[]{0xFF5BE06B, 0xFF22B33A};
            case "camera": return new int[]{0xFFDADADF, 0xFF8E8E93, 0xFF1C1C1E};
            case "photos": return new int[]{0xFFFFFFFF, 0xFFF2F2F7};
            case "settings": return new int[]{0xFFA0A0A6, 0xFF636368, 0xFFE5E5EA};
            case "general": return new int[]{0xFF9A9AA0, 0xFF8E8E93};
            case "clock": case "calculator": return new int[]{0xFF2C2C2E, 0xFF000000};
            case "browser": return new int[]{0xFFFFFFFF, 0xFFEAF2FF};
            case "notes": case "calendar": return new int[]{0xFFFFFFFF, 0xFFF7F7F7};
            case "music": return new int[]{0xFFFF6A88, 0xFFFA2D48};
            case "weather": return new int[]{0xFF3A86F0, 0xFF7CC7F8};
            case "files": return new int[]{0xFFFFFFFF, 0xFFEAF3FF};
            case "mail": return new int[]{0xFF4DB2FF, 0xFF0A66F0};
            case "store": return new int[]{0xFF1CC4FF, 0xFF0A5AF5};
            case "airplane": return new int[]{0xFFFF9F0A, 0xFFFF9F0A};
            case "wifi": case "bluetooth": case "sun": case "grid": case "access": case "lock":
                return new int[]{0xFF0A84FF, 0xFF0A84FF};
            case "cellular": case "battery": return new int[]{0xFF30D158, 0xFF30D158};
            case "bell": return new int[]{0xFFFF453A, 0xFFFF453A};
            case "sound": return new int[]{0xFFFF2D55, 0xFFFF2D55};
            case "moon": return new int[]{0xFF5E5CE6, 0xFF5E5CE6};
            case "wallpaper": return new int[]{0xFF32ADE6, 0xFF32ADE6};
            default: return new int[]{0xFF8E8E93, 0xFF8E8E93};
        }
    }

    // ---------------------------------------------------------------- icônes complètes
    /** Icône d'app style iOS (carré arrondi + dessin). */
    static Bitmap tile(String kind, int s) {
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        int[] p = pal(kind);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, 0, s, p[0], p[1], Shader.TileMode.CLAMP));
        c.drawRect(0, 0, s, s, bg);
        glyph(c, kind, s, p.length > 2 ? p[2] : Color.WHITE);
        mask(c, s);
        return b;
    }

    /** Icône réelle d'une app, mise dans le même carré arrondi. */
    static Bitmap fromDrawable(Drawable d, int s) {
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        try {
            if (d instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable a = (AdaptiveIconDrawable) d;
                int o = s / 4;
                Drawable back = a.getBackground();
                Drawable front = a.getForeground();
                if (back != null) { back.setBounds(-o, -o, s + o, s + o); back.draw(c); }
                if (front != null) { front.setBounds(-o, -o, s + o, s + o); front.draw(c); }
            } else {
                c.drawColor(0xFFF2F2F7);
                int in = Math.round(s * 0.1f);
                d.setBounds(in, in, s - in, s - in);
                d.draw(c);
            }
        } catch (Exception e) {
            c.drawColor(0xFFE5E5EA);
        }
        mask(c, s);
        return b;
    }

    /** Dessin seul (sans fond), pour les boutons du centre de contrôle. */
    static Bitmap glyphBitmap(String kind, int s, int color) {
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        glyph(new Canvas(b), kind, s, color);
        return b;
    }

    private static void mask(Canvas c, int s) {
        Paint m = new Paint(Paint.ANTI_ALIAS_FLAG);
        m.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        float r = s * 0.2237f;
        c.drawRoundRect(new RectF(0, 0, s, s), r, r, m);
    }

    // ---------------------------------------------------------------- outils de dessin
    private static Paint f(int col) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(col);
        return p;
    }

    private static Paint st(int col, float w) {
        Paint p = f(col);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    private static void line(Canvas c, float s, float x1, float y1, float x2, float y2, Paint p) {
        c.drawLine(x1 * s, y1 * s, x2 * s, y2 * s, p);
    }

    private static void circle(Canvas c, float s, float x, float y, float r, Paint p) {
        c.drawCircle(x * s, y * s, r * s, p);
    }

    private static RectF rf(float s, float l, float t, float r, float b) {
        return new RectF(l * s, t * s, r * s, b * s);
    }

    private static void rrect(Canvas c, float s, float l, float t, float r, float b, float rad, Paint p) {
        c.drawRoundRect(rf(s, l, t, r, b), rad * s, rad * s, p);
    }

    private static Path poly(float s, float... xy) {
        Path p = new Path();
        p.moveTo(xy[0] * s, xy[1] * s);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i] * s, xy[i + 1] * s);
        p.close();
        return p;
    }

    private static void petals(Canvas c, float s, int n, int[] cols, int alpha, float len) {
        for (int i = 0; i < n; i++) {
            Paint p = f(cols[i % cols.length]);
            p.setAlpha(alpha);
            c.save();
            c.rotate(i * 360f / n, s / 2, s / 2);
            c.drawOval(rf(s, 0.41f, 0.5f - len, 0.59f, 0.5f), p);
            c.restore();
        }
    }

    // ---------------------------------------------------------------- les dessins
    static void glyph(Canvas c, String k, float s, int col) {
        switch (k) {
            case "phone": {
                Paint p = st(col, s * 0.12f);
                c.drawArc(rf(s, 0.27f, -0.13f, 1.13f, 0.73f), 90, 90, false, p);
                Paint e = st(col, s * 0.15f);
                line(c, s, 0.27f, 0.30f, 0.42f, 0.30f, e);
                line(c, s, 0.70f, 0.73f, 0.70f, 0.58f, e);
                break;
            }
            case "messages": {
                Paint p = f(col);
                c.drawOval(rf(s, 0.14f, 0.20f, 0.86f, 0.68f), p);
                c.drawPath(poly(s, 0.24f, 0.56f, 0.18f, 0.82f, 0.46f, 0.66f), p);
                break;
            }
            case "camera": {
                Paint p = f(col);
                rrect(c, s, 0.36f, 0.22f, 0.54f, 0.34f, 0.04f, p);
                rrect(c, s, 0.14f, 0.30f, 0.86f, 0.74f, 0.08f, p);
                boolean dark = col == 0xFF1C1C1E;
                circle(c, s, 0.5f, 0.52f, 0.16f, f(dark ? 0xFFDADADF : 0x66000000));
                circle(c, s, 0.5f, 0.52f, 0.10f, f(dark ? 0xFF1C1C1E : 0x99000000));
                break;
            }
            case "photos": {
                petals(c, s, 8, new int[]{0xFFFF9500, 0xFFFFCC00, 0xFF34C759, 0xFF30B0C7,
                        0xFF007AFF, 0xFF5856D6, 0xFFAF52DE, 0xFFFF2D55}, 190, 0.34f);
                break;
            }
            case "wallpaper": {
                petals(c, s, 6, new int[]{Color.WHITE}, 200, 0.30f);
                circle(c, s, 0.5f, 0.5f, 0.07f, f(Color.WHITE));
                break;
            }
            case "settings":
            case "general": {
                Paint g = f(col);
                for (int i = 0; i < 8; i++) {
                    c.save();
                    c.rotate(i * 45, s / 2, s / 2);
                    rrect(c, s, 0.435f, 0.15f, 0.565f, 0.32f, 0.03f, g);
                    c.restore();
                }
                circle(c, s, 0.5f, 0.5f, 0.27f, g);
                circle(c, s, 0.5f, 0.5f, 0.12f, f(pal(k)[1]));
                break;
            }
            case "clock": {
                circle(c, s, 0.5f, 0.5f, 0.38f, f(Color.WHITE));
                Paint t = st(0xFF1C1C1E, s * 0.022f);
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6;
                    float r1 = i % 3 == 0 ? 0.30f : 0.33f, r2 = 0.355f;
                    float sn = (float) Math.sin(a), cs = (float) Math.cos(a);
                    line(c, s, 0.5f + sn * r1, 0.5f - cs * r1, 0.5f + sn * r2, 0.5f - cs * r2, t);
                }
                Paint h = st(0xFF1C1C1E, s * 0.04f);
                line(c, s, 0.5f, 0.5f, 0.5f - 0.14f, 0.5f - 0.08f, h);
                line(c, s, 0.5f, 0.5f, 0.5f + 0.21f, 0.5f - 0.12f, h);
                circle(c, s, 0.5f, 0.5f, 0.03f, f(0xFFFF9F0A));
                break;
            }
            case "calculator": {
                for (int i = 0; i < 4; i++) {
                    for (int j = 0; j < 4; j++) {
                        int cc = i == 3 ? 0xFFFF9F0A : (j == 0 ? 0xFFA5A5A5 : 0xFF3A3A3C);
                        circle(c, s, 0.2f + 0.2f * i, 0.2f + 0.2f * j, 0.078f, f(cc));
                    }
                }
                break;
            }
            case "browser": {
                circle(c, s, 0.5f, 0.5f, 0.37f, f(0xFF0A84FF));
                c.save();
                c.rotate(45, s / 2, s / 2);
                c.drawPath(poly(s, 0.5f, 0.16f, 0.58f, 0.5f, 0.42f, 0.5f), f(0xFFFF3B30));
                c.drawPath(poly(s, 0.5f, 0.84f, 0.58f, 0.5f, 0.42f, 0.5f), f(0xFFF2F2F7));
                c.restore();
                circle(c, s, 0.5f, 0.5f, 0.03f, f(Color.WHITE));
                break;
            }
            case "notes": {
                c.drawRect(0, 0, s, s * 0.27f, f(0xFFFFCC00));
                Paint l = st(0xFFD1D1D6, s * 0.022f);
                for (int i = 0; i < 3; i++) line(c, s, 0.18f, 0.42f + 0.14f * i, 0.82f, 0.42f + 0.14f * i, l);
                break;
            }
            case "music": {
                Paint p = f(col);
                circle(c, s, 0.38f, 0.68f, 0.12f, p);
                Paint t = st(col, s * 0.06f);
                line(c, s, 0.49f, 0.66f, 0.49f, 0.24f, t);
                Path fl = new Path();
                fl.moveTo(0.49f * s, 0.24f * s);
                fl.cubicTo(0.55f * s, 0.30f * s, 0.72f * s, 0.30f * s, 0.72f * s, 0.50f * s);
                c.drawPath(fl, t);
                break;
            }
            case "weather": {
                circle(c, s, 0.40f, 0.38f, 0.17f, f(0xFFFFD60A));
                Paint w = f(Color.WHITE);
                circle(c, s, 0.38f, 0.64f, 0.14f, w);
                circle(c, s, 0.55f, 0.58f, 0.18f, w);
                circle(c, s, 0.70f, 0.67f, 0.11f, w);
                rrect(c, s, 0.30f, 0.62f, 0.78f, 0.78f, 0.06f, w);
                break;
            }
            case "files": {
                rrect(c, s, 0.18f, 0.25f, 0.46f, 0.38f, 0.03f, f(0xFF0A84FF));
                rrect(c, s, 0.18f, 0.32f, 0.82f, 0.74f, 0.05f, f(0xFF0A84FF));
                rrect(c, s, 0.18f, 0.40f, 0.82f, 0.74f, 0.05f, f(0xFF5AC8FA));
                break;
            }
            case "mail": {
                rrect(c, s, 0.16f, 0.28f, 0.84f, 0.72f, 0.06f, f(Color.WHITE));
                Path v = new Path();
                v.moveTo(0.17f * s, 0.33f * s);
                v.lineTo(0.5f * s, 0.55f * s);
                v.lineTo(0.83f * s, 0.33f * s);
                c.drawPath(v, st(0xFF0A66F0, s * 0.04f));
                break;
            }
            case "calendar": {
                Calendar cal = Calendar.getInstance();
                String dow = new SimpleDateFormat("EEE", Locale.FRENCH).format(cal.getTime())
                        .toUpperCase(Locale.FRENCH).replace(".", "");
                Paint t = f(0xFFFF3B30);
                t.setTextAlign(Paint.Align.CENTER);
                t.setTextSize(s * 0.15f);
                t.setFakeBoldText(true);
                c.drawText(dow, s / 2, s * 0.30f, t);
                Paint n = f(0xFF1C1C1E);
                n.setTextAlign(Paint.Align.CENTER);
                n.setTextSize(s * 0.52f);
                c.drawText(String.valueOf(cal.get(Calendar.DAY_OF_MONTH)), s / 2, s * 0.78f, n);
                break;
            }
            case "store": {
                Paint p = st(col, s * 0.075f);
                line(c, s, 0.5f, 0.25f, 0.30f, 0.75f, p);
                line(c, s, 0.5f, 0.25f, 0.70f, 0.75f, p);
                line(c, s, 0.34f, 0.62f, 0.66f, 0.62f, p);
                break;
            }
            // ---- dessins pour Réglages et centre de contrôle
            case "airplane": {
                Paint p = f(col);
                c.save();
                c.rotate(-45, s / 2, s / 2);
                rrect(c, s, 0.46f, 0.12f, 0.54f, 0.88f, 0.04f, p);
                c.drawPath(poly(s, 0.5f, 0.38f, 0.82f, 0.58f, 0.82f, 0.64f, 0.5f, 0.52f,
                        0.18f, 0.64f, 0.18f, 0.58f), p);
                c.drawPath(poly(s, 0.5f, 0.74f, 0.64f, 0.84f, 0.64f, 0.88f, 0.5f, 0.84f,
                        0.36f, 0.88f, 0.36f, 0.84f), p);
                c.restore();
                break;
            }
            case "wifi": {
                Paint p = st(col, s * 0.07f);
                float[] r = {0.44f, 0.30f, 0.16f};
                for (float rr : r) {
                    c.drawArc(rf(s, 0.5f - rr, 0.74f - rr, 0.5f + rr, 0.74f + rr), 225, 90, false, p);
                }
                circle(c, s, 0.5f, 0.74f, 0.055f, f(col));
                break;
            }
            case "bluetooth": {
                Path p = new Path();
                p.moveTo(0.34f * s, 0.34f * s);
                p.lineTo(0.66f * s, 0.64f * s);
                p.lineTo(0.5f * s, 0.78f * s);
                p.lineTo(0.5f * s, 0.22f * s);
                p.lineTo(0.66f * s, 0.36f * s);
                p.lineTo(0.34f * s, 0.66f * s);
                c.drawPath(p, st(col, s * 0.06f));
                break;
            }
            case "cellular": {
                Paint p = f(col);
                for (int i = 0; i < 4; i++) {
                    float x = 0.18f + 0.17f * i;
                    float h = 0.15f + 0.13f * i;
                    rrect(c, s, x, 0.78f - h, x + 0.11f, 0.78f, 0.03f, p);
                }
                break;
            }
            case "bell": {
                Paint p = f(col);
                rrect(c, s, 0.28f, 0.22f, 0.72f, 0.66f, 0.22f, p);
                rrect(c, s, 0.22f, 0.60f, 0.78f, 0.68f, 0.04f, p);
                circle(c, s, 0.5f, 0.79f, 0.06f, p);
                break;
            }
            case "sound": {
                c.drawPath(poly(s, 0.22f, 0.40f, 0.36f, 0.40f, 0.52f, 0.26f, 0.52f, 0.74f,
                        0.36f, 0.60f, 0.22f, 0.60f), f(col));
                Paint p = st(col, s * 0.05f);
                c.drawArc(rf(s, 0.52f - 0.16f, 0.5f - 0.16f, 0.52f + 0.16f, 0.5f + 0.16f), -50, 100, false, p);
                c.drawArc(rf(s, 0.52f - 0.27f, 0.5f - 0.27f, 0.52f + 0.27f, 0.5f + 0.27f), -50, 100, false, p);
                break;
            }
            case "moon": {
                Path a = new Path();
                a.addCircle(0.5f * s, 0.5f * s, 0.27f * s, Path.Direction.CW);
                Path b = new Path();
                b.addCircle(0.63f * s, 0.40f * s, 0.23f * s, Path.Direction.CW);
                a.op(b, Path.Op.DIFFERENCE);
                c.drawPath(a, f(col));
                break;
            }
            case "sliders": {
                Paint p = st(col, s * 0.05f);
                line(c, s, 0.2f, 0.32f, 0.8f, 0.32f, p);
                line(c, s, 0.2f, 0.68f, 0.8f, 0.68f, p);
                circle(c, s, 0.62f, 0.32f, 0.09f, f(col));
                circle(c, s, 0.38f, 0.68f, 0.09f, f(col));
                break;
            }
            case "sun": {
                circle(c, s, 0.5f, 0.5f, 0.15f, f(col));
                Paint p = st(col, s * 0.05f);
                for (int i = 0; i < 8; i++) {
                    c.save();
                    c.rotate(i * 45, s / 2, s / 2);
                    line(c, s, 0.5f, 0.16f, 0.5f, 0.25f, p);
                    c.restore();
                }
                break;
            }
            case "grid": {
                Paint p = f(col);
                for (int i = 0; i < 3; i++)
                    for (int j = 0; j < 3; j++)
                        rrect(c, s, 0.2f + 0.22f * i, 0.2f + 0.22f * j, 0.36f + 0.22f * i, 0.36f + 0.22f * j, 0.04f, p);
                break;
            }
            case "access": {
                Paint p = st(col, s * 0.05f);
                c.drawCircle(0.5f * s, 0.5f * s, 0.34f * s, p);
                circle(c, s, 0.5f, 0.33f, 0.06f, f(col));
                line(c, s, 0.28f, 0.45f, 0.72f, 0.45f, p);
                line(c, s, 0.5f, 0.45f, 0.5f, 0.58f, p);
                line(c, s, 0.5f, 0.58f, 0.38f, 0.74f, p);
                line(c, s, 0.5f, 0.58f, 0.62f, 0.74f, p);
                break;
            }
            case "battery": {
                Paint p = st(col, s * 0.045f);
                p.setStrokeCap(Paint.Cap.BUTT);
                c.drawRoundRect(rf(s, 0.18f, 0.34f, 0.78f, 0.66f), s * 0.06f, s * 0.06f, p);
                rrect(c, s, 0.80f, 0.44f, 0.85f, 0.56f, 0.01f, f(col));
                rrect(c, s, 0.23f, 0.39f, 0.52f, 0.61f, 0.03f, f(col));
                break;
            }
            case "lock": {
                Paint p = f(col);
                rrect(c, s, 0.28f, 0.46f, 0.72f, 0.77f, 0.06f, p);
                c.drawArc(rf(s, 0.36f, 0.20f, 0.64f, 0.56f), 180, 180, false, st(col, s * 0.06f));
                break;
            }
            case "storage": {
                Paint p = f(col);
                rrect(c, s, 0.2f, 0.22f, 0.8f, 0.38f, 0.05f, p);
                rrect(c, s, 0.2f, 0.42f, 0.8f, 0.58f, 0.05f, p);
                rrect(c, s, 0.2f, 0.62f, 0.8f, 0.78f, 0.05f, p);
                break;
            }
            case "info": {
                c.drawCircle(0.5f * s, 0.5f * s, 0.34f * s, st(col, s * 0.05f));
                circle(c, s, 0.5f, 0.35f, 0.045f, f(col));
                line(c, s, 0.5f, 0.47f, 0.5f, 0.68f, st(col, s * 0.06f));
                break;
            }
            case "flash": {
                Paint p = f(col);
                rrect(c, s, 0.41f, 0.32f, 0.59f, 0.86f, 0.05f, p);
                c.drawPath(poly(s, 0.34f, 0.12f, 0.66f, 0.12f, 0.59f, 0.32f, 0.41f, 0.32f), p);
                break;
            }
            case "rotate": {
                c.drawArc(rf(s, 0.24f, 0.24f, 0.76f, 0.76f), -60, 270, false, st(col, s * 0.05f));
                c.drawPath(poly(s, 0.64f, 0.15f, 0.64f, 0.34f, 0.46f, 0.25f), f(col));
                rrect(c, s, 0.43f, 0.47f, 0.57f, 0.60f, 0.02f, f(col));
                c.drawArc(rf(s, 0.45f, 0.38f, 0.55f, 0.52f), 180, 180, false, st(col, s * 0.025f));
                break;
            }
            case "timer": {
                c.drawCircle(0.5f * s, 0.56f * s, 0.28f * s, st(col, s * 0.05f));
                line(c, s, 0.42f, 0.16f, 0.58f, 0.16f, st(col, s * 0.05f));
                line(c, s, 0.5f, 0.56f, 0.5f, 0.40f, st(col, s * 0.05f));
                break;
            }
            case "calc": {
                c.drawRoundRect(rf(s, 0.26f, 0.16f, 0.74f, 0.84f), s * 0.06f, s * 0.06f, st(col, s * 0.045f));
                rrect(c, s, 0.34f, 0.25f, 0.66f, 0.38f, 0.02f, f(col));
                Paint p = f(col);
                for (int i = 0; i < 3; i++)
                    for (int j = 0; j < 3; j++)
                        circle(c, s, 0.36f + 0.14f * i, 0.50f + 0.12f * j, 0.035f, p);
                break;
            }
            case "search": {
                c.drawCircle(0.44f * s, 0.44f * s, 0.2f * s, st(col, s * 0.09f));
                line(c, s, 0.59f, 0.59f, 0.80f, 0.80f, st(col, s * 0.11f));
                break;
            }
            default:
                break;
        }
    }
}
