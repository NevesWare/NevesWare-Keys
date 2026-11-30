package com.flowlabs.hub.admin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** Ícones de linha desenhados em código (grade 24x24), sem precisar de recursos. */
public class Icon extends View {
    private String name;
    private int color;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();

    public Icon(Context c, String name, int color) {
        super(c);
        this.name = name;
        this.color = color;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    public void set(String name, int color) { this.name = name; this.color = color; invalidate(); }
    public void setColor(int color) { this.color = color; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight()) / 24f;
        c.save();
        c.translate((getWidth() - 24 * s) / 2f, (getHeight() - 24 * s) / 2f);
        c.scale(s, s);
        p.setColor(color);
        p.setStrokeWidth(1.9f);
        p.setStyle(Paint.Style.STROKE);
        path.reset();
        drawIcon(c);
        c.restore();
    }

    private void line(Canvas c, float x1, float y1, float x2, float y2) { c.drawLine(x1, y1, x2, y2, p); }
    private void circle(Canvas c, float x, float y, float rad) { c.drawCircle(x, y, rad, p); }
    private void rrect(Canvas c, float l, float t, float rr, float b, float rad) { r.set(l, t, rr, b); c.drawRoundRect(r, rad, rad, p); }
    private void dot(Canvas c, float x, float y, float rad) {
        p.setStyle(Paint.Style.FILL); c.drawCircle(x, y, rad, p); p.setStyle(Paint.Style.STROKE);
    }
    private void poly(Canvas c, boolean close, float... xy) {
        path.reset();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        if (close) path.close();
        c.drawPath(path, p);
    }
    private void arc(Canvas c, float l, float t, float rr, float b, float start, float sweep) {
        r.set(l, t, rr, b); c.drawArc(r, start, sweep, false, p);
    }

    private void drawIcon(Canvas c) {
        switch (name == null ? "" : name) {
            case "home": poly(c, false, 3, 11, 12, 3.5f, 21, 11); poly(c, false, 5.5f, 9.5f, 5.5f, 20, 18.5f, 20, 18.5f, 9.5f); poly(c, false, 10, 20, 10, 14, 14, 14, 14, 20); break;
            case "store": rrect(c, 4, 8, 20, 21, 2.5f); arc(c, 8, 3, 16, 12, 180, 180); break;
            case "library": rrect(c, 4, 4, 8.5f, 20, 1.5f); rrect(c, 10.5f, 4, 15, 20, 1.5f); poly(c, false, 16.5f, 5.5f, 20.5f, 4.5f, 22, 19, 18, 20, 16.5f, 5.5f); break;
            case "chat": rrect(c, 3, 4, 21, 16, 4); poly(c, false, 8, 16, 7, 20.5f, 12.5f, 16); break;
            case "support": circle(c, 12, 12, 9); circle(c, 12, 12, 4); line(c, 5.6f, 5.6f, 9.2f, 9.2f); line(c, 18.4f, 5.6f, 14.8f, 9.2f); line(c, 5.6f, 18.4f, 9.2f, 14.8f); line(c, 18.4f, 18.4f, 14.8f, 14.8f); break;
            case "settings":
                circle(c, 12, 12, 3.2f); circle(c, 12, 12, 7);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    line(c, 12 + (float) Math.cos(a) * 7.2f, 12 + (float) Math.sin(a) * 7.2f, 12 + (float) Math.cos(a) * 9.6f, 12 + (float) Math.sin(a) * 9.6f);
                }
                break;
            case "user": circle(c, 12, 8, 4); arc(c, 4.5f, 14, 19.5f, 28, 180, 180); break;
            case "users": circle(c, 9, 8, 3.5f); arc(c, 2.5f, 14, 15.5f, 26, 180, 180); arc(c, 13, 4.5f, 20, 11.5f, 270, 200); arc(c, 14, 14, 22, 24, 230, 130); break;
            case "coin": circle(c, 12, 12, 9); circle(c, 12, 12, 5.5f); line(c, 12, 9.5f, 12, 14.5f); break;
            case "bell": path.reset(); path.moveTo(6, 17); path.lineTo(6, 11); path.cubicTo(6, 7, 8.5f, 4.5f, 12, 4.5f); path.cubicTo(15.5f, 4.5f, 18, 7, 18, 11); path.lineTo(18, 17); c.drawPath(path, p); line(c, 4, 17, 20, 17); arc(c, 10, 18, 14, 22, 0, 180); break;
            case "logout": poly(c, false, 14, 4, 5, 4, 5, 20, 14, 20); line(c, 10, 12, 21, 12); poly(c, false, 17, 8, 21, 12, 17, 16); break;
            case "back": poly(c, false, 15, 5, 8, 12, 15, 19); break;
            case "next": poly(c, false, 9, 5, 16, 12, 9, 19); break;
            case "down": poly(c, false, 6, 9, 12, 15, 18, 9); break;
            case "plus": line(c, 12, 5, 12, 19); line(c, 5, 12, 19, 12); break;
            case "minus": line(c, 5, 12, 19, 12); break;
            case "edit": poly(c, true, 4, 20, 5, 15.5f, 16, 4.5f, 19.5f, 8, 8.5f, 19); line(c, 13.5f, 7, 17, 10.5f); break;
            case "trash": poly(c, false, 6, 7, 7, 21, 17, 21, 18, 7); line(c, 4, 7, 20, 7); poly(c, false, 9, 7, 9, 4, 15, 4, 15, 7); line(c, 10, 11, 10, 17); line(c, 14, 11, 14, 17); break;
            case "copy": rrect(c, 8, 8, 20, 20, 2.5f); poly(c, false, 16, 8, 16, 5.5f, 14, 4, 6, 4, 4, 6, 4, 14, 5.5f, 16, 8, 16); break;
            case "download": line(c, 12, 4, 12, 15); poly(c, false, 7, 10.5f, 12, 15.5f, 17, 10.5f); line(c, 5, 20, 19, 20); break;
            case "upload": line(c, 12, 16, 12, 4); poly(c, false, 7, 9, 12, 4, 17, 9); line(c, 5, 20, 19, 20); break;
            case "lock": rrect(c, 5, 11, 19, 21, 2.5f); arc(c, 8, 4, 16, 14, 180, 180); line(c, 8, 9, 8, 11); line(c, 16, 9, 16, 11); dot(c, 12, 16, 1.3f); break;
            case "key": circle(c, 8, 15, 4); line(c, 11, 12, 20, 3); line(c, 17, 6, 19.5f, 8.5f); line(c, 15, 8, 16.5f, 9.5f); break;
            case "globe": circle(c, 12, 12, 9); r.set(8, 3, 16, 21); c.drawOval(r, p); line(c, 3, 12, 21, 12); break;
            case "discord": case "game": rrect(c, 2.5f, 7, 21.5f, 17.5f, 5); line(c, 7.5f, 10.5f, 7.5f, 14); line(c, 5.75f, 12.25f, 9.25f, 12.25f); dot(c, 15.5f, 11, 1.2f); dot(c, 17.5f, 13.5f, 1.2f); break;
            case "google":
                p.setStyle(Paint.Style.FILL); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(17); p.setTextAlign(Paint.Align.CENTER);
                c.drawText("G", 12, 18, p); p.setStyle(Paint.Style.STROKE); break;
            case "shield": poly(c, true, 12, 3, 20, 6, 20, 12, 12, 21, 4, 12, 4, 6); poly(c, false, 8.5f, 12, 11, 14.5f, 15.5f, 9.5f); break;
            case "chart": line(c, 4, 20, 20, 20); rrect(c, 5.5f, 12, 8.5f, 20, 1); rrect(c, 10.5f, 7, 13.5f, 20, 1); rrect(c, 15.5f, 3.5f, 18.5f, 20, 1); break;
            case "sliders": line(c, 4, 6, 20, 6); line(c, 4, 12, 20, 12); line(c, 4, 18, 20, 18); dot(c, 9, 6, 2.2f); dot(c, 15, 12, 2.2f); dot(c, 7, 18, 2.2f); break;
            case "send": poly(c, true, 3, 11, 21, 3, 13, 21, 11, 13); line(c, 11, 13, 21, 3); break;
            case "image": rrect(c, 3, 4, 21, 20, 3); circle(c, 9, 9.5f, 2); poly(c, false, 3.5f, 18, 10, 12.5f, 14, 16, 16.5f, 13.5f, 20.5f, 17.5f); break;
            case "phone": rrect(c, 7, 2.5f, 17, 21.5f, 2.5f); line(c, 10.5f, 18.5f, 13.5f, 18.5f); break;
            case "monitor": rrect(c, 3, 4, 21, 16, 2.5f); line(c, 12, 16, 12, 20); line(c, 8, 20, 16, 20); break;
            case "palette": circle(c, 12, 12, 9); dot(c, 8, 10, 1.4f); dot(c, 12, 7.5f, 1.4f); dot(c, 16, 10, 1.4f); circle(c, 14, 16, 2); break;
            case "sparkle": poly(c, true, 12, 3, 14, 10, 21, 12, 14, 14, 12, 21, 10, 14, 3, 12, 10, 10); break;
            case "check": poly(c, false, 5, 12.5f, 10, 17.5f, 19.5f, 7); break;
            case "close": line(c, 6, 6, 18, 18); line(c, 18, 6, 6, 18); break;
            case "search": circle(c, 11, 11, 6.5f); line(c, 16, 16, 20.5f, 20.5f); break;
            case "refresh": arc(c, 4, 4, 20, 20, 300, 290); poly(c, false, 20, 4, 20, 9, 15, 9); break;
            case "code": poly(c, false, 8, 7, 3, 12, 8, 17); poly(c, false, 16, 7, 21, 12, 16, 17); line(c, 13.5f, 5, 10.5f, 19); break;
            case "file": poly(c, true, 6, 3, 14, 3, 19, 8, 19, 21, 6, 21); poly(c, false, 14, 3, 14, 8, 19, 8); break;
            case "box": poly(c, true, 12, 3, 20, 7.5f, 20, 16.5f, 12, 21, 4, 16.5f, 4, 7.5f); poly(c, false, 4, 7.5f, 12, 12, 20, 7.5f); line(c, 12, 12, 12, 21); break;
            case "sun": circle(c, 12, 12, 4); for (int i = 0; i < 8; i++) { double a = Math.PI / 4 * i; line(c, 12 + (float) Math.cos(a) * 7, 12 + (float) Math.sin(a) * 7, 12 + (float) Math.cos(a) * 9.5f, 12 + (float) Math.sin(a) * 9.5f); } break;
            case "moon": path.reset(); path.moveTo(20, 14.5f); path.cubicTo(18.5f, 19, 13, 21.5f, 8.5f, 19.5f); path.cubicTo(4, 17.5f, 2.5f, 11.5f, 5, 7.5f); path.cubicTo(6.5f, 5, 9, 3.5f, 11.5f, 3.2f); path.cubicTo(9, 7, 10, 12, 13.5f, 14); path.cubicTo(15.5f, 15.2f, 18, 15.3f, 20, 14.5f); c.drawPath(path, p); break;
            case "power": arc(c, 4.5f, 5, 19.5f, 20, 300, 300); line(c, 12, 3, 12, 11); break;
            case "wrench": poly(c, false, 14.5f, 4, 11.5f, 7, 12, 10, 4, 18, 6, 20, 14, 12, 17, 12.5f, 20, 9.5f, 18, 8, 16, 8, 16, 6); break;
            case "megaphone": poly(c, true, 3, 10, 3, 14, 7, 14, 15, 19, 15, 5, 7, 10); line(c, 18, 9, 18, 15); line(c, 7, 14, 8, 20); break;
            case "info": circle(c, 12, 12, 9); line(c, 12, 11, 12, 16.5f); dot(c, 12, 7.8f, 1.3f); break;
            case "star": poly(c, true, 12, 3, 14.6f, 9, 21, 9.3f, 16, 13.5f, 17.6f, 20, 12, 16.4f, 6.4f, 20, 8, 13.5f, 3, 9.3f, 9.4f, 9); break;
            case "eye": path.reset(); path.moveTo(2.5f, 12); path.quadTo(12, 2, 21.5f, 12); path.quadTo(12, 22, 2.5f, 12); c.drawPath(path, p); circle(c, 12, 12, 3); break;
            case "eyeoff": path.reset(); path.moveTo(2.5f, 12); path.quadTo(12, 2, 21.5f, 12); path.quadTo(12, 22, 2.5f, 12); c.drawPath(path, p); line(c, 4, 4, 20, 20); break;
            case "wallet": rrect(c, 3, 6, 21, 19, 3); poly(c, false, 3.5f, 8, 16, 4, 17, 6); rrect(c, 15, 10.5f, 21, 14.5f, 2); break;
            case "bolt": poly(c, true, 13, 2.5f, 5, 13.5f, 11, 13.5f, 10, 21.5f, 19, 10, 13, 10); break;
            case "layers": poly(c, true, 12, 3, 21, 8, 12, 13, 3, 8); poly(c, false, 3, 12, 12, 17, 21, 12); poly(c, false, 3, 16, 12, 21, 21, 16); break;
            case "dot": dot(c, 12, 12, 4); break;
            case "grid": rrect(c, 4, 4, 10.5f, 10.5f, 2.5f); rrect(c, 13.5f, 4, 20, 10.5f, 2.5f); rrect(c, 4, 13.5f, 10.5f, 20, 2.5f); rrect(c, 13.5f, 13.5f, 20, 20, 2.5f); break;
            case "folder": poly(c, true, 3, 6, 3, 19, 21, 19, 21, 8.5f, 11.5f, 8.5f, 9.5f, 6); break;
            case "tick": poly(c, false, 5, 12.5f, 9.5f, 17, 19, 7.5f); break;
            case "ticks": poly(c, false, 2.5f, 12.5f, 6.5f, 16.5f, 15, 8); poly(c, false, 10.5f, 15.5f, 11.5f, 16.5f, 20.5f, 8); break;
            case "cart": poly(c, false, 2.5f, 4, 5.5f, 4, 8, 15.5f, 18.5f, 15.5f, 20.5f, 7.5f, 6.5f, 7.5f); dot(c, 9, 19.5f, 1.5f); dot(c, 17.5f, 19.5f, 1.5f); break;
            case "tag": poly(c, true, 3, 3, 11.5f, 3, 21, 12.5f, 12.5f, 21, 3, 11.5f); dot(c, 7.5f, 7.5f, 1.4f); break;
            case "clock": circle(c, 12, 12, 9); poly(c, false, 12, 7, 12, 12, 15.5f, 14); break;
            case "attach": path.reset(); path.moveTo(16.5f, 7); path.lineTo(8.5f, 15); path.cubicTo(7, 16.5f, 8.5f, 19, 10.5f, 17.5f); path.lineTo(18, 10); path.cubicTo(21, 7, 17, 2.5f, 14, 5.5f); path.lineTo(6, 13.5f); path.cubicTo(2, 17.5f, 7.5f, 23, 11.5f, 19); path.lineTo(17.5f, 13); c.drawPath(path, p); break;
            default: circle(c, 12, 12, 8);
        }
    }
}
