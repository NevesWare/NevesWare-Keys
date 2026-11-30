package com.flowlabs.me;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Entrar, criar conta e "esqueci a senha" (contas locais; Google em breve). */
public class LoginActivity extends Activity {

    private static final int LOGIN = 0, REGISTER = 1, FORGOT = 2;
    private int mode = LOGIN;
    private TextView error;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.setupWindow(this);
        build();
    }

    @Override
    public void onBackPressed() {
        if (mode != LOGIN) { mode = LOGIN; build(); }
        else super.onBackPressed();
    }

    private void build() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = Ui.column(this);
        int p = Ui.dp(this, 24);
        col.setPadding(p, Ui.dp(this, 56), p, Ui.dp(this, 28));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        LinearLayout.LayoutParams lp = Ui.lp(Ui.dp(this, 84), Ui.dp(this, 84));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(logo, lp);

        String title = mode == LOGIN ? "Entrar" : mode == REGISTER ? "Criar conta" : "Esqueci a senha";
        String sub = mode == LOGIN ? "Bem-vindo ao FlowLabs Me" : mode == REGISTER ? "Crie seu perfil de criador" : "Vamos te ajudar";
        TextView t = Ui.title(this, title);
        t.setPadding(0, Ui.dp(this, 30), 0, 0);
        col.addView(t);
        TextView st = Ui.subtitle(this, sub);
        st.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 22));
        col.addView(st);

        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 22));
        if (mode == LOGIN) buildLogin(card);
        else if (mode == REGISTER) buildRegister(card);
        else buildForgot(card);
        col.addView(card);

        error = Ui.text(this, "", 14, Ui.DANGER, false);
        error.setGravity(Gravity.CENTER);
        error.setPadding(0, Ui.dp(this, 12), 0, 0);
        col.addView(error);

        if (mode == LOGIN) {
            LinearLayout links = Ui.row(this);
            links.setGravity(Gravity.CENTER);
            links.setPadding(0, Ui.dp(this, 14), 0, 0);
            TextView create = Ui.text(this, "Criar conta", 16, Ui.WHITE, true);
            create.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
            create.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { mode = REGISTER; build(); }
            });
            TextView dot = Ui.text(this, "·", 16, Ui.FAINT, false);
            TextView forgot = Ui.text(this, "Esqueci a senha", 16, Ui.WHITE, true);
            forgot.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
            forgot.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { mode = FORGOT; build(); }
            });
            links.addView(create);
            links.addView(dot);
            links.addView(forgot);
            col.addView(links);

            LinearLayout or = Ui.row(this);
            or.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 14));
            View l1 = new View(this); l1.setBackgroundColor(0x22FFFFFF);
            View l2 = new View(this); l2.setBackgroundColor(0x22FFFFFF);
            TextView ou = Ui.text(this, "  ou  ", 13, Ui.FAINT, false);
            or.addView(l1, new LinearLayout.LayoutParams(0, Ui.dp(this, 1), 1f));
            or.addView(ou);
            or.addView(l2, new LinearLayout.LayoutParams(0, Ui.dp(this, 1), 1f));
            col.addView(or);

            LinearLayout google = Ui.row(this);
            google.setGravity(Gravity.CENTER);
            google.setBackground(Ui.ripple(Ui.glass(this, 100)));
            google.setMinimumHeight(Ui.dp(this, 52));
            ImageView gi = new ImageView(this);
            gi.setImageDrawable(new Icon("google", Ui.WHITE, Ui.dp(this, 20)));
            google.addView(gi, Ui.lp(Ui.dp(this, 20), Ui.dp(this, 20)));
            TextView gt = Ui.text(this, "  Continuar com Google", 15, Ui.WHITE, true);
            google.addView(gt);
            TextView soon = Ui.text(this, "EM BREVE", 10, 0xFF0E0E10, true);
            soon.setBackground(Ui.glass(this, 100));
            soon.getBackground().setTint(0xFFFFFFFF);
            soon.setPadding(Ui.dp(this, 8), Ui.dp(this, 3), Ui.dp(this, 8), Ui.dp(this, 3));
            LinearLayout.LayoutParams sp = Ui.lp(-2, -2);
            sp.leftMargin = Ui.dp(this, 10);
            google.addView(soon, sp);
            google.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { Ui.toast(LoginActivity.this, "Login com Google chega em breve!"); }
            });
            col.addView(google, Ui.matchWrap(this, 0));
        }

        View spacer = new View(this);
        col.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));

        LinearLayout social = Ui.row(this);
        social.setGravity(Gravity.CENTER);
        social.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 14));
        LinearLayout discord = Ui.pill(this, "discord", "Discord · em breve", new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.toast(LoginActivity.this, "Nosso Discord abre em breve!"); }
        });
        LinearLayout site = Ui.pill(this, "globe", "Site · em breve", new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.toast(LoginActivity.this, "O site da FlowLabs chega em breve!"); }
        });
        social.addView(discord);
        View gap = new View(this);
        social.addView(gap, Ui.lp(Ui.dp(this, 10), 1));
        social.addView(site);
        col.addView(social);
        col.addView(Ui.footer(this));

        sv.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(sv);
    }

    private LinearLayout passwordRow(final EditText pass) {
        LinearLayout r = Ui.row(this);
        r.addView(pass, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final boolean[] shown = {false};
        final FrameLayout eye = Ui.iconButton(this, "eye", 56, null);
        eye.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shown[0] = !shown[0];
                pass.setTransformationMethod(shown[0] ? null : PasswordTransformationMethod.getInstance());
                pass.setSelection(pass.getText().length());
                ((ImageView) eye.getChildAt(0)).setImageDrawable(new Icon(shown[0] ? "eyeoff" : "eye", Ui.WHITE, Ui.dp(LoginActivity.this, 22)));
            }
        });
        LinearLayout.LayoutParams ep = Ui.lp(Ui.dp(this, 56), Ui.dp(this, 56));
        ep.leftMargin = Ui.dp(this, 10);
        r.addView(eye, ep);
        return r;
    }

    private void buildLogin(LinearLayout card) {
        card.addView(Ui.fieldLabel(this, "Usuário"));
        final EditText user = Ui.input(this, "Seu nick", false);
        card.addView(user);
        card.addView(Ui.fieldLabel(this, "Senha"));
        final EditText pass = Ui.input(this, "Senha", true);
        card.addView(passwordRow(pass));

        LinearLayout keep = Ui.row(this);
        keep.setPadding(Ui.dp(this, 4), Ui.dp(this, 16), 0, Ui.dp(this, 16));
        keep.addView(Ui.text(this, "Manter conectado", 16, Ui.WHITE, false), new LinearLayout.LayoutParams(0, -2, 1f));
        final Switch keepSw = Ui.styledSwitch(this, true);
        keep.addView(keepSw);
        card.addView(keep);

        card.addView(Ui.primary(this, "Entrar", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String err = Accounts.get(LoginActivity.this).login(user.getText().toString(), pass.getText().toString(), keepSw.isChecked());
                if (err != null) {
                    error.setText(err);
                    return;
                }
                SplashActivity.sessionChecked = true;
                LockActivity.unlocked = true;
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
            }
        }), Ui.matchWrap(this, 0));
    }

    private void buildRegister(LinearLayout card) {
        card.addView(Ui.fieldLabel(this, "Nick"));
        final EditText nick = Ui.input(this, "Como o robô vai te chamar", false);
        card.addView(nick);
        card.addView(Ui.fieldLabel(this, "E-mail (opcional)"));
        final EditText email = Ui.input(this, "voce@email.com", false);
        email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        card.addView(email);
        card.addView(Ui.fieldLabel(this, "Senha"));
        final EditText pass = Ui.input(this, "Mínimo 6 caracteres", true);
        card.addView(passwordRow(pass));
        card.addView(Ui.fieldLabel(this, "Confirmar senha"));
        final EditText pass2 = Ui.input(this, "Repita a senha", true);
        card.addView(pass2);

        final Switch terms = Ui.styledSwitch(this, false);
        LinearLayout tr = Ui.row(this);
        tr.setPadding(Ui.dp(this, 4), Ui.dp(this, 16), 0, Ui.dp(this, 16));
        TextView tt = Ui.text(this, "Li e aceito os Termos de uso e a Política de privacidade", 14, Ui.MUTED, false);
        tt.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { AccountPages.showTerms(LoginActivity.this); }
        });
        tr.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
        tr.addView(terms);
        card.addView(tr);

        card.addView(Ui.primary(this, "Criar conta", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!pass.getText().toString().equals(pass2.getText().toString())) { error.setText("As senhas não são iguais."); return; }
                if (!terms.isChecked()) { error.setText("Aceite os termos para continuar."); return; }
                Accounts a = Accounts.get(LoginActivity.this);
                String err = a.register(nick.getText().toString(), email.getText().toString(), pass.getText().toString());
                if (err == null) err = a.login(nick.getText().toString(), pass.getText().toString(), true);
                if (err != null) { error.setText(err); return; }
                SplashActivity.sessionChecked = true;
                LockActivity.unlocked = true;
                Ui.toast(LoginActivity.this, "Conta criada! Bem-vindo, " + nick.getText().toString().trim() + ".");
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
            }
        }), Ui.matchWrap(this, 0));

        TextView back = Ui.text(this, "Já tenho conta", 15, Ui.WHITE, true);
        back.setGravity(Gravity.CENTER);
        back.setPadding(0, Ui.dp(this, 16), 0, 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { mode = LOGIN; build(); }
        });
        card.addView(back);
    }

    private void buildForgot(LinearLayout card) {
        TextView info = Ui.text(this, "Sua conta fica guardada só neste celular, por segurança. "
                + "A recuperação de senha por e-mail e o login com Google chegam em breve.\n\n"
                + "Se você lembra da senha antiga, pode trocar em Conta › Alterar senha depois de entrar.", 15, Ui.MUTED, false);
        info.setPadding(Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 20));
        info.setLineSpacing(0, 1.2f);
        card.addView(info);
        card.addView(Ui.primary(this, "Voltar para o login", new View.OnClickListener() {
            @Override public void onClick(View v) { mode = LOGIN; build(); }
        }), Ui.matchWrap(this, 0));
    }
}
