package com.flowlabs.hub.admin.ui;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Random;

/** Efeitos visuais: aviso flutuante, animação de sucesso, esqueleto de carregamento e contador. */
public final class Fx {
    private Fx() {}

    // ------------------------------------------------------------ aviso flutuante (snackbar de vidro)

    private static View current;

    public static void snack(Activity a, String msg, boolean ok) {
        final ViewGroup root = (ViewGroup) a.findViewById(android.R.id.content);
        if (root == null) return;
        if (current != null && current.getParent() instanceof ViewGroup) ((ViewGroup) current.getParent()).removeView(current);
        final LinearLayout bar = UI.hbox(a);
        GradientDrawable g = UI.solid(a, Theme.dark ? 0xF0202024 : 0xF7FFFFFF, 99);
        g.setStroke(Math.max(1, UI.dp(a, 1)), Theme.stroke);
        bar.setBackground(g);
        bar.setElevation(UI.dp(a, 12));
        bar.setPadding(UI.dp(a, 14), UI.dp(a, 10), UI.dp(a, 18), UI.dp(a, 10));
        bar.addView(UI.icon(a, ok ? "check" : "info", ok ? Theme.success : Theme.warn, 18));
        TextView t = UI.text(a, msg, 14, Theme.text, true);
        t.setPadding(UI.dp(a, 10), 0, 0, 0);
        t.setMaxLines(2);
        bar.addView(t);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = UI.dp(a, 14);
        lp.leftMargin = lp.rightMargin = UI.dp(a, 20);
        root.addView(bar, lp);
        current = bar;
        bar.setAlpha(0f);
        bar.setTranslationY(-UI.dp(a, 30));
        bar.animate().alpha(1f).translationY(0).setDuration(Math.max(1, Theme.dur(260))).setInterpolator(new DecelerateInterpolator(2f)).start();
        bar.postDelayed(new Runnable() {
            @Override public void run() {
                bar.animate().alpha(0f).translationY(-UI.dp(bar.getContext(), 24)).setDuration(Math.max(1, Theme.dur(220))).withEndAction(new Runnable() {
                    @Override public void run() { if (bar.getParent() == root) root.removeView(bar); }
                }).start();
            }
        }, 2300);
    }

    // ------------------------------------------------------------ sucesso animado

    /** Diálogo de sucesso com círculo, check desenhando e confete. */
    public static void success(Activity a, String title, String msg) {
        LinearLayout box = UI.center(a);
        SuccessView sv = new SuccessView(a);
        box.addView(sv, UI.lp(UI.dp(a, 150), UI.dp(a, 120)));
        UI.dialog(a, title, msg, box, "Show!", null, null, false);
    }

    static class SuccessView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path check = new Path(), seg = new Path();
        private final RectF r = new RectF();
        private float t;
        private final float[] ang = new float[18], spd = new float[18];
        private final int[] col = new int[18];

        SuccessView(Context c) {
            super(c);
            Random rnd = new Random();
            int[] palette = {Theme.success, Theme.warn, Theme.info, 0xFFF472B6, Theme.text, 0xFF7C5CFF};
            for (int i = 0; i < ang.length; i++) {
                ang[i] = (float) (Math.PI * 2 * i / ang.length + rnd.nextFloat() * 0.3);
                spd[i] = 0.7f + rnd.nextFloat() * 0.5f;
                col[i] = palette[i % palette.length];
            }
            ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
            va.setDuration(Theme.dur(1100) == 0 ? 1 : Theme.dur(1100));
            va.setInterpolator(new DecelerateInterpolator(1.4f));
            va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator x) { t = (float) x.getAnimatedValue(); invalidate(); }
            });
            va.start();
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f, rad = Math.min(w, h) * 0.32f;
            // confete
            float ct = Math.max(0f, (t - 0.35f) / 0.65f);
            if (ct > 0) {
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < ang.length; i++) {
                    float d = rad * (1.1f + ct * 1.3f * spd[i]);
                    p.setColor(Theme.alpha(col[i], 1f - ct));
                    c.drawCircle(cx + (float) Math.cos(ang[i]) * d, cy + (float) Math.sin(ang[i]) * d, UI.dp(getContext(), 3.2f) * (1f - ct * 0.5f), p);
                }
            }
            // círculo
            p.setStyle(Paint.Style.FILL);
            p.setColor(Theme.alpha(Theme.success, 0.14f * Math.min(1f, t * 2)));
            c.drawCircle(cx, cy, rad, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(rad * 0.12f);
            p.setColor(Theme.success);
            r.set(cx - rad, cy - rad, cx + rad, cy + rad);
            c.drawArc(r, -90, 360 * Math.min(1f, t * 1.7f), false, p);
            // check
            float ck = Math.max(0f, Math.min(1f, (t - 0.3f) / 0.4f));
            if (ck > 0) {
                check.reset();
                check.moveTo(cx - rad * 0.42f, cy + rad * 0.02f);
                check.lineTo(cx - rad * 0.1f, cy + rad * 0.34f);
                check.lineTo(cx + rad * 0.46f, cy - rad * 0.3f);
                PathMeasure pm = new PathMeasure(check, false);
                seg.reset();
                pm.getSegment(0, pm.getLength() * ck, seg, true);
                c.drawPath(seg, p);
            }
        }
    }

    // ------------------------------------------------------------ esqueleto de carregamento

    /** Blocos de vidro pulsando enquanto os dados chegam. */
    public static View skeleton(Context c, int blocks, float heightDp, int cols) {
        java.util.List<View> list = new java.util.ArrayList<View>();
        for (int i = 0; i < blocks; i++) {
            Pulse v = new Pulse(c, i);
            v.setBackground(UI.glass(c, 24, false));
            v.setMinimumHeight(UI.dp(c, heightDp));
            list.add(v);
        }
        return UI.grid(c, list, cols, 10);
    }

    static class Pulse extends View {
        private ValueAnimator va;
        private final int idx;

        Pulse(Context c, int idx) { super(c); this.idx = idx; }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (!com.flowlabs.hub.admin.core.Prefs.animations()) { setAlpha(0.6f); return; }
            va = ValueAnimator.ofFloat(0.35f, 0.9f);
            va.setDuration(850);
            va.setStartDelay(idx * 90L);
            va.setRepeatMode(ValueAnimator.REVERSE);
            va.setRepeatCount(ValueAnimator.INFINITE);
            va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator x) { setAlpha((float) x.getAnimatedValue()); }
            });
            va.start();
        }

        @Override protected void onDetachedFromWindow() {
            if (va != null) va.cancel();
            super.onDetachedFromWindow();
        }
    }

    // ------------------------------------------------------------ contador animado

    public static void countUp(final TextView t, final long to) {
        long d = Theme.dur(800);
        if (d == 0 || to <= 0) { t.setText(UI.coins(to)); return; }
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(d);
        va.setInterpolator(new DecelerateInterpolator(2f));
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator x) {
                t.setText(UI.coins(Math.round(to * (float) x.getAnimatedValue())));
            }
        });
        va.start();
    }
}
