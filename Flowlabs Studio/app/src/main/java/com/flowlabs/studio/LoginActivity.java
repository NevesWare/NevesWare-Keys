package com.flowlabs.studio;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Tela de login. Conta local do Studio (nao e um servidor):
 * usuario "Neves" e senha "Gabrielnv". Cadastro de contas: em breve.
 */
public class LoginActivity extends Activity {

    static final String USUARIO = "Neves";
    static final String SENHA = "Gabrielnv";

    EditText usuario, senha;
    TextView erro;
    View chave;
    boolean manter = true, verSenha = false;

    public static boolean logado(Context c) {
        android.content.SharedPreferences p = Ui.prefs(c);
        return p.getBoolean("logado", false) && p.getBoolean("manter", true);
    }

    public static String nome(Context c) { return Ui.prefs(c).getString("usuario", USUARIO); }

    public static void sair(Activity a) {
        Ui.prefs(a).edit().putBoolean("logado", false).apply();
        Intent i = new Intent(a, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finish();
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout raiz = Ui.janela(this);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.dp(this, 24), Ui.alturaStatus(this) + Ui.dp(this, 40), Ui.dp(this, 24), Ui.dp(this, 24));
        sv.addView(col);

        col.addView(new Logo(this, Ui.TEXTO), new LinearLayout.LayoutParams(Ui.dp(this, 76), Ui.dp(this, 76)));
        Ui.espaco(col, 18);
        col.addView(Ui.titulo(this, "Entrar", 26));
        Ui.espaco(col, 4);
        TextView s = Ui.texto(this, "Bem-vindo ao FlowLabs Studio", 13, Ui.TEXTO_2);
        col.addView(s);
        Ui.espaco(col, 28);

        LinearLayout card = Ui.painel(this, 26, 20);
        usuario = Ui.campo(this, "Usuario", Ui.prefs(this).getString("usuario", ""));
        usuario.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        usuario.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        card.addView(rotulo("Usuario"));
        card.addView(usuario);
        Ui.espaco(card, 14);
        card.addView(rotulo("Senha"));
        LinearLayout ls = new LinearLayout(this);
        ls.setGravity(Gravity.CENTER_VERTICAL);
        senha = Ui.campo(this, "Senha", "");
        senha.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        senha.setImeOptions(EditorInfo.IME_ACTION_DONE);
        senha.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int id, KeyEvent e) { entrar(); return true; }
        });
        ls.addView(senha, new LinearLayout.LayoutParams(0, -2, 1));
        Ui.espaco(ls, 8);
        ls.addView(Ui.icone(this, "olho", 44, new View.OnClickListener() {
            public void onClick(View v) {
                verSenha = !verSenha;
                senha.setInputType(InputType.TYPE_CLASS_TEXT | (verSenha ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : InputType.TYPE_TEXT_VARIATION_PASSWORD));
                senha.setSelection(senha.getText().length());
            }
        }));
        card.addView(ls);
        Ui.espaco(card, 14);

        LinearLayout lm = new LinearLayout(this);
        lm.setGravity(Gravity.CENTER_VERTICAL);
        lm.addView(Ui.texto(this, "Manter conectado", 14, Ui.TEXTO), new LinearLayout.LayoutParams(0, -2, 1));
        chave = new View(this);
        lm.addView(chave, new LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 28)));
        lm.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { manter = !manter; pintarChave(); }
        });
        card.addView(lm);
        pintarChave();

        erro = Ui.texto(this, "", 13, Ui.VERMELHO);
        erro.setPadding(0, Ui.dp(this, 10), 0, 0);
        erro.setVisibility(View.GONE);
        card.addView(erro);
        Ui.espaco(card, 18);
        card.addView(Ui.botao(this, "Entrar", new View.OnClickListener() {
            public void onClick(View v) { entrar(); }
        }));
        col.addView(card, new LinearLayout.LayoutParams(-1, -2));
        Ui.entrar(card, 1);

        Ui.espaco(col, 18);
        LinearLayout links = new LinearLayout(this);
        links.setGravity(Gravity.CENTER);
        links.addView(link("Criar conta", new View.OnClickListener() {
            public void onClick(View v) { ComunidadeActivity.abrir(LoginActivity.this, "cadastro"); }
        }));
        links.addView(Ui.texto(this, "  ·  ", 13, Ui.TEXTO_3));
        links.addView(link("Esqueci a senha", new View.OnClickListener() {
            public void onClick(View v) { Ui.aviso(LoginActivity.this, "Recuperacao de senha: em breve"); }
        }));
        col.addView(links);

        View mola = new View(this);
        col.addView(mola, new LinearLayout.LayoutParams(1, 0, 1));
        Ui.espaco(col, 30);
        TextView dir = Ui.texto(this, SplashActivity.direitos(), 11, Ui.TEXTO_3);
        dir.setGravity(Gravity.CENTER);
        col.addView(dir);

        raiz.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);
    }

    TextView rotulo(String t) {
        TextView r = Ui.texto(this, t, 12, Ui.TEXTO_2);
        r.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 6));
        return r;
    }

    TextView link(String t, View.OnClickListener ok) {
        TextView l = Ui.texto(this, t, 13, Ui.TEXTO);
        l.setTypeface(Ui.FONTE_MEDIA);
        l.setPadding(Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8));
        l.setOnClickListener(ok);
        return l;
    }

    void pintarChave() {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setCornerRadius(Ui.dp(this, 14));
        g.setColor(manter ? Ui.DESTAQUE : Ui.VIDRO_FORTE);
        android.graphics.drawable.GradientDrawable bola = new android.graphics.drawable.GradientDrawable();
        bola.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        bola.setColor(manter ? Ui.TEXTO_BOTAO : 0xFFFFFFFF);
        android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{g, bola});
        int m = Ui.dp(this, 3), d = Ui.dp(this, 22);
        ld.setLayerInset(1, manter ? Ui.dp(this, 21) : m, m, manter ? m : Ui.dp(this, 21), m);
        chave.setBackground(ld);
    }

    void entrar() {
        String u = usuario.getText().toString().trim(), s = senha.getText().toString();
        Ui.esconderTeclado(senha);
        if (u.equalsIgnoreCase(USUARIO) && s.equals(SENHA)) {
            Ui.prefs(this).edit().putBoolean("logado", true).putBoolean("manter", manter).putString("usuario", USUARIO).apply();
            startActivity(new Intent(this, MainActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        } else {
            erro.setText(u.length() == 0 || s.length() == 0 ? "Preencha usuario e senha." : "Usuario ou senha incorretos.");
            erro.setVisibility(View.VISIBLE);
            View c = (View) erro.getParent();
            c.animate().translationX(Ui.dp(this, 10)).setDuration(60).withEndAction(new Runnable() {
                public void run() {
                    ((View) erro.getParent()).animate().translationX(-Ui.dp(LoginActivity.this, 8)).setDuration(60).withEndAction(new Runnable() {
                        public void run() { ((View) erro.getParent()).animate().translationX(0).setDuration(60).start(); }
                    }).start();
                }
            }).start();
        }
    }
}
