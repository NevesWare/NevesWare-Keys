package com.flowlabs.hub.admin;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/** Logo da FlowLabs desenhada em código: quadrado arredondado com contorno e o "F·". */
public final class Brand {
    private Brand() {}

    public static View logo(Context c, float sizeDp) {
        View v = new LogoView(c);
        v.setLayoutParams(UI.lp(UI.dp(c, sizeDp), UI.dp(c, sizeDp)));
        return v;
    }

    static class LogoView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF r = new RectF();

        LogoView(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight());
            float sw = s * 0.045f;
            // fundo do ícone
            p.setStyle(Paint.Style.FILL);
            p.setColor(Theme.dark ? 0xFF0E0E10 : 0xFFFFFFFF);
            r.set(sw, sw, s - sw, s - sw);
            c.drawRoundRect(r, s * 0.26f, s * 0.26f, p);
            // contorno
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sw);
            p.setColor(Theme.text);
            c.drawRoundRect(r, s * 0.26f, s * 0.26f, p);
            // "F" com haste arredondada
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(s * 0.085f);
            path.reset();
            path.moveTo(s * 0.34f, s * 0.75f);
            path.lineTo(s * 0.34f, s * 0.42f);
            path.cubicTo(s * 0.34f, s * 0.30f, s * 0.40f, s * 0.27f, s * 0.50f, s * 0.27f);
            path.lineTo(s * 0.66f, s * 0.27f);
            c.drawPath(path, p);
            // traço do meio em onda
            path.reset();
            path.moveTo(s * 0.34f, s * 0.53f);
            path.cubicTo(s * 0.42f, s * 0.53f, s * 0.45f, s * 0.47f, s * 0.51f, s * 0.49f);
            path.cubicTo(s * 0.55f, s * 0.50f, s * 0.56f, s * 0.55f, s * 0.60f, s * 0.55f);
            c.drawPath(path, p);
            // ponto
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(s * 0.72f, s * 0.52f, s * 0.055f, p);
        }
    }
}
