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

import java.util.ArrayList;
import java.util.List;

/** Ajustes em blocos: tudo visível numa tela só. */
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
        prof.setBackground(UI.ripple(host, UI.glass(host, 30, true), 30));
        LinearLayout pr = UI.hbox(host);
        Avatar av = new Avatar(host).set(u.nick, u.avatarPath).ring("user".equals(u.role) ? 0 : UI.roleColor(u.role));
        av.setLayoutParams(UI.lp(UI.dp(host, 56), UI.dp(host, 56)));
        pr.addView(av);
        LinearLayout pt = UI.vbox(host);
        pt.setPadding(UI.dp(host, 14), 0, 0, 0);
        pt.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout nl = UI.hbox(host);
        nl.addView(UI.ellipsize(UI.text(host, u.nick, 19, Theme.text, true), 1));
        TextView role = UI.pill(host, UI.roleLabel(u.role), UI.roleColor(u.role) == Theme.textFaint ? Theme.textDim : UI.roleColor(u.role));
        ((LinearLayout.LayoutParams) role.getLayoutParams()).leftMargin = UI.dp(host, 8);
        nl.addView(role);
        pt.addView(nl);
        pt.addView(UI.ellipsize(UI.caption(host, u.email == null || u.email.isEmpty() ? "Sem e-mail" : u.email), 1));
        pr.addView(pt);
        pr.addView(UI.icon(host, "next", Theme.textFaint, 18));
        prof.addView(pr);
        prof.setOnClickListener(go(new SettingsPages.Profile()));
        root.addView(prof);
        UI.animateIn(prof, 0);

        List<View> tiles = new ArrayList<View>();
        tiles.add(Cards.miniTile(host, "user", "Perfil", go(new SettingsPages.Profile())));
        tiles.add(Cards.miniTile(host, "lock", "Conta", go(new SettingsPages.Account())));
        if (!Flavor.ADMIN) {
            tiles.add(Cards.miniTile(host, "wallet", "Carteira", go(new SettingsPages.Wallet())));
            tiles.add(Cards.miniTile(host, "key", "Resgatar", new View.OnClickListener() {
                @Override public void onClick(View v) { Cards.redeem(host, host.reloader()); }
            }));
        }
        tiles.add(Cards.miniTile(host, "palette", "Aparência", go(new SettingsPages.Appearance())));
        tiles.add(Cards.miniTile(host, "sparkle", "Animações", go(new SettingsPages.Animations())));
        tiles.add(Cards.miniTile(host, "monitor", "Tela", go(new SettingsPages.Display())));
        tiles.add(Cards.miniTile(host, "phone", "Aparelho", go(new SettingsPages.Compat())));
        tiles.add(Cards.miniTile(host, "trash", "Limpar cache", new View.OnClickListener() {
            @Override public void onClick(View v) { UI.toast(host, SettingsPages.clearCache(host)); }
        }));
        tiles.add(Cards.miniTile(host, "globe", "Site", new View.OnClickListener() {
            @Override public void onClick(View v) { UI.open(host, cfg.siteUrl); }
        }));
        tiles.add(Cards.miniTile(host, "discord", "Discord", new View.OnClickListener() {
            @Override public void onClick(View v) { UI.open(host, cfg.discordUrl); }
        }));
        tiles.add(Cards.miniTile(host, "info", "Sobre", go(new SettingsPages.About())));
        root.addView(UI.space(host, 4));
        root.addView(UI.grid(host, tiles, host.wide() ? 6 : 3, 10));
        for (int i = 0; i < tiles.size(); i++) UI.animateIn(tiles.get(i), i + 1);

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
