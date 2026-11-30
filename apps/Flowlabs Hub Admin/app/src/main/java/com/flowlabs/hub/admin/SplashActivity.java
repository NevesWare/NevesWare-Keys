package com.flowlabs.hub.admin;

import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.core.Prefs;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/** Abertura: carrega config, verifica manutenção/atualização e restaura a sessão. */
public class SplashActivity extends BaseActivity {

    private static class Boot { AppConfig cfg; User user; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        showLogo();
        final long start = System.currentTimeMillis();
        Async.run(new Async.Job<Boot>() {
            @Override public Boot run() throws Exception {
                Boot r = new Boot();
                r.cfg = Hub.api().getConfig();
                String uid = Prefs.sessionUserId();
                if (uid != null) {
                    try {
                        User u = Hub.api().getUser(uid);
                        if (!u.banned && (!Flavor.ADMIN || u.isStaff())) r.user = u;
                    } catch (Exception ignored) {}
                }
                return r;
            }

            @Override public void ok(final Boot r) {
                long wait = Math.max(0, Theme.dur(1100) - (System.currentTimeMillis() - start));
                Async.later(new Runnable() { @Override public void run() { decide(r); } }, wait);
            }

            @Override public void err(Exception e) { showError(Async.msg(e)); }
        });
    }

    private void showLogo() {
        LinearLayout box = UI.vbox(this);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = UI.dp(this, 24);
        box.setPadding(p, p, p, UI.dp(this, 28));
        box.addView(UI.vflex(this));
        View logo = Brand.logo(this, 112);
        box.addView(logo);
        TextView t = UI.centered(UI.text(this, Flavor.APP_NAME, 32, Theme.text, true));
        t.setLetterSpacing(0.02f);
        t.setPadding(0, UI.dp(this, 26), 0, UI.dp(this, 6));
        box.addView(t);
        TextView s = UI.centered(UI.text(this, Flavor.ADMIN ? "Painel da equipe FlowLabs" : "Scripts, projetos e ferramentas para criadores",
                15, Theme.textDim, false));
        box.addView(s);
        box.addView(UI.vflex(this));
        box.addView(UI.centered(UI.caption(this, "versão " + Hub.versionName())));
        TextView copy = UI.centered(UI.caption(this, "© 2026 FlowLabs. Todos os direitos reservados."));
        copy.setPadding(0, UI.dp(this, 6), 0, 0);
        box.addView(copy);
        addContent(box);
        UI.popIn(logo);
        UI.animateIn(t, 2);
        UI.animateIn(s, 3);
    }

    private void decide(Boot r) {
        if (r.user == null) Hub.logout(); else Hub.user(r.user);
        boolean staff = r.user != null && r.user.isStaff();
        if (r.cfg.maintenance && !Flavor.ADMIN && !staff) { showMaintenance(r.cfg); return; }
        if (r.cfg.latestVersionCode > Hub.versionCode() && !Flavor.ADMIN) { showUpdate(r.cfg, r.user); return; }
        proceed(r.user);
    }

    private void proceed(User u) {
        if (isFinishing()) return;
        startActivity(new Intent(this, u != null ? MainActivity.class : LoginActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private void showMaintenance(final AppConfig cfg) {
        setupChrome();
        LinearLayout box = UI.vbox(this);
        box.setGravity(Gravity.CENTER);
        int p = UI.dp(this, 24);
        box.setPadding(p, p, p, p);
        LinearLayout card = UI.card(this);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(p, p, p, p);
        card.addView(UI.iconTile(this, "wrench", Theme.warn, 72));
        TextView t = UI.h2(this, "Em manutenção");
        t.setPadding(0, UI.dp(this, 16), 0, UI.dp(this, 6));
        card.addView(t);
        TextView m = UI.body(this, cfg.maintenanceMsg);
        m.setGravity(Gravity.CENTER);
        card.addView(m);
        card.addView(UI.space(this, 20));
        card.addView(UI.button(this, "Tentar novamente", "refresh", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { recreate(); }
        }));
        card.addView(UI.space(this, 8));
        card.addView(UI.button(this, "Discord da Flowlabs", "discord", 1, new View.OnClickListener() {
            @Override public void onClick(View v) { UI.open(SplashActivity.this, cfg.discordUrl); }
        }));
        card.setLayoutParams(UI.lp(Math.min(getResources().getDisplayMetrics().widthPixels - 2 * p, UI.dp(this, 460)), UI.WRAP));
        box.addView(card);
        addContent(box);
        UI.animateIn(card, 0);
    }

    private void showUpdate(final AppConfig cfg, final User u) {
        String msg = "Versão " + cfg.latestVersionName + " disponível (você tem a " + Hub.versionName() + ").";
        if (cfg.changelog != null && !cfg.changelog.isEmpty()) msg += "\n\nNovidades:\n" + cfg.changelog;
        if (cfg.forceUpdate) msg += "\n\nEsta atualização é obrigatória.";
        Dialog d = UI.dialog(this, "Nova atualização", msg, null, "Baixar", new Runnable() {
            @Override public void run() {
                UI.open(SplashActivity.this, cfg.apkUrl);
                if (!cfg.forceUpdate) proceed(u);
                else Async.later(new Runnable() { @Override public void run() { showUpdate(cfg, u); } }, 600);
            }
        }, cfg.forceUpdate ? null : "Depois", false);
        d.setCancelable(false);
        if (!cfg.forceUpdate) {
            d.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override public void onDismiss(DialogInterface x) { proceed(u); }
            });
        }
    }

    private void showError(String msg) {
        setupChrome();
        LinearLayout box = UI.vbox(this);
        box.setGravity(Gravity.CENTER);
        box.addView(UI.empty(this, "info", "Não foi possível conectar", msg));
        LinearLayout btn = UI.button(this, "Tentar novamente", "refresh", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { recreate(); }
        });
        btn.setLayoutParams(UI.lp(UI.WRAP, UI.WRAP));
        box.addView(btn);
        addContent(box);
    }
}
