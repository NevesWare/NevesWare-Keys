package com.flowlabs.studio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.view.View;

/**
 * Logo do FlowLabs Studio (minimalista, preto e branco): um quadrado arredondado
 * com um "F" feito de uma linha que flui. Pode ser desenhado aos poucos (animacao).
 */
public class Logo extends View {

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint ponto = new Paint(Paint.ANTI_ALIAS_FLAG);
    float progresso = 1f;
    int cor;
    boolean preenchido = false;

    public Logo(Context c, int cor) {
        super(c);
        this.cor = cor;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        ponto.setStyle(Paint.Style.FILL);
    }

    /** Fundo cheio (como o icone): quadrado com a cor e o F na cor do fundo. */
    public Logo preenchido(boolean s) { preenchido = s; invalidate(); return this; }

    public void progresso(float v) { progresso = Math.max(0, Math.min(1, v)); invalidate(); }

    public static Path moldura() {
        Path m = new Path();
        m.addRoundRect(new RectF(8, 8, 92, 92), 24, 24, Path.Direction.CW);
        return m;
    }

    /** O "F": haste que sobe, faz a curva e vira a barra de cima. */
    public static Path haste() {
        Path f = new Path();
        f.moveTo(37, 74);
        f.lineTo(37, 41);
        f.quadTo(37, 28, 50, 28);
        f.lineTo(67, 28);
        return f;
    }

    /** A "onda" do meio: o fluxo. */
    public static Path onda() {
        Path o = new Path();
        o.moveTo(37, 53);
        o.cubicTo(44, 46, 51, 60, 59, 52);
        return o;
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight()) / 100f;
        c.save();
        c.translate((getWidth() - 100 * s) / 2f, (getHeight() - 100 * s) / 2f);
        c.scale(s, s);
        p.setColor(cor);
        ponto.setColor(cor);
        if (preenchido) {
            Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
            f.setColor(cor);
            c.drawPath(moldura(), f);
            p.setColor(Ui.CLARO ? 0xFFFFFFFF : 0xFF000000);
            ponto.setColor(p.getColor());
        } else {
            p.setStrokeWidth(3.2f);
            desenharParte(c, moldura(), 0f, 0.45f);
        }
        p.setStrokeWidth(7.5f);
        desenharParte(c, haste(), 0.30f, 0.80f);
        desenharParte(c, onda(), 0.60f, 0.95f);
        if (progresso >= 0.95f) {
            float k = (progresso - 0.95f) / 0.05f;
            c.drawCircle(70f, 50f, 4.4f * k, ponto);
        }
        c.restore();
    }

    void desenharParte(Canvas c, Path path, float ini, float fim) {
        if (progresso <= ini) return;
        float k = Math.min(1f, (progresso - ini) / (fim - ini));
        if (k >= 1f) { c.drawPath(path, p); return; }
        PathMeasure pm = new PathMeasure(path, false);
        Path parte = new Path();
        float total = 0;
        do { total += pm.getLength(); } while (pm.nextContour());
        pm = new PathMeasure(path, false);
        float falta = total * k;
        do {
            float l = pm.getLength();
            if (falta <= 0) break;
            pm.getSegment(0, Math.min(l, falta), parte, true);
            falta -= l;
        } while (pm.nextContour());
        c.drawPath(parte, p);
    }
}
