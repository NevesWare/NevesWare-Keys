package com.flowlabs.hub.admin.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

import com.flowlabs.hub.admin.core.Prefs;

/** Fundo com "bolhas" de cor suaves que se movem devagar — dá a sensação de vidro sobre luz. */
public class GlassBackground extends View {
    private final Paint base = new Paint();
    private final Paint blob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float t;
    private ValueAnimator anim;

    public GlassBackground(Context c) { super(c); }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (Prefs.animations() && Prefs.animatedBackground()) {
            anim = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
            anim.setDuration(Math.max(8000, Theme.dur(26000)));
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator a) { t = (float) a.getAnimatedValue(); invalidate(); }
            });
            anim.start();
        }
    }

    @Override protected void onDetachedFromWindow() {
        if (anim != null) anim.cancel();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        base.setShader(new LinearGradient(0, 0, w, h, Theme.bg, Theme.bg2, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, base);
        float m = Math.max(w, h);
        float a = Theme.dark ? 0.38f : 0.30f;
        drawBlob(c, w * (0.18f + 0.10f * (float) Math.sin(t)), h * (0.16f + 0.06f * (float) Math.cos(t)), m * 0.55f, Theme.alpha(Theme.accent, a));
        drawBlob(c, w * (0.88f + 0.08f * (float) Math.cos(t * 1.3)), h * (0.45f + 0.10f * (float) Math.sin(t)), m * 0.50f, Theme.alpha(Theme.accent2, a * 0.85f));
        drawBlob(c, w * (0.35f + 0.12f * (float) Math.sin(t * 0.7 + 1)), h * (0.95f + 0.05f * (float) Math.cos(t * 1.1)), m * 0.48f, Theme.alpha(Theme.shiftHue(Theme.accent, -50), a * 0.7f));
    }

    private void drawBlob(Canvas c, float x, float y, float r, int color) {
        blob.setShader(new RadialGradient(x, y, r, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, blob);
    }
}
