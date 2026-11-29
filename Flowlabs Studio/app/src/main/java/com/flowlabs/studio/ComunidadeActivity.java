package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Telas de redirecionamento: Discord (em breve), site e cadastro de contas (em breve).
 * Para mudar os links, edite SITE e DISCORD aqui.
 */
public class ComunidadeActivity extends Activity {

    /** Site oficial (redirecionamento). */
    public static final String SITE = "https://github.com/NevesWare";
    /** Convite do Discord. Vazio = "em breve". */
    public static final String DISCORD = "";

    Handler h = new Handler();
    int contagem = 3;
    TextView tContagem;
    String modo;

    public static void abrir(Activity a, String modo) {
        Intent i = new Intent(a, ComunidadeActivity.class);
        i.putExtra("modo", modo);
        a.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        modo = getIntent().getStringExtra("modo");
        if (modo == null) modo = "site";
        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        String titulo = modo.equals("discord") ? "Discord" : modo.equals("cadastro") ? "Criar conta" : "Site";
        col.addView(Ui.barraTopo(this, titulo, null, true));

        LinearLayout c = Ui.painel(this, 28, 26);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(modo.equals("discord") ? "discord" : modo.equals("cadastro") ? "usuario" : "site", Ui.TEXTO));
        int p = Ui.dp(this, 18);
        iv.setPadding(p, p, p, p);
        iv.setBackground(Ui.vidro(this, 36, Ui.VIDRO_FORTE, Ui.BORDA));
        c.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 84), Ui.dp(this, 84)));
        Ui.espaco(c, 18);

        if (modo.equals("site")) {
            c.addView(centro(Ui.titulo(this, "Redirecionando para o site", 19)));
            Ui.espaco(c, 8);
            c.addView(centro(Ui.texto(this, SITE, 13, Ui.TEXTO_2)));
            Ui.espaco(c, 18);
            tContagem = centro(Ui.titulo(this, "3", 40));
            c.addView(tContagem);
            Ui.espaco(c, 18);
            c.addView(Ui.botao(this, "Abrir agora", new View.OnClickListener() {
                public void onClick(View v) { abrirSite(); }
            }));
            Ui.espaco(c, 10);
            c.addView(Ui.botaoVidro(this, "Cancelar", new View.OnClickListener() {
                public void onClick(View v) { h.removeCallbacksAndMessages(null); finish(); }
            }));
            h.postDelayed(contar, 1000);
        } else {
            TextView chip = Ui.chip(this, "EM BREVE", Ui.TEXTO);
            chip.setTextSize(12);
            c.addView(chip);
            Ui.espaco(c, 14);
            if (modo.equals("discord")) {
                c.addView(centro(Ui.titulo(this, "Comunidade no Discord", 19)));
                Ui.espaco(c, 8);
                c.addView(centro(Ui.texto(this, "Um lugar para mostrar seus apps e jogos, tirar duvidas e trocar projetos. O servidor esta sendo preparado.", 13, Ui.TEXTO_2)));
                Ui.espaco(c, 20);
                TextView bt = Ui.botao(this, DISCORD.length() > 0 ? "Entrar no Discord" : "Em breve", new View.OnClickListener() {
                    public void onClick(View v) {
                        if (DISCORD.length() > 0) abrirLink(DISCORD);
                        else Ui.aviso(ComunidadeActivity.this, "O Discord do FlowLabs Studio chega em breve!");
                    }
                });
                if (DISCORD.length() == 0) bt.setAlpha(0.55f);
                c.addView(bt);
            } else {
                c.addView(centro(Ui.titulo(this, "Cadastro de contas", 19)));
                Ui.espaco(c, 8);
                c.addView(centro(Ui.texto(this, "Em breve voce vai poder criar sua conta, salvar projetos na nuvem e entrar de qualquer celular. Por enquanto use a conta local.", 13, Ui.TEXTO_2)));
                Ui.espaco(c, 18);
                String[] campos = {"Nome", "E-mail", "Senha"};
                for (String n : campos) {
                    android.widget.EditText e = Ui.campo(this, n, "");
                    e.setEnabled(false);
                    e.setAlpha(0.5f);
                    c.addView(e, new LinearLayout.LayoutParams(-1, -2));
                    Ui.espaco(c, 10);
                }
                TextView bt = Ui.botao(this, "Cadastrar (em breve)", new View.OnClickListener() {
                    public void onClick(View v) { Ui.aviso(ComunidadeActivity.this, "Cadastro de contas: em breve"); }
                });
                bt.setAlpha(0.55f);
                c.addView(bt, new LinearLayout.LayoutParams(-1, -2));
            }
        }
        LinearLayout.LayoutParams lc = new LinearLayout.LayoutParams(-1, -2);
        lc.setMargins(Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18), 0);
        col.addView(c, lc);
        Ui.entrar(c, 0);
        View mola = new View(this);
        col.addView(mola, new LinearLayout.LayoutParams(1, 0, 1));
        TextView dir = Ui.texto(this, SplashActivity.direitos(), 11, Ui.TEXTO_3);
        dir.setGravity(Gravity.CENTER);
        dir.setPadding(0, 0, 0, Ui.dp(this, 24));
        col.addView(dir);
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);
    }

    TextView centro(TextView t) { t.setGravity(Gravity.CENTER); return t; }

    final Runnable contar = new Runnable() {
        public void run() {
            contagem--;
            if (contagem <= 0) { abrirSite(); return; }
            tContagem.setText(String.valueOf(contagem));
            h.postDelayed(this, 1000);
        }
    };

    void abrirSite() {
        h.removeCallbacksAndMessages(null);
        abrirLink(SITE);
        finish();
    }

    void abrirLink(String u) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }
        catch (Throwable t) { Ui.aviso(this, "Nenhum navegador para abrir " + u); }
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
