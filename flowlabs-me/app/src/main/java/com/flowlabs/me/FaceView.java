package com.flowlabs.me;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/**
 * O rosto do robô: só a silhueta brilhante dos olhos e da boca, sem cabeça.
 * Desenhado a cada quadro, com física de mola no olhar, piscadas naturais, respiração
 * e expressões que se misturam suavemente.
 */
public class FaceView extends View {

    public enum Mood { NEUTRAL, HAPPY, LISTENING, THINKING, SAD, SURPRISED, SLEEPING, ANGRY, LOVE, SMUG, BORED }

    public static final String[] EYE_NAMES = {"Clássico", "Redondo", "Visor", "Anime", "Pixel", "Contorno", "Jarvis"};
    public static final String[] MOUTH_NAMES = {"Linha", "Sorrisão", "Gatinho", "Digital", "Onda", "Sem boca"};
    public static final String[] HEAD_NAMES = {"Nada", "Cartola", "Boné", "Coroa", "Fone", "Chifres", "Auréola", "Chapéu de festa"};
    public static final String[] FACE_NAMES = {"Nada", "Óculos", "Óculos escuros", "Monóculo", "Bigode", "Bochechas"};
    public static final String[] NECK_NAMES = {"Nada", "Gravata-borboleta", "Gravata"};

    // ---------------- configuração ----------------
    public int eyeStyle = 0;
    public int mouthStyle = 0;
    public int baseColor = 0xFF5CE1FF;
    public boolean moodColors = true;
    public float glowSetting = 0.8f;
    public int cosHead = 0, cosFace = 0, cosNeck = 0;
    public boolean autoSleep = true;

    public void applyConfig(Store s) {
        eyeStyle = s.eyeStyle();
        mouthStyle = s.mouthStyle();
        baseColor = s.robotColor();
        moodColors = s.moodColors();
        glowSetting = s.glow() / 100f;
        cosHead = s.cosHead();
        cosFace = s.cosFace();
        cosNeck = s.cosNeck();
    }

    // ---------------- estado ----------------
    private Mood mood = Mood.NEUTRAL;
    private Mood flashMood = null;
    private float flashUntil = 0f;
    private boolean dozing = false;
    private boolean talking = false;
    private float audioLevel = 0f;

    private float time = 0f;
    private long lastNs = 0L;
    private float lastActivity = 0f;

    private static final int EW = 0, EH = 1, OPEN = 2, HAPPY = 3, MW = 4, MC = 5, MO = 6, TILT = 7,
            LID = 8, HEART = 9, SKEW = 10, CR = 11, CG = 12, CB = 13, GLOW = 14, N = 15;
    private final float[] pose = new float[N];
    private final float[] target = new float[N];

    private float gx, gy, gvx, gvy, tgx, tgy, nextGazeAt = 0.5f;
    private float blink = 0f, blinkT = -1f, nextBlinkAt = 1.5f;
    private boolean doubleBlink = false;
    private float scale = 1f, scaleVel = 0f;
    private float rot = 0f, rotVel = 0f, rotTarget = 0f;
    private float dragVX, dragVY, lastDragAt = -10f;
    private float talk = 0f, talkTarget = 0f, nextSyllable = 0f, level = 0f;
    private final float[] bars = new float[7];
    private final float[] barTargets = new float[7];
    private final Random rnd = new Random();

    // ---------------- pintura ----------------
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path clip = new Path();
    private final Path cut = new Path();
    private final RectF rect = new RectF();

    public FaceView(Context c) {
        this(c, null);
    }

    public FaceView(Context c, AttributeSet a) {
        super(c, a);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeCap(Paint.Cap.ROUND);
        glow.setStrokeJoin(Paint.Join.ROUND);
        shadow.setStyle(Paint.Style.STROKE);
        shadow.setStrokeCap(Paint.Cap.ROUND);
        shadow.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
        poseFor(Mood.NEUTRAL, pose);
    }

    // ---------------- API ----------------

    public Mood getMood() { return mood; }

    public void setMood(Mood m) {
        if (m != mood) {
            mood = m;
            scaleVel += 1.2f;
        }
        flashMood = null;
        if (m != Mood.SLEEPING) wakeUp();
    }

    public void flash(Mood m, float seconds) {
        flashMood = m;
        flashUntil = time + seconds;
        scaleVel += 1.5f;
        lastActivity = time;
    }

    public void setTalking(boolean t) {
        talking = t;
        if (t) wakeUp();
    }

    public void setAudioLevel(float l) { audioLevel = l; }

    public void boop() {
        wakeUp();
        scaleVel += 5f;
        flash(Mood.HAPPY, 1.3f);
    }

    /** Dá uma ou mais voltas (tontura / pegadinha). */
    public void spin(int turns) {
        rotTarget += 360f * turns;
    }

    public void shake() {
        rotVel += (rnd.nextBoolean() ? 1 : -1) * 260f;
    }

    public boolean isAsleep() { return dozing || mood == Mood.SLEEPING; }

    public void wakeUp() {
        if (dozing) {
            dozing = false;
            flash(Mood.SURPRISED, 0.6f);
        }
        lastActivity = time;
    }

    public void sleep() {
        dozing = true;
        flashMood = null;
    }

    public void onDrag(float vx, float vy) {
        dragVX = vx;
        dragVY = vy;
        lastDragAt = time;
        wakeUp();
    }

    public Mood current() {
        if (flashMood != null && time < flashUntil) return flashMood;
        if (dozing) return Mood.SLEEPING;
        return mood;
    }

    // ---------------- poses ----------------

    private static void set(float[] p, float ew, float eh, float open, float happy, float mw, float mc, float mo,
                            float tilt, float lid, float heart, float skew, float glow) {
        p[EW] = ew; p[EH] = eh; p[OPEN] = open; p[HAPPY] = happy; p[MW] = mw; p[MC] = mc; p[MO] = mo;
        p[TILT] = tilt; p[LID] = lid; p[HEART] = heart; p[SKEW] = skew; p[GLOW] = glow;
    }

    private void poseFor(Mood m, float[] p) {
        int color = baseColor;
        switch (m) {
            case HAPPY: set(p, .32f, .40f, 1f, 1f, .30f, .9f, .18f, 0f, 0f, 0f, 0f, .95f); break;
            case LISTENING: set(p, .34f, .48f, 1f, 0f, .14f, .15f, .05f, 0f, 0f, 0f, 0f, 1f); break;
            case THINKING: set(p, .28f, .30f, .85f, .1f, .12f, -.15f, 0f, 0f, .15f, 0f, .4f, .7f); break;
            case SAD: set(p, .27f, .32f, .8f, 0f, .20f, -.7f, 0f, 1f, 0f, 0f, 0f, .45f);
                if (moodColors) color = 0xFF5C8DFF; break;
            case SURPRISED: set(p, .36f, .52f, 1f, 0f, .12f, 0f, .75f, 0f, 0f, 0f, 0f, 1f);
                if (moodColors) color = 0xFFFFE08A; break;
            case SLEEPING: set(p, .32f, .42f, 0f, 0f, .12f, .1f, 0f, 0f, 0f, 0f, 0f, .3f);
                color = dim(baseColor, 0.6f); break;
            case ANGRY: set(p, .32f, .34f, 1f, 0f, .22f, -.5f, .1f, -1f, .3f, 0f, 0f, 1f);
                if (moodColors) color = 0xFFFF4D4D; break;
            case LOVE: set(p, .34f, .44f, 1f, 0f, .26f, .8f, .15f, 0f, 0f, 1f, 0f, 1f);
                if (moodColors) color = 0xFFFF6FB5; break;
            case SMUG: set(p, .31f, .40f, 1f, .35f, .22f, .5f, 0f, 0f, .45f, 0f, .7f, .8f); break;
            case BORED: set(p, .30f, .40f, 1f, 0f, .18f, 0f, 0f, 0f, .5f, 0f, 0f, .5f); break;
            default: set(p, .30f, .42f, 1f, 0f, .20f, .35f, 0f, 0f, 0f, 0f, 0f, .7f); break;
        }
        p[CR] = (color >> 16) & 0xFF;
        p[CG] = (color >> 8) & 0xFF;
        p[CB] = color & 0xFF;
    }

    private static int dim(int c, float f) {
        int r = (int) (((c >> 16) & 0xFF) * f), g = (int) (((c >> 8) & 0xFF) * f), b = (int) ((c & 0xFF) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    // ---------------- loop ----------------

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        lastNs = 0L;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = lastNs == 0L ? 1f / 60f : Math.max(0f, Math.min(0.05f, (now - lastNs) / 1e9f));
        lastNs = now;
        update(dt);
        render(canvas);
        if (current() == Mood.SLEEPING && flashMood == null) postInvalidateDelayed(33);
        else postInvalidateOnAnimation();
    }

    private float rf(float a, float b) { return a + rnd.nextFloat() * (b - a); }

    private void update(float dt) {
        time += dt;
        if (flashMood != null && time >= flashUntil) flashMood = null;
        if (autoSleep && !dozing && (mood == Mood.NEUTRAL || mood == Mood.BORED) && !talking && time - lastActivity > 150f) dozing = true;

        Mood m = current();
        poseFor(m, target);
        float k = 1f - (float) Math.exp(-dt * 8f);
        for (int i = 0; i < N; i++) pose[i] += (target[i] - pose[i]) * k;

        updateGaze(dt, m);
        updateBlink(dt, m);

        float acc = 260f * (1f - scale) - 14f * scaleVel;
        scaleVel += acc * dt;
        scale += scaleVel * dt;

        float racc = 60f * (rotTarget - rot) - 9f * rotVel;
        rotVel += racc * dt;
        rot += rotVel * dt;
        if (Math.abs(rotTarget - rot) < 0.5f && Math.abs(rotVel) < 1f && Math.abs(rotTarget) >= 360f) {
            rotTarget = rotTarget % 360f;
            rot = rot % 360f;
        }

        if (time - lastDragAt > 0.05f) {
            float dk = 1f - (float) Math.exp(-dt * 7f);
            dragVX -= dragVX * dk;
            dragVY -= dragVY * dk;
        }

        if (talking) {
            if (time >= nextSyllable) {
                talkTarget = rnd.nextFloat() < 0.15f ? 0.05f : 0.25f + rnd.nextFloat() * 0.75f;
                nextSyllable = time + 0.07f + rnd.nextFloat() * 0.11f;
                for (int i = 0; i < bars.length; i++) barTargets[i] = 0.15f + rnd.nextFloat() * 0.85f;
            }
        } else {
            talkTarget = 0f;
            for (int i = 0; i < bars.length; i++) barTargets[i] = 0f;
        }
        float tk = 1f - (float) Math.exp(-dt * 28f);
        talk += (talkTarget - talk) * tk;
        for (int i = 0; i < bars.length; i++) bars[i] += (barTargets[i] - bars[i]) * tk;
        level += (audioLevel - level) * (1f - (float) Math.exp(-dt * 14f));
    }

    private void updateGaze(float dt, Mood m) {
        boolean dragging = time - lastDragAt < 0.25f;
        if (dragging) {
            float sp = (float) Math.hypot(dragVX, dragVY);
            if (sp > 50f) {
                float f = Math.min(1f, sp / 1500f);
                tgx = dragVX / sp * f;
                tgy = dragVY / sp * f;
            }
        } else if (time >= nextGazeAt) {
            float ox = tgx, oy = tgy;
            if (m == Mood.THINKING) {
                tgx = 0.55f + rf(-.15f, .15f); tgy = -0.6f + rf(-.1f, .1f); nextGazeAt = time + rf(.8f, 2f);
            } else if (m == Mood.LISTENING) {
                tgx = rf(-.12f, .12f); tgy = rf(-.08f, .08f); nextGazeAt = time + rf(.4f, 1.2f);
            } else if (m == Mood.SLEEPING) {
                tgx = 0f; tgy = 0.35f; nextGazeAt = time + 2f;
            } else if (m == Mood.SAD || m == Mood.BORED) {
                tgx = rf(-.4f, .4f); tgy = 0.4f + rf(-.05f, .15f); nextGazeAt = time + rf(1.2f, 3f);
            } else if (m == Mood.SMUG) {
                tgx = rf(.3f, .7f) * (rnd.nextBoolean() ? 1 : -1); tgy = rf(-.2f, .05f); nextGazeAt = time + rf(1f, 2.5f);
            } else if (m == Mood.ANGRY) {
                tgx = rf(-.1f, .1f); tgy = rf(-.05f, .05f); nextGazeAt = time + rf(.3f, .9f);
            } else {
                if (rnd.nextFloat() < 0.35f) {
                    tgx = rf(-.08f, .08f); tgy = rf(-.06f, .06f);
                } else {
                    double a = rf(0f, (float) (Math.PI * 2));
                    float r = talking ? rf(.15f, .45f) : rf(.35f, .95f);
                    tgx = (float) Math.cos(a) * r;
                    tgy = (float) Math.sin(a) * r * 0.7f;
                }
                nextGazeAt = time + (talking ? rf(.4f, 1.4f) : rf(.6f, 3.2f));
            }
            if (Math.hypot(tgx - ox, tgy - oy) > 0.8f && blinkT < 0f && rnd.nextFloat() < 0.3f) blinkT = 0f;
        }
        float stiff = 170f;
        float damp = 2f * (float) Math.sqrt(stiff) * 0.78f;
        gvx += (stiff * (tgx - gx) - damp * gvx) * dt;
        gvy += (stiff * (tgy - gy) - damp * gvy) * dt;
        gx += gvx * dt;
        gy += gvy * dt;
    }

    private void updateBlink(float dt, Mood m) {
        if (blinkT < 0f && time >= nextBlinkAt && m != Mood.SLEEPING) blinkT = 0f;
        if (blinkT < 0f) return;
        blinkT += dt;
        float p = blinkT / 0.17f;
        if (p < 0.4f) { float q = p / 0.4f; blink = q * q; }
        else if (p < 0.55f) blink = 1f;
        else if (p < 1f) { float q = (p - 0.55f) / 0.45f; blink = 1f - (1f - (1f - q) * (1f - q)); }
        else blink = 0f;
        if (p >= 1f) {
            blinkT = -1f;
            blink = 0f;
            if (!doubleBlink && rnd.nextFloat() < 0.18f) {
                doubleBlink = true;
                nextBlinkAt = time + 0.08f;
            } else {
                doubleBlink = false;
                nextBlinkAt = time + rf(1.8f, 5.5f);
            }
        }
    }

    // ---------------- desenho ----------------

    private int color(float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
        return (a << 24) | ((int) pose[CR] << 16) | ((int) pose[CG] << 8) | (int) pose[CB];
    }

    private static int alpha(int c, float a) {
        return (Math.max(0, Math.min(255, (int) (a * 255))) << 24) | (c & 0xFFFFFF);
    }

    private void render(Canvas c) {
        float w = getWidth(), h = getHeight();
        float r = Math.min(w, h) * 0.33f;
        Mood m = current();
        boolean sleepy = m == Mood.SLEEPING;
        float g = pose[GLOW] * (0.35f + glowSetting * 0.9f);

        float br = (float) Math.sin(time * 2 * Math.PI / (sleepy ? 5.5f : 3.6f));
        float bob = br * r * (sleepy ? 0.04f : 0.025f);
        float s = scale * (1f + br * 0.015f);
        float sx = Math.max(-.14f, Math.min(.14f, dragVX / 5000f));
        float sy = Math.max(-.14f, Math.min(.14f, dragVY / 5000f));
        float shakeX = m == Mood.ANGRY ? (float) Math.sin(time * 55) * r * 0.012f : 0f;

        c.save();
        c.translate(w / 2f + shakeX, h / 2f + bob);
        c.rotate(rot);
        c.scale(s * (1 + Math.abs(sx) - Math.abs(sy) * .5f), s * (1 + Math.abs(sy) - Math.abs(sx) * .5f));

        if (m == Mood.LISTENING) {
            stroke.setStrokeWidth(r * 0.03f);
            stroke.setColor(color(0.35f * (0.4f + level * 0.6f)));
            c.drawCircle(0, 0, r * (1.15f + level * 0.12f + 0.02f * (float) Math.sin(time * 7)), stroke);
            float ph = (time * 0.8f) % 1f;
            stroke.setColor(color((1 - ph) * 0.3f));
            c.drawCircle(0, 0, r * (1.0f + ph * 0.4f), stroke);
        }

        c.save();
        c.translate(gx * r * 0.24f, gy * r * 0.2f);
        drawEyes(c, r, g, m);
        drawMouth(c, r, g);
        drawCosmetics(c, r);
        c.restore();

        if (sleepy) drawZzz(c, r);
        if (m == Mood.THINKING) drawDots(c, r);
        if (m == Mood.LOVE) drawHearts(c, r);
        c.restore();
    }

    /** Desenha um caminho com contorno escuro (aparece em fundo claro), brilho e preenchimento. */
    private void paintShape(Canvas c, Path p, float r, float g, boolean filled, float strokeW) {
        shadow.setColor(0x55000000);
        shadow.setStrokeWidth(strokeW + r * 0.07f);
        c.drawPath(p, shadow);
        glow.setColor(color(0.10f * g));
        glow.setStrokeWidth(strokeW + r * 0.16f);
        c.drawPath(p, glow);
        glow.setColor(color(0.22f * g));
        glow.setStrokeWidth(strokeW + r * 0.07f);
        c.drawPath(p, glow);
        if (filled) {
            fill.setColor(color(1f));
            c.drawPath(p, fill);
        }
        if (strokeW > 0) {
            stroke.setColor(color(1f));
            stroke.setStrokeWidth(strokeW);
            c.drawPath(p, stroke);
        }
    }

    private void drawEyes(Canvas c, float r, float g, Mood m) {
        float eyeY = -r * 0.10f;
        float spacing = r * (eyeStyle == 2 ? 0.36f : 0.40f);
        float lvl = m == Mood.LISTENING ? level : 0f;
        float open = Math.max(0f, Math.min(1f, pose[OPEN] * (1f - blink)));
        float happy = pose[HAPPY];

        for (int side = -1; side <= 1; side += 2) {
            float persp = 1f + side * gx * 0.10f;
            float ew = pose[EW] * r * persp * (1f + lvl * 0.10f);
            float ehFull = pose[EH] * r * persp * (1f + lvl * 0.14f);
            if (eyeStyle == 1) { ew = Math.max(ew, ehFull) * 0.95f; ehFull = ew; }
            if (eyeStyle == 2) { ew *= 1.55f; ehFull *= 0.38f; }
            if (eyeStyle == 3) { ew *= 1.05f; ehFull *= 1.15f; }
            if (eyeStyle == 6) { ew = Math.max(ew, ehFull) * 0.95f; ehFull = ew; }
            float eh = Math.max(ehFull * open, r * 0.045f);

            c.save();
            c.translate(side * spacing, eyeY + (ehFull - eh) * 0.15f);
            float skewLift = (side == 1 ? -1 : 0) * pose[SKEW] * r * 0.04f;
            c.translate(0, skewLift);
            c.rotate(side * pose[TILT] * 14f);

            // recorte: feliz ("^") e pálpebra de cima (tédio, raiva, deboche)
            clip.reset();
            clip.addRect(-ew * 2, -ehFull * 2, ew * 2, ehFull * 3, Path.Direction.CW);
            if (happy > 0.02f) {
                cut.reset();
                float cr = ew * 0.78f;
                cut.addCircle(0f, eh / 2f + cr - happy * eh * 0.75f, cr, Path.Direction.CW);
                clip.op(cut, Path.Op.DIFFERENCE);
            }
            float lid = pose[LID] * (side == 1 ? 1f : (1f - pose[SKEW] * 0.6f));
            if (lid > 0.02f) {
                cut.reset();
                cut.addRect(-ew * 2, -eh * 2, ew * 2, -eh / 2f + lid * eh, Path.Direction.CW);
                clip.op(cut, Path.Op.DIFFERENCE);
            }
            c.save();
            c.clipPath(clip);

            float heart = pose[HEART];
            if (heart > 0.5f) {
                heartPath(path, 0, 0, Math.max(ew, ehFull) * 0.62f * heart);
                paintShape(c, path, r, g, true, 0);
            } else {
                drawEyeShape(c, ew, eh, r, g, open, happy);
            }
            c.restore();
            c.restore();
        }
    }

    private void drawEyeShape(Canvas c, float ew, float eh, float r, float g, float open, float happy) {
        switch (eyeStyle) {
            case 1: // redondo
                path.reset();
                rect.set(-ew / 2, -eh / 2, ew / 2, eh / 2);
                path.addOval(rect, Path.Direction.CW);
                paintShape(c, path, r, g, true, 0);
                shine(c, ew, eh, open, happy);
                break;
            case 3: { // anime
                path.reset();
                rect.set(-ew / 2, -eh / 2, ew / 2, eh / 2);
                path.addOval(rect, Path.Direction.CW);
                paintShape(c, path, r, g, true, 0);
                if (eh > ew * 0.4f) {
                    fill.setColor(0x66000000);
                    rect.set(-ew * 0.3f, -eh * 0.05f, ew * 0.3f, eh * 0.45f);
                    c.drawOval(rect, fill);
                    fill.setColor(alpha(0xFFFFFFFF, 0.85f * open));
                    c.drawCircle(-ew * 0.16f, -eh * 0.2f, Math.min(ew, eh) * 0.16f, fill);
                    c.drawCircle(ew * 0.14f, eh * 0.12f, Math.min(ew, eh) * 0.07f, fill);
                }
                break;
            }
            case 4: { // pixel
                int cols = 3, rows = 4;
                float cw = ew / cols, chh = Math.max(eh / rows, r * 0.045f);
                int visible = Math.max(1, Math.round(rows * Math.min(1f, eh / Math.max(1f, pose[EH] * r))));
                path.reset();
                for (int y = 0; y < visible; y++) {
                    for (int x = 0; x < cols; x++) {
                        float px = -ew / 2 + x * cw, py = -visible * chh / 2 + y * chh;
                        path.addRect(px + cw * 0.1f, py + chh * 0.1f, px + cw * 0.9f, py + chh * 0.9f, Path.Direction.CW);
                    }
                }
                paintShape(c, path, r, g, true, 0);
                break;
            }
            case 6: { // jarvis (anel de HUD girando)
                float d = ew;
                c.save();
                c.scale(1f, Math.max(0.06f, eh / Math.max(1f, d)));
                path.reset();
                path.addCircle(0, 0, d * 0.46f, Path.Direction.CW);
                paintShape(c, path, r, g, false, r * 0.03f);
                rect.set(-d * 0.33f, -d * 0.33f, d * 0.33f, d * 0.33f);
                stroke.setColor(color(0.9f));
                stroke.setStrokeWidth(r * 0.028f);
                float spin = time * 70f;
                for (int i = 0; i < 3; i++) c.drawArc(rect, spin + i * 120f, 70f, false, stroke);
                glow.setColor(color(0.25f * g));
                glow.setStrokeWidth(r * 0.06f);
                for (int i = 0; i < 3; i++) c.drawArc(rect, spin + i * 120f, 70f, false, glow);
                path.reset();
                path.addCircle(0, 0, d * 0.17f, Path.Direction.CW);
                paintShape(c, path, r, g, true, 0);
                c.restore();
                break;
            }
            case 5: { // contorno
                path.reset();
                float rad = Math.min(ew, eh) * 0.48f;
                rect.set(-ew / 2, -eh / 2, ew / 2, eh / 2);
                path.addRoundRect(rect, rad, rad, Path.Direction.CW);
                paintShape(c, path, r, g, false, r * 0.055f);
                break;
            }
            default: { // clássico e visor
                path.reset();
                float rad = Math.min(ew, eh) * 0.48f;
                rect.set(-ew / 2, -eh / 2, ew / 2, eh / 2);
                path.addRoundRect(rect, rad, rad, Path.Direction.CW);
                paintShape(c, path, r, g, true, 0);
                if (eyeStyle == 0) shine(c, ew, eh, open, happy);
            }
        }
    }

    private void shine(Canvas c, float ew, float eh, float open, float happy) {
        if (open > 0.5f && happy < 0.5f) {
            fill.setColor(alpha(0xFFFFFFFF, 0.45f * (1f - happy * 2f) * open));
            c.drawCircle(-ew * 0.18f, -eh * 0.22f, Math.min(ew, eh) * 0.13f, fill);
        }
    }

    private static void heartPath(Path p, float cx, float cy, float s) {
        p.reset();
        p.moveTo(cx, cy + s * 0.9f);
        p.cubicTo(cx - s * 1.4f, cy - s * 0.1f, cx - s * 0.7f, cy - s * 1.1f, cx, cy - s * 0.4f);
        p.cubicTo(cx + s * 0.7f, cy - s * 1.1f, cx + s * 1.4f, cy - s * 0.1f, cx, cy + s * 0.9f);
        p.close();
    }

    private void drawMouth(Canvas c, float r, float g) {
        if (mouthStyle == 5) return;
        float my = r * 0.40f;
        float talkOpen = talking ? talk : 0f;
        float baseOpen = mouthStyle == 1 ? Math.max(pose[MO], 0.22f * Math.max(0f, pose[MC])) : pose[MO];
        float openAmt = Math.max(baseOpen, talkOpen);
        float hw = pose[MW] * r * (mouthStyle == 1 ? 1.25f : 1f) * (1f - talkOpen * 0.2f);
        float curve = pose[MC] * r * 0.14f;
        float open = openAmt * r * 0.18f;
        float skew = pose[SKEW] * r * 0.06f;
        float sw = r * 0.055f;

        if (mouthStyle == 2) { // gatinho :3
            float k = curve + r * 0.05f;
            path.reset();
            path.moveTo(-hw, my - skew);
            path.quadTo(-hw / 2, my + k * 2, 0, my);
            path.quadTo(hw / 2, my + k * 2, hw, my + skew);
            paintShape(c, path, r, g, false, sw);
            if (open > r * 0.02f) {
                path.reset();
                rect.set(-hw * 0.3f, my + r * 0.02f, hw * 0.3f, my + r * 0.02f + open * 1.4f);
                path.addOval(rect, Path.Direction.CW);
                paintShape(c, path, r, g, true, 0);
            }
            return;
        }
        if (mouthStyle == 3) { // digital (equalizador)
            path.reset();
            int n = bars.length;
            float bw = hw * 2 / n;
            for (int i = 0; i < n; i++) {
                float x = -hw + bw * (i + 0.5f);
                float t = x / Math.max(1f, hw);
                float cy = my + curve * (1 - t * t) * 1.6f;
                float bh = r * 0.05f + (talking ? bars[i] * r * 0.22f : open * 0.8f);
                rect.set(x - bw * 0.32f, cy - bh / 2, x + bw * 0.32f, cy + bh / 2);
                path.addRoundRect(rect, bw * 0.3f, bw * 0.3f, Path.Direction.CW);
            }
            paintShape(c, path, r, g, true, 0);
            return;
        }
        if (mouthStyle == 4) { // onda
            path.reset();
            float amp = r * (0.025f + talkOpen * 0.09f + openAmt * 0.03f);
            int steps = 28;
            for (int i = 0; i <= steps; i++) {
                float t = (float) i / steps;
                float x = -hw + t * hw * 2;
                float u = 2 * t - 1;
                float y = my + curve * (1 - u * u) * 1.6f + (float) Math.sin(t * Math.PI * 5 + time * 6) * amp;
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            paintShape(c, path, r, g, false, sw);
            return;
        }
        path.reset();
        path.moveTo(-hw, my - skew);
        path.quadTo(0, my + curve * 2, hw, my + skew);
        boolean filled = open > r * 0.02f;
        if (filled) {
            path.quadTo(0, my + (curve + open) * 2, -hw, my - skew);
            path.close();
        }
        paintShape(c, path, r, g, filled, sw);
    }

    // ---------------- cosméticos ----------------

    private void cosmetic(Canvas c, Path p, float r, int col, float fillAlpha) {
        shadow.setColor(0x66000000);
        shadow.setStrokeWidth(r * 0.09f);
        c.drawPath(p, shadow);
        if (fillAlpha > 0) {
            fill.setColor(alpha(col, fillAlpha));
            c.drawPath(p, fill);
        }
        stroke.setColor(col);
        stroke.setStrokeWidth(r * 0.04f);
        c.drawPath(p, stroke);
    }

    private void drawCosmetics(Canvas c, float r) {
        int white = 0xFFF2F5FA;
        Path p = path;
        switch (cosHead) {
            case 1: // cartola
                p.reset();
                rect.set(-0.75f * r, -0.66f * r, 0.75f * r, -0.56f * r);
                p.addRoundRect(rect, r * 0.05f, r * 0.05f, Path.Direction.CW);
                rect.set(-0.42f * r, -1.28f * r, 0.42f * r, -0.66f * r);
                p.addRoundRect(rect, r * 0.06f, r * 0.06f, Path.Direction.CW);
                cosmetic(c, p, r, white, 0.9f);
                fill.setColor(color(1f));
                c.drawRect(-0.42f * r, -0.82f * r, 0.42f * r, -0.74f * r, fill);
                break;
            case 2: // boné
                p.reset();
                rect.set(-0.62f * r, -1.18f * r, 0.62f * r, -0.06f * r);
                p.arcTo(rect, 180, 180, true);
                p.close();
                cosmetic(c, p, r, white, 0.85f);
                p.reset();
                rect.set(0.1f * r, -0.68f * r, 1.05f * r, -0.52f * r);
                p.addRoundRect(rect, r * 0.08f, r * 0.08f, Path.Direction.CW);
                cosmetic(c, p, r, color(1f), 0.9f);
                break;
            case 3: { // coroa
                int gold = 0xFFFFD54A;
                p.reset();
                p.moveTo(-0.55f * r, -0.58f * r);
                p.lineTo(-0.6f * r, -1.02f * r);
                p.lineTo(-0.3f * r, -0.78f * r);
                p.lineTo(0f, -1.12f * r);
                p.lineTo(0.3f * r, -0.78f * r);
                p.lineTo(0.6f * r, -1.02f * r);
                p.lineTo(0.55f * r, -0.58f * r);
                p.close();
                cosmetic(c, p, r, gold, 0.85f);
                fill.setColor(0xFFFF5A7A);
                c.drawCircle(0, -0.72f * r, r * 0.06f, fill);
                break;
            }
            case 4: // fone de ouvido
                p.reset();
                rect.set(-0.92f * r, -1.08f * r, 0.92f * r, 0.6f * r);
                p.arcTo(rect, 195, 150, true);
                stroke.setStrokeWidth(r * 0.07f);
                shadow.setStrokeWidth(r * 0.12f);
                shadow.setColor(0x66000000);
                c.drawPath(p, shadow);
                stroke.setColor(white);
                c.drawPath(p, stroke);
                p.reset();
                rect.set(-1.02f * r, -0.42f * r, -0.76f * r, 0.12f * r);
                p.addRoundRect(rect, r * 0.12f, r * 0.12f, Path.Direction.CW);
                rect.set(0.76f * r, -0.42f * r, 1.02f * r, 0.12f * r);
                p.addRoundRect(rect, r * 0.12f, r * 0.12f, Path.Direction.CW);
                cosmetic(c, p, r, color(1f), 0.9f);
                break;
            case 5: { // chifres
                int red = 0xFFFF4D4D;
                p.reset();
                for (int sd = -1; sd <= 1; sd += 2) {
                    p.moveTo(sd * 0.32f * r, -0.6f * r);
                    p.quadTo(sd * 0.42f * r, -1.0f * r, sd * 0.68f * r, -1.12f * r);
                    p.quadTo(sd * 0.58f * r, -0.82f * r, sd * 0.6f * r, -0.58f * r);
                    p.close();
                }
                cosmetic(c, p, r, red, 0.85f);
                break;
            }
            case 6: { // auréola
                int gold = 0xFFFFE27A;
                p.reset();
                rect.set(-0.5f * r, -1.12f * r, 0.5f * r, -0.88f * r);
                p.addOval(rect, Path.Direction.CW);
                glow.setColor(alpha(gold, 0.35f));
                glow.setStrokeWidth(r * 0.16f);
                c.drawPath(p, glow);
                stroke.setColor(gold);
                stroke.setStrokeWidth(r * 0.05f);
                c.drawPath(p, stroke);
                break;
            }
            case 7: { // chapéu de festa
                p.reset();
                p.moveTo(-0.36f * r, -0.58f * r);
                p.lineTo(0.36f * r, -0.58f * r);
                p.lineTo(0.08f * r, -1.3f * r);
                p.close();
                cosmetic(c, p, r, 0xFFB388FF, 0.85f);
                fill.setColor(0xFFFFE08A);
                c.drawCircle(0.08f * r, -1.34f * r, r * 0.08f, fill);
                stroke.setColor(0xFFFFE08A);
                stroke.setStrokeWidth(r * 0.035f);
                c.drawLine(-0.26f * r, -0.72f * r, 0.26f * r, -0.8f * r, stroke);
                c.drawLine(-0.14f * r, -0.95f * r, 0.18f * r, -1.0f * r, stroke);
                break;
            }
            default: break;
        }

        float eyeY = -r * 0.10f, sp = r * 0.40f;
        switch (cosFace) {
            case 1: // óculos
                p.reset();
                p.addCircle(-sp, eyeY, r * 0.3f, Path.Direction.CW);
                p.addCircle(sp, eyeY, r * 0.3f, Path.Direction.CW);
                p.moveTo(-sp + r * 0.3f, eyeY - r * 0.05f);
                p.quadTo(0, eyeY - r * 0.16f, sp - r * 0.3f, eyeY - r * 0.05f);
                cosmetic(c, p, r, white, 0f);
                break;
            case 2: // óculos escuros
                p.reset();
                for (int sd = -1; sd <= 1; sd += 2) {
                    rect.set(sd * sp - r * 0.34f, eyeY - r * 0.24f, sd * sp + r * 0.34f, eyeY + r * 0.2f);
                    p.addRoundRect(rect, r * 0.14f, r * 0.14f, Path.Direction.CW);
                }
                p.moveTo(-sp + r * 0.34f, eyeY - r * 0.12f);
                p.lineTo(sp - r * 0.34f, eyeY - r * 0.12f);
                shadow.setColor(0x66000000);
                shadow.setStrokeWidth(r * 0.09f);
                c.drawPath(p, shadow);
                fill.setColor(0xE6101014);
                c.drawPath(p, fill);
                stroke.setColor(white);
                stroke.setStrokeWidth(r * 0.035f);
                c.drawPath(p, stroke);
                stroke.setColor(0x88FFFFFF);
                stroke.setStrokeWidth(r * 0.03f);
                c.drawLine(-sp - r * 0.2f, eyeY - r * 0.08f, -sp - r * 0.05f, eyeY - r * 0.18f, stroke);
                c.drawLine(sp - r * 0.2f, eyeY - r * 0.08f, sp - r * 0.05f, eyeY - r * 0.18f, stroke);
                break;
            case 3: // monóculo
                p.reset();
                p.addCircle(sp, eyeY, r * 0.32f, Path.Direction.CW);
                p.moveTo(sp + r * 0.18f, eyeY + r * 0.27f);
                p.quadTo(sp + r * 0.5f, eyeY + r * 0.7f, sp + r * 0.2f, eyeY + r * 1.0f);
                cosmetic(c, p, r, 0xFFFFD54A, 0f);
                break;
            case 4: // bigode
                p.reset();
                float y = r * 0.27f;
                p.moveTo(0, y);
                p.cubicTo(-r * 0.15f, y - r * 0.12f, -r * 0.45f, y - r * 0.05f, -r * 0.5f, y + r * 0.08f);
                p.cubicTo(-r * 0.35f, y + r * 0.02f, -r * 0.18f, y + r * 0.08f, 0, y + r * 0.04f);
                p.cubicTo(r * 0.18f, y + r * 0.08f, r * 0.35f, y + r * 0.02f, r * 0.5f, y + r * 0.08f);
                p.cubicTo(r * 0.45f, y - r * 0.05f, r * 0.15f, y - r * 0.12f, 0, y);
                p.close();
                cosmetic(c, p, r, white, 0.95f);
                break;
            case 5: // bochechas
                fill.setColor(0x66FF6FB5);
                rect.set(-0.78f * r, 0.12f * r, -0.5f * r, 0.28f * r);
                c.drawOval(rect, fill);
                rect.set(0.5f * r, 0.12f * r, 0.78f * r, 0.28f * r);
                c.drawOval(rect, fill);
                break;
            default: break;
        }

        switch (cosNeck) {
            case 1: { // gravata-borboleta
                p.reset();
                float y = r * 0.78f;
                p.moveTo(0, y);
                p.lineTo(-0.3f * r, y - 0.14f * r);
                p.lineTo(-0.3f * r, y + 0.14f * r);
                p.close();
                p.moveTo(0, y);
                p.lineTo(0.3f * r, y - 0.14f * r);
                p.lineTo(0.3f * r, y + 0.14f * r);
                p.close();
                cosmetic(c, p, r, color(1f), 0.9f);
                fill.setColor(white);
                c.drawCircle(0, y, r * 0.06f, fill);
                break;
            }
            case 2: { // gravata
                p.reset();
                float y = r * 0.7f;
                p.moveTo(-0.08f * r, y);
                p.lineTo(0.08f * r, y);
                p.lineTo(0.05f * r, y + 0.12f * r);
                p.lineTo(0.14f * r, y + 0.48f * r);
                p.lineTo(0, y + 0.62f * r);
                p.lineTo(-0.14f * r, y + 0.48f * r);
                p.lineTo(-0.05f * r, y + 0.12f * r);
                p.close();
                cosmetic(c, p, r, color(1f), 0.9f);
                break;
            }
            default: break;
        }
    }

    private void drawZzz(Canvas c, float r) {
        for (int i = 0; i < 3; i++) {
            float ph = (time * 0.35f + i / 3f) % 1f;
            float a = (float) Math.sin(ph * Math.PI);
            text.setColor(color(a * 0.8f));
            text.setTextSize(r * (0.2f + ph * 0.16f));
            c.drawText("z", r * 0.6f + ph * r * 0.3f, -r * 0.5f - ph * r * 0.6f, text);
        }
    }

    private void drawDots(Canvas c, float r) {
        for (int i = 0; i < 3; i++) {
            float a = 0.5f + 0.5f * (float) Math.sin(time * 5 - i * 0.9f);
            fill.setColor(color((60 + 160 * a) / 255f));
            c.drawCircle(r * (0.78f + i * 0.2f), -r * (0.7f + i * 0.16f), r * (0.045f + i * 0.03f), fill);
        }
    }

    private void drawHearts(Canvas c, float r) {
        for (int i = 0; i < 3; i++) {
            float ph = (time * 0.4f + i / 3f) % 1f;
            float a = (float) Math.sin(ph * Math.PI);
            heartPath(path, (i - 1) * r * 0.55f + (float) Math.sin(time * 2 + i) * r * 0.08f, -r * 0.6f - ph * r * 0.7f, r * 0.08f);
            fill.setColor(color(a * 0.8f));
            c.drawPath(path, fill);
        }
    }
}
