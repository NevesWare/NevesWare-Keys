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
        int pad = UI.dp(this, wide ? 40 : 22);
        LinearLayout form = buildForm();
        View content;
        if (wide) {
            LinearLayout h = UI.hbox(this);
            h.setPadding(pad, pad, pad, pad);
            h.setGravity(Gravity.CENTER);
            LinearLayout hero = buildHero(true);
            hero.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            h.addView(hero);
            form.setLayoutParams(UI.margins(UI.lp(Math.min(UI.dp(this, 440), getResources().getDisplayMetrics().widthPixels / 2), UI.WRAP), this, 24, 0, 0, 0));
            h.addView(form);
            content = UI.scroll(this, h);
        } else {
            LinearLayout v = UI.vbox(this);
            v.setPadding(pad, UI.dp(this, 36), pad, pad);
            v.setGravity(Gravity.CENTER_HORIZONTAL);
            v.addView(buildHero(false));
            v.addView(UI.space(this, 26));
            v.addView(form);
            content = UI.scroll(this, v);
        }
        addContent(content);
        UI.animateIn(form, 2);
    }

    private LinearLayout buildHero(boolean wide) {
        LinearLayout hero = UI.vbox(this);
        hero.setGravity(wide ? Gravity.START : Gravity.CENTER_HORIZONTAL);
        View logo = Brand.logo(this, wide ? 84 : 76);
        hero.addView(logo);
        UI.popIn(logo);
        TextView t = UI.text(this, Flavor.APP_NAME, wide ? 34 : 28, Theme.text, true);
        t.setPadding(0, UI.dp(this, 18), 0, UI.dp(this, 6));
        hero.addView(t);
        TextView s = UI.body(this, Flavor.ADMIN ? "Painel de controle da equipe Flowlabs." : "Scripts, projetos e ferramentas para criadores. Tudo num só lugar.");
        s.setGravity(wide ? Gravity.START : Gravity.CENTER);
        hero.addView(s);
        if (wide) {
            hero.addView(UI.space(this, 22));
            String[][] feats = Flavor.ADMIN
                    ? new String[][]{{"store", "Gerencie a loja e os preços"}, {"users", "Contas, saldos e permissões"}, {"power", "Manutenção e atualizações"}}
                    : new String[][]{{"store", "Loja com Flow Coins"}, {"chat", "Chat global e suporte"}, {"key", "Códigos de resgate e VIP"}};
            int i = 3;
            for (String[] f : feats) {
                LinearLayout r = UI.hbox(this);
                r.addView(UI.iconTile(this, f[0], Theme.accent, 36));
                TextView ft = UI.text(this, f[1], 15, Theme.text, true);
                ft.setPadding(UI.dp(this, 12), 0, 0, 0);
                r.addView(ft);
                r.setLayoutParams(UI.margins(UI.lp(UI.WRAP, UI.WRAP), this, 0, 0, 0, 10));
                hero.addView(r);
                UI.animateIn(r, i++);
            }
        }
        return hero;
    }

    private LinearLayout buildForm() {
        LinearLayout card = UI.card(this);
        int p = UI.dp(this, 22);
        card.setPadding(p, p, p, p);
        card.setBackground(UI.glass(this, 28, false));
        card.setLayoutParams(UI.lp(UI.MATCH, UI.WRAP));

        card.addView(UI.h2(this, "Entrar"));
        TextView sub = UI.caption(this, "Use seu nick ou e-mail e sua senha");
        sub.setPadding(0, UI.dp(this, 4), 0, UI.dp(this, 18));
        card.addView(sub);

        login = UI.input(this, "Nick ou e-mail", false);
        login.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        login.setText(Prefs.lastLogin());
        card.addView(login);

        FrameLayout pf = new FrameLayout(this);
        pass = UI.input(this, "Senha", true);
        pass.setPadding(UI.dp(this, 16), UI.dp(this, 13), UI.dp(this, 52), UI.dp(this, 13));
        pass.setImeOptions(EditorInfo.IME_ACTION_DONE);
        pass.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent ev) { doLogin(); return true; }
        });
        pf.addView(pass);
        final Icon eye = new Icon(this, "eye", Theme.textFaint);
        FrameLayout.LayoutParams ep = new FrameLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22), Gravity.END | Gravity.CENTER_VERTICAL);
        ep.rightMargin = UI.dp(this, 16);
        ep.bottomMargin = UI.dp(this, 5);
        eye.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPass = !showPass;
                int sel = pass.getSelectionEnd();
                pass.setInputType(InputType.TYPE_CLASS_TEXT | (showPass ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : InputType.TYPE_TEXT_VARIATION_PASSWORD));
                pass.setSelection(Math.max(0, sel));
                eye.set(showPass ? "eyeoff" : "eye", Theme.textFaint);
            }
        });
        pf.addView(eye, ep);
        card.addView(pf);

        LinearLayout opts = UI.hbox(this);
        final Toggle rem = new Toggle(this, Prefs.remember());
        rem.setLayoutParams(UI.lp(UI.dp(this, 40), UI.dp(this, 24)));
        rem.setListener(new UI.OnBool() { @Override public void on(boolean v) { Prefs.remember(v); } });
        opts.addView(rem);
        TextView rl = UI.text(this, "Lembrar de mim", 13.5f, Theme.textDim, false);
        rl.setPadding(UI.dp(this, 10), 0, 0, 0);
        rl.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { rem.toggle(); } });
        opts.addView(rl);
        opts.addView(UI.flex(this));
        opts.addView(UI.link(this, "Esqueci a senha", new View.OnClickListener() {
            @Override public void onClick(View v) {
                UI.alert(LoginActivity.this, "Recuperar senha", "Em breve! Por enquanto, fale com a equipe no Discord ou peça para um admin redefinir sua senha.");
            }
        }));
        card.addView(opts);

        error = UI.text(this, "", 13.5f, Theme.danger, true);
        error.setVisibility(View.GONE);
        error.setPadding(UI.dp(this, 4), UI.dp(this, 8), 0, 0);
        card.addView(error);

        card.addView(UI.space(this, 14));
        btn = UI.button(this, "Entrar", null, 0, new View.OnClickListener() {
            @Override public void onClick(View v) { doLogin(); }
        });
        btnLabel = (TextView) btn.getChildAt(0);
        card.addView(btn);

        if (!Flavor.ADMIN) {
            LinearLayout orRow = UI.hbox(this);
            orRow.setPadding(0, UI.dp(this, 14), 0, UI.dp(this, 14));
            View l1 = UI.divider(this); l1.setLayoutParams(UI.lp(0, UI.dp(this, 1), 1f));
            View l2 = UI.divider(this); l2.setLayoutParams(UI.lp(0, UI.dp(this, 1), 1f));
            orRow.addView(l1); orRow.addView(UI.caption(this, "  ou  ")); orRow.addView(l2);
            card.addView(orRow);

            LinearLayout g = UI.button(this, "Continuar com Google", "google", 1, new View.OnClickListener() {
                @Override public void onClick(View v) { UI.toast(LoginActivity.this, "Login com Google em breve!"); }
            });
            g.addView(soon());
            card.addView(g);

            LinearLayout reg = UI.hbox(this);
            reg.setGravity(Gravity.CENTER);
            reg.setPadding(0, UI.dp(this, 10), 0, 0);
            reg.addView(UI.caption(this, "Não tem conta?"));
            reg.addView(UI.link(this, "Criar conta", new View.OnClickListener() {
                @Override public void onClick(View v) { register(); }
            }));
            reg.addView(soon());
            card.addView(reg);
        }

        LinearLayout links = UI.hbox(this);
        links.setPadding(0, UI.dp(this, 14), 0, 0);
        LinearLayout site = UI.button(this, "Site", "globe", 1, new View.OnClickListener() {
            @Override public void onClick(View v) { UI.open(LoginActivity.this, cfg.siteUrl); }
        });
        site.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout disc = UI.button(this, "Discord", "discord", 1, new View.OnClickListener() {
            @Override public void onClick(View v) { UI.open(LoginActivity.this, cfg.discordUrl); }
        });
        disc.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), this, 10, 0, 0, 0));
        links.addView(site);
        links.addView(disc);
        card.addView(links);

        TextView ver = UI.caption(this, "v" + Hub.versionName() + (Flavor.ADMIN ? " • Admin" : ""));
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, UI.dp(this, 14), 0, 0);
        card.addView(ver);
        return card;
    }

    private TextView soon() {
        TextView s = UI.pill(this, "EM BREVE", Theme.accent);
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
