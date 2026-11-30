package com.flowlabs.me;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;

import java.io.File;

/** Foto de perfil redonda; sem foto, mostra a inicial do nick. */
public class Avatar extends View {

    private Bitmap bmp;
    private String initial = "?";
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);

    public Avatar(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(0x33FFFFFF);
        txt.setColor(0xFFFFFFFF);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setFakeBoldText(true);
        bg.setColor(0x1FFFFFFF);
    }

    public void load(File f, String name) {
        initial = name == null || name.length() == 0 ? "?" : name.substring(0, 1).toUpperCase();
        bmp = f != null && f.exists() ? BitmapFactory.decodeFile(f.getPath()) : null;
        if (bmp != null) {
            BitmapShader sh = new BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            paint.setShader(sh);
        } else {
            paint.setShader(null);
        }
        requestLayout();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight());
        float r = s / 2f;
        if (bmp != null) {
            Matrix m = new Matrix();
            float sc = s / Math.min(bmp.getWidth(), bmp.getHeight());
            m.setScale(sc, sc);
            m.postTranslate((s - bmp.getWidth() * sc) / 2f, (s - bmp.getHeight() * sc) / 2f);
            paint.getShader().setLocalMatrix(m);
            c.drawCircle(r, r, r, paint);
        } else {
            c.drawCircle(r, r, r, bg);
            txt.setTextSize(s * 0.42f);
            c.drawText(initial, r, r - (txt.descent() + txt.ascent()) / 2f, txt);
        }
        ring.setStrokeWidth(Math.max(1f, s * 0.02f));
        c.drawCircle(r, r, r - ring.getStrokeWidth() / 2f, ring);
    }
}
