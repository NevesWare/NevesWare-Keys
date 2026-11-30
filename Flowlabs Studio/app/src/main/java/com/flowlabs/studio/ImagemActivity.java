package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

/** Visualizador de imagens com zoom de pinca (pixel-art fica nitida). */
public class ImagemActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final File f = new File(getIntent().getStringExtra("arquivo"));
        FrameLayout raiz = Ui.janela(this);
        final ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.MATRIX);
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        final int w = o.outWidth, h = o.outHeight;
        o = new BitmapFactory.Options();
        int amostra = 1;
        while (w / amostra > 4096 || h / amostra > 4096) amostra *= 2;
        o.inSampleSize = amostra;
        final Bitmap bm = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        if (bm != null) {
            android.graphics.drawable.BitmapDrawable d = new android.graphics.drawable.BitmapDrawable(getResources(), bm);
            d.setFilterBitmap(bm.getWidth() > 256);
            iv.setImageDrawable(d);
        }
        raiz.addView(iv, new FrameLayout.LayoutParams(-1, -1));

        final Matrix m = new Matrix();
        final float[] esc = {1f};
        final ScaleGestureDetector sg = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            public boolean onScale(ScaleGestureDetector d) {
                float s = d.getScaleFactor();
                if (esc[0] * s < 0.2f || esc[0] * s > 40f) return true;
                esc[0] *= s;
                m.postScale(s, s, d.getFocusX(), d.getFocusY());
                iv.setImageMatrix(m);
                return true;
            }
        });
        final float[] ult = new float[2];
        iv.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                sg.onTouchEvent(e);
                if (e.getPointerCount() == 1) {
                    if (e.getAction() == MotionEvent.ACTION_DOWN) { ult[0] = e.getX(); ult[1] = e.getY(); }
                    else if (e.getAction() == MotionEvent.ACTION_MOVE && !sg.isInProgress()) {
                        m.postTranslate(e.getX() - ult[0], e.getY() - ult[1]);
                        iv.setImageMatrix(m);
                        ult[0] = e.getX(); ult[1] = e.getY();
                    }
                } else { ult[0] = e.getX(); ult[1] = e.getY(); }
                return true;
            }
        });
        iv.post(new Runnable() {
            public void run() {
                if (bm == null) return;
                float s = Math.min(iv.getWidth() * 0.9f / bm.getWidth(), iv.getHeight() * 0.7f / bm.getHeight());
                esc[0] = s;
                m.setScale(s, s);
                m.postTranslate((iv.getWidth() - bm.getWidth() * s) / 2, (iv.getHeight() - bm.getHeight() * s) / 2);
                iv.setImageMatrix(m);
            }
        });

        LinearLayout topo = Ui.barraTopo(this, f.getName(), w + " × " + h + " px · " + Arq.tamanho(f.length()), true);
        raiz.addView(topo, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        final String pastaProj = getIntent().getStringExtra("pasta");
        if (pastaProj != null) {
            TextView ed = Ui.botao(this, "Editar (pixel art)", new View.OnClickListener() {
                public void onClick(View v) {
                    Intent i = new Intent(ImagemActivity.this, VisualActivity.class);
                    i.putExtra("pasta", pastaProj);
                    i.putExtra("editor", "imagem");
                    i.putExtra("arquivo", Arq.relativo(new File(pastaProj), f));
                    startActivity(i);
                    finish();
                }
            });
            FrameLayout.LayoutParams el = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            el.bottomMargin = Ui.dp(this, 28);
            raiz.addView(ed, el);
        }
        if (bm == null) {
            TextView t = Ui.texto(this, "Nao foi possivel abrir a imagem", 14, Ui.TEXTO_2);
            raiz.addView(t, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        }
        setContentView(raiz);
    }
}
