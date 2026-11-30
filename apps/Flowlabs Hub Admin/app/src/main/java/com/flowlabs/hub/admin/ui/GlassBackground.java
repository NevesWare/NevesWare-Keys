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

/** Fundo grafite com brilho suave (estilo FlowLabs Studio). Nas cores de destaque, ganha bolhas coloridas. */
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
            anim.setDuration(Math.max(10000, Theme.dur(32000)));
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
        base.setShader(new LinearGradient(0, 0, w * 0.6f, h, Theme.bg2, Theme.bg, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, base);
        float m = Math.max(w, h);
        // brilho principal (canto superior esquerdo), como nas telas do FlowLabs Studio
        drawBlob(c, w * (0.15f + 0.05f * (float) Math.sin(t)), h * (0.12f + 0.03f * (float) Math.cos(t)), m * 0.55f,
                Theme.alpha(Theme.glow, Theme.dark ? 0.55f : 0.9f));
        // brilho secundário à direita
        drawBlob(c, w * (0.95f + 0.04f * (float) Math.cos(t * 1.2)), h * (0.55f + 0.05f * (float) Math.sin(t)), m * 0.40f,
                Theme.alpha(Theme.glow, Theme.dark ? 0.22f : 0.5f));
        if (!Theme.mono) {
            drawBlob(c, w * (0.2f + 0.1f * (float) Math.sin(t * 0.8)), h * (0.9f + 0.04f * (float) Math.cos(t)), m * 0.45f,
                    Theme.alpha(Theme.accent, Theme.dark ? 0.22f : 0.18f));
            drawBlob(c, w * (0.85f + 0.06f * (float) Math.sin(t)), h * (0.15f), m * 0.35f,
                    Theme.alpha(Theme.accent2, Theme.dark ? 0.16f : 0.14f));
        }
    }

    private void drawBlob(Canvas c, float x, float y, float r, int color) {
        blob.setShader(new RadialGradient(x, y, r, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, blob);
    }
}
