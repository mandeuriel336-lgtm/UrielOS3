package app.urielos;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

/** Petites vues maison, légères. */

/** Grille d'icônes d'une page de l'écran d'accueil. */
class IconGrid extends ViewGroup {
    private final int cols, rows;

    IconGrid(Context c, int cols, int rows) {
        super(c);
        this.cols = cols;
        this.rows = rows;
    }

    @Override protected void onMeasure(int wms, int hms) {
        int w = MeasureSpec.getSize(wms), h = MeasureSpec.getSize(hms);
        setMeasuredDimension(w, h);
        int cw = w / cols, ch = h / rows;
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(ch, MeasureSpec.EXACTLY));
        }
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int cw = (r - l) / cols, ch = (b - t) / rows;
        for (int i = 0; i < getChildCount(); i++) {
            int x = (i % cols) * cw, y = (i / cols) * ch;
            getChildAt(i).layout(x, y, x + cw, y + ch);
        }
    }
}

/** Les petits points sous l'écran d'accueil. */
class Dots extends View {
    private int n = 1, cur = 0;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Dots(Context c) { super(c); }

    void set(int n, int cur) {
        this.n = Math.max(1, n);
        this.cur = cur;
        setVisibility(this.n > 1 ? VISIBLE : GONE);
        requestLayout();
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(n * Ui.dp(14), Ui.dp(14));
    }

    @Override protected void onDraw(Canvas c) {
        for (int i = 0; i < n; i++) {
            p.setColor(i == cur ? 0xFFFFFFFF : 0x66FFFFFF);
            c.drawCircle(Ui.dp(7) + i * Ui.dp(14), getHeight() / 2f, Ui.dp(3.2f), p);
        }
    }
}

/** Interrupteur vert style iOS. */
class IosSwitch extends View {
    interface Cb { void on(boolean v); }

    private boolean on;
    private float pos;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    Cb cb;

    IosSwitch(Context c, boolean on) {
        super(c);
        this.on = on;
        this.pos = on ? 1f : 0f;
        setOnClickListener(v -> toggle());
    }

    boolean isOn() { return on; }

    void toggle() {
        on = !on;
        ValueAnimator a = ValueAnimator.ofFloat(pos, on ? 1f : 0f);
        a.setDuration(150);
        a.addUpdateListener(x -> { pos = (float) x.getAnimatedValue(); invalidate(); });
        a.start();
        if (cb != null) cb.on(on);
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(Ui.dp(51), Ui.dp(31));
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        int off = Ui.dark ? 0xFF39393D : 0xFFE5E5EA;
        p.setColor((Integer) new ArgbEvaluator().evaluate(pos, off, 0xFF34C759));
        r.set(0, 0, w, h);
        c.drawRoundRect(r, h / 2, h / 2, p);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(h / 2 + pos * (w - h), h / 2, h / 2 - Ui.dp(2), p);
    }
}

/** Bouton rond ou arrondi du centre de contrôle. */
class Tile extends View {
    private final String kind;
    private final int onColor;
    private final boolean circle;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Bitmap[] cache = new Bitmap[2];
    private boolean on;
    String label;

    Tile(Context c, String kind, int onColor, boolean circle, Runnable click) {
        super(c);
        this.kind = kind;
        this.onColor = onColor;
        this.circle = circle;
        if (click != null) setOnClickListener(v -> click.run());
    }

    void set(boolean on) {
        if (this.on != on) { this.on = on; invalidate(); }
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float rad = circle ? Math.min(w, h) / 2f : Ui.dp(24);
        p.setColor(on ? onColor : 0x40FFFFFF);
        r.set(0, 0, w, h);
        c.drawRoundRect(r, rad, rad, p);
        int g = Math.round(label != null ? h * 0.5f : Math.min(w, h) * 0.52f);
        int gc = (on && onColor == 0xFFFFFFFF) ? 0xFF1C1C1E : 0xFFFFFFFF;
        int idx = gc == 0xFFFFFFFF ? 0 : 1;
        if (cache[idx] == null || cache[idx].getWidth() != g) {
            cache[idx] = Icons.glyphBitmap(kind, g, gc);
        }
        float gx = label != null ? h * 0.28f : (w - g) / 2f;
        c.drawBitmap(cache[idx], gx, (h - g) / 2f, null);
        if (label != null) {
            Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
            t.setColor(0xFFFFFFFF);
            t.setTextSize(Ui.dp(15));
            t.setFakeBoldText(true);
            c.drawText(label, gx + g + Ui.dp(10), h / 2f + Ui.dp(5), t);
        }
    }
}

/** Curseur vertical (luminosité, volume). */
class VSlider extends View {
    interface Cb { void on(float v); }

    private final String kind;
    private final Cb cb;
    private float v;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path clip = new Path();
    private Bitmap light, dark;

    VSlider(Context c, String kind, Cb cb) {
        super(c);
        this.kind = kind;
        this.cb = cb;
    }

    void setV(float nv) {
        v = Math.max(0f, Math.min(1f, nv));
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), rad = Ui.dp(26);
        r.set(0, 0, w, h);
        p.setColor(0x40FFFFFF);
        c.drawRoundRect(r, rad, rad, p);
        clip.reset();
        clip.addRoundRect(r, rad, rad, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        p.setColor(0xFFFFFFFF);
        c.drawRect(0, h * (1f - v), w, h, p);
        c.restore();
        int g = Math.round(w * 0.42f);
        if (light == null || light.getWidth() != g) {
            light = Icons.glyphBitmap(kind, g, 0xFFFFFFFF);
            dark = Icons.glyphBitmap(kind, g, 0xFF6E6E73);
        }
        c.drawBitmap(v > 0.14f ? dark : light, (w - g) / 2f, h - g - Ui.dp(16), null);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        setV(1f - e.getY() / Math.max(1f, getHeight()));
        if (cb != null) cb.on(v);
        return true;
    }
}
