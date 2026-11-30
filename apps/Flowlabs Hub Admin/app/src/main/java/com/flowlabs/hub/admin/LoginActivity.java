package com.flowlabs.hub.admin;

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
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.core.Prefs;
import com.flowlabs.hub.admin.ui.Icon;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.Toggle;
import com.flowlabs.hub.admin.ui.UI;

/** Tela de login glass: nick/e-mail + senha, Google (em breve), criar conta (em breve), site e Discord. */
public class LoginActivity extends BaseActivity {

    private EditText login, pass;
    private TextView error, btnLabel;
    private LinearLayout btn;
    private boolean busy, showPass;
    private AppConfig cfg = new AppConfig();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Async.run(new Async.Job<AppConfig>() {
            @Override public AppConfig run() throws Exception { return Hub.api().getConfig(); }
            @Override public void ok(AppConfig c) { cfg = c; }
            @Override public void err(Exception e) {}
        });
        build();
    }

    private void build() {
        boolean wide = isWide();
        int pad = UI.dp(this, wide ? 36 : 24);
        LinearLayout form = buildForm();
        View content;
        if (wide) {
            LinearLayout h = UI.hbox(this);
            h.setPadding(pad, UI.dp(this, 16), pad, UI.dp(this, 16));
            h.setGravity(Gravity.CENTER);
            LinearLayout hero = buildHero();
            hero.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            h.addView(hero);
            form.setLayoutParams(UI.margins(UI.lp(Math.min(UI.dp(this, 420), getResources().getDisplayMetrics().widthPixels / 2), UI.WRAP), this, 28, 0, 0, 0));
            h.addView(form);
            content = UI.scroll(this, h);
        } else {
            LinearLayout v = UI.vbox(this);
            v.setPadding(pad, UI.dp(this, 20), pad, UI.dp(this, 16));
            v.setGravity(Gravity.CENTER_HORIZONTAL);
            v.addView(UI.vflex(this));
            v.addView(buildHero());
            v.addView(UI.space(this, 22));
            v.addView(form);
            v.addView(UI.vflex(this));
            v.addView(UI.centered(UI.caption(this, "© 2026 FlowLabs. Todos os direitos reservados.")));
            content = UI.scroll(this, v);
        }
        addContent(content);
        UI.animateIn(form, 2);
    }

    private LinearLayout buildHero() {
        LinearLayout hero = UI.center(this);
        View logo = Brand.logo(this, 84);
        hero.addView(logo);
        UI.popIn(logo);
        TextView t = UI.centered(UI.text(this, "Entrar", 32, Theme.text, true));
        t.setPadding(0, UI.dp(this, 20), 0, UI.dp(this, 4));
        hero.addView(t);
        hero.addView(UI.centered(UI.text(this, Flavor.ADMIN ? "Painel da equipe FlowLabs" : "Bem-vindo à " + Flavor.APP_NAME, 15, Theme.textDim, false)));
        return hero;
    }

    private LinearLayout buildForm() {
        LinearLayout col = UI.vbox(this);
        col.setLayoutParams(UI.lp(UI.MATCH, UI.WRAP));
        LinearLayout card = UI.card(this);
        int p = UI.dp(this, 22);
        card.setPadding(p, p, p, p);
        card.setBackground(UI.glass(this, 34, false));

        login = UI.input(this, "Nick ou e-mail", false);
        login.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        login.setText(Prefs.lastLogin());
        card.addView(UI.labeled(this, "Usuário", login));

        LinearLayout pr = UI.hbox(this);
        pass = UI.input(this, "Senha", true);
        pass.setImeOptions(EditorInfo.IME_ACTION_DONE);
        pass.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent ev) { doLogin(); return true; }
        });
        pass.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        pr.addView(pass);
        final FrameLayout eye = UI.iconButton(this, "eye", 52, null);
        LinearLayout.LayoutParams ep = UI.margins(UI.lp(UI.dp(this, 52), UI.dp(this, 52)), this, 10, 0, 0, 10);
        eye.setLayoutParams(ep);
        eye.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPass = !showPass;
                int sel = pass.getSelectionEnd();
                pass.setInputType(InputType.TYPE_CLASS_TEXT | (showPass ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : InputType.TYPE_TEXT_VARIATION_PASSWORD));
                pass.setSelection(Math.max(0, sel));
                ((Icon) eye.getChildAt(0)).set(showPass ? "eyeoff" : "eye", Theme.text);
            }
        });
        pr.addView(eye);
        card.addView(UI.labeled(this, "Senha", pr));

        LinearLayout opts = UI.hbox(this);
        opts.setPadding(UI.dp(this, 2), UI.dp(this, 2), 0, UI.dp(this, 4));
        TextView rl = UI.text(this, "Manter conectado", 16, Theme.text, false);
        rl.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        opts.addView(rl);
        final Toggle rem = new Toggle(this, Prefs.remember());
        rem.setLayoutParams(UI.lp(UI.dp(this, 54), UI.dp(this, 32)));
        rem.setListener(new UI.OnBool() { @Override public void on(boolean v) { Prefs.remember(v); } });
        opts.addView(rem);
        rl.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { rem.toggle(); } });
        card.addView(opts);

        error = UI.centered(UI.text(this, "", 13.5f, Theme.danger, true));
        error.setVisibility(View.GONE);
        error.setPadding(0, UI.dp(this, 6), 0, 0);
        card.addView(error);

        card.addView(UI.space(this, 12));
        btn = UI.button(this, "Entrar", null, 0, new View.OnClickListener() {
            @Override public void onClick(View v) { doLogin(); }
        });
        btnLabel = (TextView) btn.getChildAt(0);
        card.addView(btn);

        if (!Flavor.ADMIN) {
            card.addView(UI.space(this, 10));
            LinearLayout g = UI.button(this, "Continuar com Google", "google", 1, new View.OnClickListener() {
                @Override public void onClick(View v) { UI.toast(LoginActivity.this, "Login com Google em breve!"); }
            });
            g.addView(soon());
            card.addView(g);
        }
        col.addView(card);

        LinearLayout links = UI.hbox(this);
        links.setGravity(Gravity.CENTER);
        if (!Flavor.ADMIN) {
            links.addView(UI.link(this, "Criar conta", new View.OnClickListener() {
                @Override public void onClick(View v) { register(); }
            }));
            links.addView(UI.caption(this, "·"));
        }
        links.addView(UI.link(this, "Esqueci a senha", new View.OnClickListener() {
            @Override public void onClick(View v) {
                UI.alert(LoginActivity.this, "Recuperar senha", "Em breve! Por enquanto, fale com a equipe no Discord ou peça para um admin redefinir sua senha.");
            }
        }));
        col.addView(links);

        LinearLayout social = UI.hbox(this);
        social.setGravity(Gravity.CENTER);
        social.setPadding(0, UI.dp(this, 4), 0, UI.dp(this, 8));
        FrameLayout site = UI.iconButton(this, "globe", 48, new View.OnClickListener() {
            @Override public void onClick(View v) { UI.open(LoginActivity.this, cfg.siteUrl); }
        });
        FrameLayout disc = UI.iconButton(this, "discord", 48, new View.OnClickListener() {
            @Override public void onClick(View v) { UI.open(LoginActivity.this, cfg.discordUrl); }
        });
        disc.setLayoutParams(UI.margins(UI.lp(UI.dp(this, 48), UI.dp(this, 48)), this, 14, 0, 0, 0));
        social.addView(site);
        social.addView(disc);
        col.addView(social);
        return col;
    }

    private TextView soon() {
        TextView s = UI.pill(this, "EM BREVE", Theme.textDim);
        s.setTextSize(9.5f);
        LinearLayout.LayoutParams lp = UI.lp(UI.WRAP, UI.WRAP);
        lp.leftMargin = UI.dp(this, 8);
        s.setLayoutParams(lp);
        return s;
    }

    private void register() {
        if (!cfg.registerEnabled) { UI.toast(this, "Criação de conta em breve!"); return; }
        UI.prompt(this, "Criar conta", new String[]{"Nick", "E-mail", "Senha (mín. 6)"}, null, null, "Criar", new UI.OnTexts() {
            @Override public void on(final String[] v) {
                Async.run(new Async.Job<User>() {
                    @Override public User run() throws Exception { return Hub.api().register(v[0], v[1], v[2]); }
                    @Override public void ok(User u) { enter(u); }
                    @Override public void err(Exception e) { UI.alert(LoginActivity.this, "Ops", Async.msg(e)); }
                });
            }
        });
    }

    private void doLogin() {
        if (busy) return;
        busy = true;
        error.setVisibility(View.GONE);
        btnLabel.setText("Entrando…");
        btn.setAlpha(0.7f);
        final String l = login.getText().toString(), s = pass.getText().toString();
        Async.run(new Async.Job<User>() {
            @Override public User run() throws Exception {
                User u = Hub.api().login(l, s);
                if (Flavor.ADMIN && !u.isStaff()) throw new Exception("Acesso restrito à equipe Flowlabs");
                return u;
            }

            @Override public void ok(User u) {
                Prefs.lastLogin(l.trim());
                enter(u);
            }

            @Override public void err(Exception e) {
                busy = false;
                btnLabel.setText("Entrar");
                btn.setAlpha(1f);
                error.setText(Async.msg(e));
                error.setVisibility(View.VISIBLE);
                UI.shake(btn);
            }
        });
    }

    private void enter(User u) {
        Hub.user(u);
        Prefs.sessionUserId(Prefs.remember() ? u.id : null);
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
