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

    public static final String VERSAO = "2.4";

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
        // tudo centralizado: logo, nome e frase no meio da tela; versao e direitos no rodape
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setPadding(Ui.dp(this, 24), 0, Ui.dp(this, 24), Ui.dp(this, 40));
        final Logo logo = new Logo(this, Ui.TEXTO);
        logo.progresso(0);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(Ui.dp(this, 112), Ui.dp(this, 112));
        ll.gravity = Gravity.CENTER_HORIZONTAL;
        c.addView(logo, ll);
        Ui.espaco(c, 22);
        final TextView nome = Ui.centro(Ui.titulo(this, "FlowLabs Studio", 26));
        nome.setLetterSpacing(0.04f);
        nome.setAlpha(0);
        c.addView(nome);
        Ui.espaco(c, 6);
        final TextView sub = Ui.centro(Ui.texto(this, "Jogos 2D e 3D, apps e sites no celular", 13, Ui.TEXTO_2));
        sub.setAlpha(0);
        c.addView(sub);
        raiz.addView(c, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));

        LinearLayout rodape = new LinearLayout(this);
        rodape.setOrientation(LinearLayout.VERTICAL);
        rodape.setGravity(Gravity.CENTER);
        rodape.setPadding(Ui.dp(this, 24), 0, Ui.dp(this, 24), 0);
        rodape.addView(Ui.centro(Ui.texto(this, "versao " + VERSAO, 11, Ui.TEXTO_3)));
        Ui.espaco(rodape, 4);
        rodape.addView(Ui.centro(Ui.texto(this, direitos(), 11, Ui.TEXTO_3)));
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
        if (logado && Seguranca.pinAoAbrir(this)) {
            Seguranca.teclado(this, "Digite o PIN", "FlowLabs Studio esta protegido", true, new Seguranca.Resultado() {
                public void ok(String pin) {
                    if (Seguranca.confere(SplashActivity.this, pin)) irPara(MainActivity.class);
                    else { Ui.aviso(SplashActivity.this, "PIN errado"); seguir(); }
                }
            });
            return;
        }
        irPara(logado ? MainActivity.class : LoginActivity.class);
    }

    void irPara(Class<?> alvo) {
        if (isFinishing()) return;
        startActivity(new Intent(this, alvo));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
