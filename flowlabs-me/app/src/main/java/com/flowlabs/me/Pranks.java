package com.flowlabs.me;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import java.util.Random;

/**
 * Pegadinhas inofensivas. Nada é apagado ou alterado de verdade:
 * são só camadas desenhadas por cima da tela que somem sozinhas (ou com um toque).
 */
public class Pranks {

    public static final String[] KINDS = {"apagao", "glitch", "fuga", "tontura", "susto", "imitar"};

    public interface Host {
        FaceView face();
        void moveRobot(int x, int y);
        int[] robotPos();
        void say(String text, FaceView.Mood mood);
        void sayPitched(String text, float pitch);
        String lastHeard();
    }

    private final Context ctx;
    private final WindowManager wm;
    private final Host host;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private View cover;

    public Pranks(Context c, Host h) {
        ctx = c;
        wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        host = h;
    }

    public static String randomKind() {
        return KINDS[new Random().nextInt(KINDS.length)];
    }

    public static String label(String kind) {
        if ("apagao".equals(kind)) return "Apagão";
        if ("glitch".equals(kind)) return "Tela bugada";
        if ("fuga".equals(kind)) return "Fuga";
        if ("tontura".equals(kind)) return "Tontura";
        if ("susto".equals(kind)) return "Susto";
        return "Imitação";
    }

    public void run(String kind, final Persona persona) {
        if ("apagao".equals(kind)) blackout(persona);
        else if ("glitch".equals(kind)) glitch(persona);
        else if ("fuga".equals(kind)) runAway();
        else if ("tontura".equals(kind)) dizzy();
        else if ("susto".equals(kind)) scare();
        else imitate();
    }

    private WindowManager.LayoutParams fullscreen(boolean touchable) {
        int flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        if (!touchable) flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        return lp;
    }

    private void removeCover() {
        if (cover != null) {
            try { wm.removeView(cover); } catch (Exception ignored) {}
            cover = null;
        }
    }

    /** "Apaga" a tela por alguns segundos e depois acende de novo. Um toque cancela. */
    private void blackout(final Persona persona) {
        removeCover();
        final View v = new View(ctx);
        v.setBackgroundColor(Color.BLACK);
        v.setAlpha(0f);
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) endBlackout(v, persona);
                return true;
            }
        });
        cover = v;
        try { wm.addView(v, fullscreen(true)); } catch (Exception e) { cover = null; return; }
        v.animate().alpha(1f).setDuration(350).start();
        main.postDelayed(new Runnable() {
            @Override
            public void run() { endBlackout(v, persona); }
        }, 3800);
    }

    private void endBlackout(final View v, final Persona persona) {
        if (cover != v) return;
        cover = null;
        v.animate().alpha(0f).setDuration(600).withEndAction(new Runnable() {
            @Override
            public void run() {
                try { wm.removeView(v); } catch (Exception ignored) {}
            }
        }).start();
        host.face().flash(FaceView.Mood.SMUG, 2.5f);
        host.say(persona.prankAfter(), FaceView.Mood.HAPPY);
    }

    /** Faixas coloridas piscando, como se a tela tivesse bugado. */
    private void glitch(final Persona persona) {
        removeCover();
        final long start = System.currentTimeMillis();
        final View v = new View(ctx) {
            final Paint p = new Paint();
            @Override
            protected void onDraw(Canvas c) {
                long t = System.currentTimeMillis() - start;
                if (t > 1800) return;
                int h = getHeight(), w = getWidth();
                for (int i = 0; i < 9; i++) {
                    int y = rnd.nextInt(Math.max(1, h));
                    int bh = 8 + rnd.nextInt(60);
                    int col = rnd.nextInt(3) == 0 ? 0x66FF2D55 : (rnd.nextBoolean() ? 0x5500E5FF : 0x44FFFFFF);
                    p.setColor(col);
                    int off = rnd.nextInt(80) - 40;
                    c.drawRect(off, y, w + off, y + bh, p);
                }
                if (rnd.nextInt(5) == 0) c.drawColor(0x22000000);
                postInvalidateDelayed(45);
            }
        };
        cover = v;
        try { wm.addView(v, fullscreen(false)); } catch (Exception e) { cover = null; return; }
        host.face().shake();
        vibrate(new long[]{0, 40, 60, 40, 60, 90});
        main.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (cover == v) removeCover();
                host.say(persona.prankAfter(), FaceView.Mood.SMUG);
            }
        }, 1900);
    }

    /** O robô sai correndo pela tela. */
    private void runAway() {
        final int[] start = host.robotPos();
        final int w = ctx.getResources().getDisplayMetrics().widthPixels;
        final int h = ctx.getResources().getDisplayMetrics().heightPixels;
        host.say(Text.pick("Me pega se for capaz!", "Fuiii!", "Tchau, tchau!"), FaceView.Mood.SMUG);
        final int hops = 6;
        for (int i = 1; i <= hops; i++) {
            final int k = i;
            main.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (k == hops) host.moveRobot(start[0], start[1]);
                    else host.moveRobot(rnd.nextInt(Math.max(1, w - 200)), 150 + rnd.nextInt(Math.max(1, h - 450)));
                    host.face().onDrag(rnd.nextInt(3000) - 1500, rnd.nextInt(3000) - 1500);
                }
            }, i * 380L);
        }
    }

    private void dizzy() {
        host.face().spin(3);
        main.postDelayed(new Runnable() {
            @Override
            public void run() { host.say(Text.pick("Uooou, tô tonto!", "Rodei demais... o mundo tá girando."), FaceView.Mood.SURPRISED); }
        }, 1200);
    }

    private void scare() {
        host.face().flash(FaceView.Mood.SURPRISED, 1.2f);
        vibrate(new long[]{0, 220});
        host.sayPitched("BU!", 0.6f);
        main.postDelayed(new Runnable() {
            @Override
            public void run() { host.say(Text.pick("Assustou? Hehe.", "Kkkk, sua cara!"), FaceView.Mood.SMUG); }
        }, 1300);
    }

    /** Repete o que você disse por último com vozinha fina. */
    private void imitate() {
        String last = host.lastHeard();
        if (last == null || last.length() == 0) last = "Eu sou o criador e sei de tudo";
        host.face().flash(FaceView.Mood.SMUG, 3f);
        host.sayPitched(last + "... nhé nhé nhé!", 2.0f);
    }

    private void vibrate(long[] pattern) {
        Vibrator vb = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
        if (vb == null) return;
        try {
            vb.vibrate(VibrationEffect.createWaveform(pattern, -1));
        } catch (Exception ignored) {}
    }

    public void release() {
        removeCover();
    }
}
