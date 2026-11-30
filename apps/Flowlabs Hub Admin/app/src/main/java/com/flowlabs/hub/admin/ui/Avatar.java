package com.flowlabs.hub.admin.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import java.io.File;

/** Foto de perfil redonda; sem foto, mostra as iniciais sobre um gradiente. */
public class Avatar extends View {
    private Bitmap bmp;
    private String initials = "?";
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int ringColor = 0;

    /** Anel colorido em volta (ex.: cor do cargo). 0 = anel discreto padrão. */
    public Avatar ring(int color) { ringColor = color; invalidate(); return this; }

    public Avatar(Context c) {
        super(c);
        tp.setColor(0xFFFFFFFF); // trocado no onDraw conforme o tema
        tp.setTypeface(Typeface.DEFAULT_BOLD);
        tp.setTextAlign(Paint.Align.CENTER);
        ring.setStyle(Paint.Style.STROKE);
    }

    public Avatar set(String nick, String path) {
        String n = nick == null ? "" : nick.trim();
        initials = n.isEmpty() ? "?" : n.substring(0, Math.min(2, n.length())).toUpperCase();
        bmp = null;
        if (path != null && !path.isEmpty() && new File(path).exists()) bmp = BitmapFactory.decodeFile(path);
        invalidate();
        return this;
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f;
        if (bmp != null) {
            BitmapShader sh = new BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            float scale = Math.max(w / bmp.getWidth(), h / bmp.getHeight());
            Matrix m = new Matrix();
            m.setScale(scale, scale);
            m.postTranslate((w - bmp.getWidth() * scale) / 2f, (h - bmp.getHeight() * scale) / 2f);
            sh.setLocalMatrix(m);
            p.setShader(sh);
        } else {
            p.setShader(new LinearGradient(0, 0, w, h, Theme.accent, Theme.accent2, Shader.TileMode.CLAMP));
        }
        c.drawCircle(w / 2f, h / 2f, r, p);
        if (bmp == null) {
            tp.setColor(Theme.onAccent);
            tp.setTextSize(r * 0.8f);
            c.drawText(initials, w / 2f, h / 2f - (tp.descent() + tp.ascent()) / 2f, tp);
        }
        ring.setStrokeWidth(ringColor != 0 ? Math.max(3f, r * 0.09f) : Math.max(2f, r * 0.06f));
        ring.setColor(ringColor != 0 ? ringColor : Theme.stroke);
        c.drawCircle(w / 2f, h / 2f, r - ring.getStrokeWidth() / 2f, ring);
    }
}
