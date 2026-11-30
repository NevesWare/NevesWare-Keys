package com.flowlabs.hub.admin.pages;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.LocalBackend;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.Notice;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/** Início: saldo, acesso rápido em blocos e avisos — tudo numa tela só. */
public class HomePage extends Page {

    @Override public String title() { return "Início"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        root.addView(balanceCard());
        final LinearLayout carouselBox = UI.vbox(host);
        root.addView(carouselBox);

        root.addView(UI.section(host, "Acesso rápido"));
        final TextView[] dailySub = new TextView[1];
        List<View> tiles = new ArrayList<View>();
        tiles.add(Cards.tile(host, "store", "Loja", "Scripts, projetos e mais", new View.OnClickListener() {
            @Override public void onClick(View v) { host.selectTab("store"); }
        }));
        tiles.add(Cards.tile(host, "key", "Resgatar código", "Moedas e VIP", new View.OnClickListener() {
            @Override public void onClick(View v) { Cards.redeem(host, host.reloader()); }
        }));
        LinearLayout daily = Cards.tile(host, "sparkle", "Recompensa diária", dailyText(50), new View.OnClickListener() {
            @Override public void onClick(View v) { Cards.daily(host, host.reloader()); }
        });
        dailySub[0] = (TextView) daily.getChildAt(2);
        tiles.add(daily);
        tiles.add(Cards.tile(host, "support", "Suporte", "Fale com a equipe", new View.OnClickListener() {
            @Override public void onClick(View v) { host.selectTab("support"); }
        }));
        root.addView(UI.grid(host, tiles, host.wide() ? 4 : 2, 12));
        for (int i = 0; i < tiles.size(); i++) UI.animateIn(tiles.get(i), i + 1);

        // avisos: quantos couberem
        final int fitNoCarousel = Math.min(3, (host.contentHeightDp() - (host.wide() ? 330 : 470)) / 56);
        final TextView sec = UI.section(host, "Avisos");
        final LinearLayout box = UI.card(host);
        box.setPadding(UI.dp(host, 14), UI.dp(host, 8), UI.dp(host, 14), UI.dp(host, 8));
        root.addView(sec);
        root.addView(box);
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception { return new Object[]{Hub.api().notices(), Hub.api().getConfig(), Hub.api().listItems(false)}; }
            @SuppressWarnings("unchecked")
            @Override public void ok(Object[] r) {
                List<Notice> ns = (List<Notice>) r[0];
                AppConfig cfg = (AppConfig) r[1];
                List<com.flowlabs.hub.admin.core.Models.StoreItem> feat = new ArrayList<com.flowlabs.hub.admin.core.Models.StoreItem>();
                for (com.flowlabs.hub.admin.core.Models.StoreItem it : (List<com.flowlabs.hub.admin.core.Models.StoreItem>) r[2])
                    if (it.featured || !it.badge.isEmpty()) feat.add(it);
                int fit = fitNoCarousel;
                if (!feat.isEmpty() && (fitNoCarousel >= 2 || host.wide())) {
                    Carousel cs = new Carousel(host, feat);
                    cs.setLayoutParams(UI.margins(UI.lp(UI.MATCH, UI.WRAP), host, 0, 0, 0, 4));
                    carouselBox.addView(cs);
                    UI.animateIn(cs, 1);
                    fit = fitNoCarousel - 2;
                }
                if (fit <= 0) { sec.setVisibility(View.GONE); box.setVisibility(View.GONE); }
                if (cfg.dailyReward <= 0) dailySub[0].setText("Indisponível no momento");
                else dailySub[0].setText(dailyText(cfg.dailyReward));
                if (ns.isEmpty()) { box.addView(UI.caption(host, "Nenhum aviso por enquanto.")); return; }
                for (int i = 0; i < Math.min(fit, ns.size()); i++) {
                    if (i > 0) box.addView(UI.divider(host));
                    final Notice n = ns.get(i);
                    LinearLayout row = Cards.noticeRow(host, n);
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) { UI.alert(host, n.title, n.body); }
                    });
                    box.addView(row);
                }
            }
        });
        return root;
    }

    private String dailyText(long amount) {
        long next = Hub.user().lastDaily + LocalBackend.DAILY_INTERVAL;
        long ms = next - System.currentTimeMillis();
        if (ms <= 0) return "Toque para ganhar +" + UI.coins(amount) + " FC";
        return "Volte em " + (ms / 3600000L) + "h " + ((ms / 60000L) % 60) + "min";
    }

    private View balanceCard() {
        User u = Hub.user();
        LinearLayout card = UI.card(host);
        card.setBackground(UI.glass(host, 30, true));
        int p = UI.dp(host, 20);
        card.setPadding(p, UI.dp(host, 18), p, UI.dp(host, 18));
        LinearLayout top = UI.hbox(host);
        TextView l = UI.text(host, "Seu saldo", 14, Theme.textDim, false);
        l.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        top.addView(l);
        top.addView(UI.pill(host, UI.roleLabel(u.role), UI.roleColor(u.role) == Theme.textFaint ? Theme.textDim : UI.roleColor(u.role)));
        card.addView(top);
        LinearLayout bal = UI.hbox(host);
        bal.setPadding(0, UI.dp(host, 6), 0, 0);
        bal.addView(UI.icon(host, "coin", Theme.warn, 28));
        TextView v = UI.text(host, UI.coins(u.balance), 36, Theme.text, true);
        com.flowlabs.hub.admin.ui.Fx.countUp(v, u.balance);
        v.setPadding(UI.dp(host, 10), 0, UI.dp(host, 8), 0);
        bal.addView(v);
        bal.addView(UI.text(host, "Flow Coins", 14, Theme.textDim, false));
        bal.addView(UI.flex(host));
        View wallet = UI.iconButton(host, "wallet", 44, new View.OnClickListener() {
            @Override public void onClick(View x) { host.push(new SettingsPages.Wallet()); }
        });
        bal.addView(wallet);
        View buy = UI.fab(host, "plus", 44, new View.OnClickListener() {
            @Override public void onClick(View x) { host.push(new CoinShopPage()); }
        });
        LinearLayout.LayoutParams bl = UI.lp(UI.dp(host, 44), UI.dp(host, 44));
        bl.leftMargin = UI.dp(host, 8);
        buy.setLayoutParams(bl);
        bal.addView(buy);
        card.addView(bal);
        if ("vip".equals(u.role) && u.vipUntil > 0) {
            TextView vip = UI.caption(host, "VIP até " + UI.date(u.vipUntil));
            vip.setPadding(0, UI.dp(host, 4), 0, 0);
            card.addView(vip);
        }
        UI.animateIn(card, 0);
        return card;
    }
}
