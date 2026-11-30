package com.flowlabs.hub.admin.pages;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.Flavor;
import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.ui.Avatar;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/** Tela de configurações principal. */
public class SettingsPage extends Page {

    private AppConfig cfg = new AppConfig();

    @Override public String title() { return "Ajustes"; }

    private View.OnClickListener go(final Page p) {
        return new View.OnClickListener() { @Override public void onClick(View v) { host.push(p); } };
    }

    @Override public View build() {
        User u = Hub.user();
        LinearLayout root = UI.vbox(host);
        Async.run(new Async.Job<AppConfig>() {
            @Override public AppConfig run() throws Exception { return Hub.api().getConfig(); }
            @Override public void ok(AppConfig c) { cfg = c; }
            @Override public void err(Exception e) {}
        });

        LinearLayout prof = UI.card(host);
        prof.setBackground(UI.ripple(host, UI.glass(host, 22, false), 22));
        LinearLayout pr = UI.hbox(host);
        Avatar av = new Avatar(host).set(u.nick, u.avatarPath);
        av.setLayoutParams(UI.lp(UI.dp(host, 60), UI.dp(host, 60)));
        pr.addView(av);
        LinearLayout pt = UI.vbox(host);
        pt.setPadding(UI.dp(host, 14), 0, 0, 0);
        pt.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout nl = UI.hbox(host);
        nl.addView(UI.h2(host, u.nick));
        TextView role = UI.pill(host, UI.roleLabel(u.role), UI.roleColor(u.role));
        ((LinearLayout.LayoutParams) role.getLayoutParams()).leftMargin = UI.dp(host, 8);
        nl.addView(role);
        pt.addView(nl);
        pt.addView(UI.caption(host, u.email == null || u.email.isEmpty() ? "Sem e-mail" : u.email));
        pr.addView(pt);
        pr.addView(UI.icon(host, "edit", Theme.textFaint, 20));
        prof.addView(pr);
        prof.setOnClickListener(go(new SettingsPages.Profile()));
        root.addView(prof);
        UI.animateIn(prof, 0);

        root.addView(UI.section(host, "Conta"));
        LinearLayout acc = UI.card(host);
        acc.addView(UI.row(host, "user", "Perfil", "Foto, nick e bio", go(new SettingsPages.Profile())));
        acc.addView(UI.row(host, "lock", "Conta e segurança", "E-mail, senha e sessão", go(new SettingsPages.Account())));
        if (!Flavor.ADMIN) {
            acc.addView(UI.row(host, "wallet", "Carteira", UI.coins(u.balance) + " Flow Coins • códigos • histórico", go(new SettingsPages.Wallet())));
            acc.addView(UI.row(host, "key", "Resgatar código", "Ganhe moedas e VIP com keys", new View.OnClickListener() {
                @Override public void onClick(View v) { Cards.redeem(host, host.reloader()); }
            }));
        }
        root.addView(acc);

        root.addView(UI.section(host, "Personalização"));
        LinearLayout look = UI.card(host);
        look.addView(UI.row(host, "palette", "Aparência", "Tema, cor de destaque e vidro", go(new SettingsPages.Appearance())));
        look.addView(UI.row(host, "sparkle", "Animações", "Velocidade, fundo animado", go(new SettingsPages.Animations())));
        look.addView(UI.row(host, "monitor", "Tela e área de trabalho", "Retrato, paisagem e modo desktop", go(new SettingsPages.Display())));
        root.addView(look);

        root.addView(UI.section(host, "Aparelho"));
        LinearLayout dev = UI.card(host);
        dev.addView(UI.row(host, "phone", "Compatibilidade do aparelho", "Verifique e otimize o desempenho", go(new SettingsPages.Compat())));
        dev.addView(UI.row(host, "trash", "Limpar cache", "Remove fotos antigas e arquivos temporários", new View.OnClickListener() {
            @Override public void onClick(View v) { UI.toast(host, SettingsPages.clearCache(host)); }
        }));
        root.addView(dev);

        root.addView(UI.section(host, "Flowlabs"));
        LinearLayout fl = UI.card(host);
        fl.addView(UI.row(host, "globe", "Site da Flowlabs", "Em breve", new View.OnClickListener() {
            @Override public void onClick(View v) { UI.open(host, cfg.siteUrl); }
        }));
        fl.addView(UI.row(host, "discord", "Discord da Flowlabs", "Em breve", new View.OnClickListener() {
            @Override public void onClick(View v) { UI.open(host, cfg.discordUrl); }
        }));
        fl.addView(UI.row(host, "info", "Sobre e atualizações", "Versão " + Hub.versionName(), go(new SettingsPages.About())));
        root.addView(fl);

        root.addView(UI.space(host, 6));
        root.addView(UI.button(host, "Sair da conta", "logout", 2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                UI.confirm(host, "Sair", "Deseja sair da sua conta?", "Sair", true, new Runnable() {
                    @Override public void run() { host.logout(); }
                });
            }
        }));
        return root;
    }
}
