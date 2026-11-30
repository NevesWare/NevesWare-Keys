package com.flowlabs.studio;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;

/**
 * Abertura (splash) com a logo animada e os direitos reservados.
 * Em um APK gerado (tem assets/app/), pula direto para o app/jogo.
 */
public class SplashActivity extends Activity {

    public static final String VERSAO = "2.3";

    public static String direitos() {
        return "© " + Calendar.getInstance().get(Calendar.YEAR) + " FlowLabs Studio. Todos os direitos reservados.";
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Arq.lerAsset(getAssets(), "app/flow.json") != null) {
            startActivity(new Intent(this, PlayerActivity.class));
            finish();
            overridePendingTransition(0, 0);
            return;
        }
        FrameLayout raiz = Ui.janela(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        final Logo logo = new Logo(this, Ui.TEXTO);
        logo.progresso(0);
        c.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 112), Ui.dp(this, 112)));
        Ui.espaco(c, 22);
        final TextView nome = Ui.titulo(this, "FlowLabs Studio", 26);
        nome.setLetterSpacing(0.04f);
        nome.setAlpha(0);
        c.addView(nome);
        Ui.espaco(c, 6);
        final TextView sub = Ui.texto(this, "Crie apps e jogos no celular", 13, Ui.TEXTO_2);
        sub.setAlpha(0);
        c.addView(sub);
        raiz.addView(c, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout rodape = new LinearLayout(this);
        rodape.setOrientation(LinearLayout.VERTICAL);
        rodape.setGravity(Gravity.CENTER);
        TextView ver = Ui.texto(this, "versao " + VERSAO, 11, Ui.TEXTO_3);
        ver.setGravity(Gravity.CENTER);
        rodape.addView(ver);
        Ui.espaco(rodape, 4);
        TextView dir = Ui.texto(this, direitos(), 11, Ui.TEXTO_3);
        dir.setGravity(Gravity.CENTER);
        rodape.addView(dir);
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        fl.bottomMargin = Ui.dp(this, 34);
        raiz.addView(rodape, fl);
        setContentView(raiz);

        ValueAnimator a = ValueAnimator.ofFloat(0, 1);
        a.setDuration(1300);
        a.setInterpolator(new DecelerateInterpolator(1.4f));
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) { logo.progresso((Float) v.getAnimatedValue()); }
        });
        a.start();
        nome.animate().alpha(1).setStartDelay(700).setDuration(500).start();
        sub.animate().alpha(1).setStartDelay(900).setDuration(500).start();
        new Handler().postDelayed(new Runnable() {
            public void run() { seguir(); }
        }, 2200);
    }

    void seguir() {
        if (isFinishing()) return;
        boolean logado = LoginActivity.logado(this);
        startActivity(new Intent(this, logado ? MainActivity.class : LoginActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
