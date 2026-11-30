package com.flowlabs.hub.admin.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Interruptor animado no estilo iOS/glass. */
public class Toggle extends View {
    private boolean on;
    private float pos;
    private UI.OnBool listener;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    public Toggle(Context c, boolean checked) {
        super(c);
        on = checked;
        pos = checked ? 1f : 0f;
        setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggle(); }
        });
    }

    public void setListener(UI.OnBool l) { listener = l; }
    public boolean isOn() { return on; }

    public void toggle() {
        on = !on;
        long d = Theme.dur(180);
        if (d == 0) { pos = on ? 1f : 0f; invalidate(); }
        else {
            ValueAnimator a = ValueAnimator.ofFloat(pos, on ? 1f : 0f);
            a.setDuration(d);
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator x) { pos = (float) x.getAnimatedValue(); invalidate(); }
            });
            a.start();
        }
        if (listener != null) listener.on(on);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), rad = h / 2f;
        r.set(0, 0, w, h);
        p.setColor(blend(Theme.stroke | 0x22000000, Theme.accent, pos));
        c.drawRoundRect(r, rad, rad, p);
        float m = h * 0.12f;
        float cx = rad + (w - 2 * rad) * pos;
        p.setColor(0xFFFFFFFF);
        c.drawCircle(cx, h / 2f, rad - m, p);
    }

    private static int blend(int a, int b, float t) {
        int aa = (a >>> 24), ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = (b >>> 24), br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }
}
