package com.flowlabs.me;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Ícones de linha desenhados em código (estilo minimalista), numa grade de 24x24. */
public class Icon extends Drawable {

    private final String name;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();
    private final int size;

    public Icon(String name, int color, int sizePx) {
        this.name = name;
        this.size = sizePx;
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setColor(int c) {
        p.setColor(c);
        invalidateSelf();
    }

    @Override public int getIntrinsicWidth() { return size; }
    @Override public int getIntrinsicHeight() { return size; }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        float s = Math.min(b.width(), b.height()) / 24f;
        c.save();
        c.translate(b.left + (b.width() - 24 * s) / 2f, b.top + (b.height() - 24 * s) / 2f);
        c.scale(s, s);
        p.setStrokeWidth(1.8f);
        p.setStyle(Paint.Style.STROKE);
        path.reset();
        drawIcon(c);
        c.restore();
    }

    private void rr(Canvas c, float l, float t, float r, float b, float rad) {
        rf.set(l, t, r, b);
        c.drawRoundRect(rf, rad, rad, p);
    }

    private void dot(Canvas c, float x, float y, float r) {
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x, y, r, p);
        p.setStyle(Paint.Style.STROKE);
    }

    private void drawIcon(Canvas c) {
        if ("home".equals(name)) {
            path.moveTo(4, 11); path.lineTo(12, 4); path.lineTo(20, 11);
            path.moveTo(6, 9.5f); path.lineTo(6, 20); path.lineTo(18, 20); path.lineTo(18, 9.5f);
            c.drawPath(path, p);
        } else if ("robot".equals(name)) {
            rr(c, 4, 7, 10, 13, 2.5f);
            rr(c, 14, 7, 20, 13, 2.5f);
            path.moveTo(8, 17); path.quadTo(12, 20, 16, 17);
            c.drawPath(path, p);
        } else if ("brain".equals(name)) {
            path.moveTo(12, 3); path.lineTo(13.6f, 8.4f); path.lineTo(19, 10); path.lineTo(13.6f, 11.6f);
            path.lineTo(12, 17); path.lineTo(10.4f, 11.6f); path.lineTo(5, 10); path.lineTo(10.4f, 8.4f); path.close();
            c.drawPath(path, p);
            path.reset();
            path.moveTo(18, 16); path.lineTo(18.7f, 18.3f); path.lineTo(21, 19); path.lineTo(18.7f, 19.7f);
            path.lineTo(18, 22); path.lineTo(17.3f, 19.7f); path.lineTo(15, 19); path.lineTo(17.3f, 18.3f); path.close();
            c.drawPath(path, p);
        } else if ("user".equals(name)) {
            c.drawCircle(12, 8, 4, p);
            path.moveTo(4, 21); path.quadTo(4, 14, 12, 14); path.quadTo(20, 14, 20, 21);
            c.drawPath(path, p);
        } else if ("gear".equals(name)) {
            c.drawCircle(12, 12, 3, p);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                c.drawLine(12 + (float) Math.cos(a) * 6.5f, 12 + (float) Math.sin(a) * 6.5f,
                        12 + (float) Math.cos(a) * 9f, 12 + (float) Math.sin(a) * 9f, p);
            }
            c.drawCircle(12, 12, 6.5f, p);
        } else if ("back".equals(name)) {
            path.moveTo(15, 5); path.lineTo(8, 12); path.lineTo(15, 19);
            c.drawPath(path, p);
        } else if ("chevron".equals(name)) {
            path.moveTo(9, 5); path.lineTo(16, 12); path.lineTo(9, 19);
            c.drawPath(path, p);
        } else if ("eye".equals(name) || "eyeoff".equals(name)) {
            path.moveTo(2, 12); path.quadTo(12, 3, 22, 12); path.quadTo(12, 21, 2, 12);
            c.drawPath(path, p);
            c.drawCircle(12, 12, 3, p);
            if ("eyeoff".equals(name)) c.drawLine(4, 4, 20, 20, p);
        } else if ("discord".equals(name)) {
            path.moveTo(6, 6); path.quadTo(12, 4, 18, 6); path.quadTo(21, 11, 20.5f, 17);
            path.quadTo(18, 19, 16, 19); path.lineTo(15, 17); path.quadTo(12, 18, 9, 17); path.lineTo(8, 19);
            path.quadTo(6, 19, 3.5f, 17); path.quadTo(3, 11, 6, 6); path.close();
            c.drawPath(path, p);
            dot(c, 9, 12, 1.4f);
            dot(c, 15, 12, 1.4f);
        } else if ("globe".equals(name)) {
            c.drawCircle(12, 12, 9, p);
            rf.set(8, 3, 16, 21);
            c.drawOval(rf, p);
            c.drawLine(3, 12, 21, 12, p);
        } else if ("bell".equals(name)) {
            path.moveTo(6, 17); path.lineTo(6, 11); path.quadTo(6, 5, 12, 5); path.quadTo(18, 5, 18, 11);
            path.lineTo(18, 17); path.close();
            c.drawPath(path, p);
            c.drawLine(4, 17, 20, 17, p);
            path.reset();
            path.moveTo(10, 20); path.quadTo(12, 22, 14, 20);
            c.drawPath(path, p);
        } else if ("lock".equals(name)) {
            rr(c, 5, 10, 19, 21, 3);
            path.moveTo(8, 10); path.lineTo(8, 7); path.quadTo(8, 3, 12, 3); path.quadTo(16, 3, 16, 7); path.lineTo(16, 10);
            c.drawPath(path, p);
            dot(c, 12, 15.5f, 1.4f);
        } else if ("shield".equals(name)) {
            path.moveTo(12, 3); path.lineTo(19, 6); path.lineTo(19, 11); path.quadTo(19, 18, 12, 21);
            path.quadTo(5, 18, 5, 11); path.lineTo(5, 6); path.close();
            c.drawPath(path, p);
            path.reset();
            path.moveTo(9, 12); path.lineTo(11, 14); path.lineTo(15, 10);
            c.drawPath(path, p);
        } else if ("palette".equals(name)) {
            path.moveTo(12, 3); path.quadTo(21, 3, 21, 11); path.quadTo(21, 15, 17, 15); path.lineTo(15, 15);
            path.quadTo(13, 15, 14, 18); path.quadTo(15, 21, 12, 21); path.quadTo(3, 21, 3, 12); path.quadTo(3, 3, 12, 3);
            c.drawPath(path, p);
            dot(c, 8, 10, 1.3f);
            dot(c, 12, 7, 1.3f);
            dot(c, 16, 10, 1.3f);
        } else if ("trash".equals(name)) {
            c.drawLine(4, 7, 20, 7, p);
            path.moveTo(6, 7); path.lineTo(7, 20); path.lineTo(17, 20); path.lineTo(18, 7);
            path.moveTo(9, 7); path.lineTo(9, 4); path.lineTo(15, 4); path.lineTo(15, 7);
            c.drawPath(path, p);
        } else if ("camera".equals(name)) {
            rr(c, 3, 7, 21, 19, 3);
            path.moveTo(8, 7); path.lineTo(9.5f, 4.5f); path.lineTo(14.5f, 4.5f); path.lineTo(16, 7);
            c.drawPath(path, p);
            c.drawCircle(12, 13, 3.5f, p);
        } else if ("mic".equals(name)) {
            rr(c, 9, 3, 15, 14, 3);
            path.moveTo(6, 11); path.quadTo(6, 17, 12, 17); path.quadTo(18, 17, 18, 11);
            c.drawPath(path, p);
            c.drawLine(12, 17, 12, 21, p);
        } else if ("check".equals(name)) {
            path.moveTo(5, 12.5f); path.lineTo(10, 17); path.lineTo(19, 7);
            c.drawPath(path, p);
        } else if ("plus".equals(name)) {
            c.drawLine(12, 5, 12, 19, p);
            c.drawLine(5, 12, 19, 12, p);
        } else if ("send".equals(name)) {
            path.moveTo(4, 12); path.lineTo(20, 4); path.lineTo(14, 20); path.lineTo(11, 13); path.close();
            c.drawPath(path, p);
        } else if ("power".equals(name)) {
            c.drawLine(12, 3, 12, 11, p);
            rf.set(5, 5, 19, 19);
            c.drawArc(rf, -60, 300, false, p);
        } else if ("photo".equals(name)) {
            rr(c, 3, 4, 21, 20, 3);
            dot(c, 8.5f, 9, 1.6f);
            path.moveTo(4, 18); path.lineTo(10, 12); path.lineTo(14, 16); path.lineTo(16, 14); path.lineTo(20, 18);
            c.drawPath(path, p);
        } else if ("key".equals(name)) {
            c.drawCircle(8, 12, 4, p);
            path.moveTo(12, 12); path.lineTo(21, 12); path.moveTo(18, 12); path.lineTo(18, 15); path.moveTo(15, 12); path.lineTo(15, 14);
            c.drawPath(path, p);
        } else if ("info".equals(name)) {
            c.drawCircle(12, 12, 9, p);
            c.drawLine(12, 11, 12, 17, p);
            dot(c, 12, 7.5f, 1.2f);
        } else if ("logout".equals(name)) {
            path.moveTo(10, 4); path.lineTo(5, 4); path.lineTo(5, 20); path.lineTo(10, 20);
            path.moveTo(10, 12); path.lineTo(20, 12); path.moveTo(16, 8); path.lineTo(20, 12); path.lineTo(16, 16);
            c.drawPath(path, p);
        } else if ("spark".equals(name)) {
            path.moveTo(12, 3); path.lineTo(14, 10); path.lineTo(21, 12); path.lineTo(14, 14);
            path.lineTo(12, 21); path.lineTo(10, 14); path.lineTo(3, 12); path.lineTo(10, 10); path.close();
            c.drawPath(path, p);
        } else if ("chat".equals(name)) {
            path.moveTo(4, 5); path.lineTo(20, 5); path.lineTo(20, 16); path.lineTo(10, 16); path.lineTo(6, 20);
            path.lineTo(6, 16); path.lineTo(4, 16); path.close();
            c.drawPath(path, p);
        } else if ("hat".equals(name)) {
            rr(c, 7, 4, 17, 15, 1.5f);
            c.drawLine(3, 16, 21, 16, p);
        } else if ("google".equals(name)) {
            rf.set(4, 4, 20, 20);
            c.drawArc(rf, -30, 300, false, p);
            c.drawLine(12, 12, 20, 12, p);
        } else if ("doc".equals(name)) {
            path.moveTo(6, 3); path.lineTo(14, 3); path.lineTo(19, 8); path.lineTo(19, 21); path.lineTo(6, 21); path.close();
            path.moveTo(9, 12); path.lineTo(16, 12); path.moveTo(9, 16); path.lineTo(16, 16);
            c.drawPath(path, p);
        } else if ("apps".equals(name)) {
            rr(c, 4, 4, 10.5f, 10.5f, 2.5f);
            rr(c, 13.5f, 4, 20, 10.5f, 2.5f);
            rr(c, 4, 13.5f, 10.5f, 20, 2.5f);
            rr(c, 13.5f, 13.5f, 20, 20, 2.5f);
        } else if ("moon".equals(name)) {
            path.moveTo(15, 3); path.quadTo(8, 4, 8, 12); path.quadTo(8, 20, 16, 21); path.quadTo(5, 23, 4, 12); path.quadTo(5, 2, 15, 3);
            c.drawPath(path, p);
        } else {
            c.drawCircle(12, 12, 8, p);
        }
    }

    @Override public void setAlpha(int alpha) { p.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter cf) { p.setColorFilter(cf); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
