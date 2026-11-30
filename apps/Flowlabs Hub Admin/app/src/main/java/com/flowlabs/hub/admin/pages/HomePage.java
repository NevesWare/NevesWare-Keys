package com.flowlabs.hub.admin.pages;

import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.LocalBackend;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.Notice;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.core.Models.Ticket;
import com.flowlabs.hub.admin.core.Models.Txn;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.ui.Icon;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

public class HomePage extends Page {

    private static class Data {
        AppConfig cfg; List<Notice> notices; List<StoreItem> items; List<String> owned; List<Txn> txns; List<Ticket> tickets;
    }

    @Override public String title() { return "Início"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        root.addView(hero());
        final LinearLayout body = UI.vbox(host);
        root.addView(body);
        final String uid = Hub.user().id;
        Async.run(new Async.Job<Data>() {
            @Override public Data run() throws Exception {
                Data d = new Data();
                d.cfg = Hub.api().getConfig();
                d.notices = Hub.api().notices();
                d.items = Hub.api().listItems(false);
                d.owned = Hub.api().purchasedIds(uid);
                d.txns = Hub.api().transactions(uid);
                d.tickets = Hub.api().tickets(uid);
                return d;
            }
            @Override public void ok(Data d) { fill(body, d); }
        });
        return root;
    }

    private View hero() {
        User u = Hub.user();
        LinearLayout card = UI.card(host);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Theme.alpha(Theme.accent, 0.85f), Theme.alpha(Theme.accent2, 0.75f)});
        g.setCornerRadius(UI.dp(host, 26));
        card.setBackground(g);
        int p = UI.dp(host, 20);
        card.setPadding(p, p, p, p);

        LinearLayout top = UI.hbox(host);
        TextView l = UI.text(host, "Seu saldo", 13.5f, 0xDDFFFFFF, true);
        l.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        top.addView(l);
        top.addView(UI.pill(host, UI.roleLabel(u.role), 0xFFFFFFFF));
        card.addView(top);

        LinearLayout bal = UI.hbox(host);
        bal.setPadding(0, UI.dp(host, 6), 0, UI.dp(host, 4));
        bal.addView(UI.icon(host, "coin", 0xFFFFFFFF, 28));
        TextView v = UI.text(host, UI.coins(u.balance), 34, 0xFFFFFFFF, true);
        v.setPadding(UI.dp(host, 10), 0, UI.dp(host, 6), 0);
        bal.addView(v);
        bal.addView(UI.text(host, "Flow Coins", 14, 0xCCFFFFFF, false));
        card.addView(bal);
        if ("vip".equals(u.role) && u.vipUntil > 0) {
            card.addView(UI.text(host, "VIP até " + UI.date(u.vipUntil), 12.5f, 0xDDFFFFFF, true));
        }
        card.addView(UI.space(host, 14));

        LinearLayout btns = UI.hbox(host);
        LinearLayout store = whiteButton("Loja", "store", new View.OnClickListener() {
            @Override public void onClick(View x) { host.selectTab("store"); }
        });
        store.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout code = whiteButton("Resgatar código", "key", new View.OnClickListener() {
            @Override public void onClick(View x) { Cards.redeem(host, host.reloader()); }
        });
        code.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1.4f), host, 10, 0, 0, 0));
        btns.addView(store);
        btns.addView(code);
        card.addView(btns);
        UI.animateIn(card, 0);
        return card;
    }

    private LinearLayout whiteButton(String label, String icon, View.OnClickListener click) {
        LinearLayout b = UI.button(host, label, icon, 1, click);
        b.setBackground(UI.ripple(host, UI.solid(host, 0x33FFFFFF, 16), 16));
        ((Icon) b.getChildAt(0)).setColor(0xFFFFFFFF);
        TextView t = (TextView) b.getChildAt(1);
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(13.5f);
        return b;
    }

    private View dailyCard(AppConfig cfg) {
        User u = Hub.user();
        LinearLayout card = UI.card(host);
        LinearLayout r = UI.hbox(host);
        r.addView(UI.iconTile(host, "sparkle", Theme.warn, 46));
        LinearLayout t = UI.vbox(host);
        t.setPadding(UI.dp(host, 14), 0, UI.dp(host, 10), 0);
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        t.addView(UI.h3(host, "Recompensa diária"));
        long next = u.lastDaily + LocalBackend.DAILY_INTERVAL;
        boolean ready = System.currentTimeMillis() >= next;
        String sub;
        if (ready) sub = "Ganhe " + UI.coins(cfg.dailyReward) + " Flow Coins agora";
        else {
            long ms = next - System.currentTimeMillis();
            sub = "Volte em " + (ms / 3600000L) + "h " + ((ms / 60000L) % 60) + "min";
        }
        t.addView(UI.caption(host, sub));
        r.addView(t);
        LinearLayout b = UI.button(host, ready ? "Pegar" : "Aguarde", null, ready ? 0 : 1, new View.OnClickListener() {
            @Override public void onClick(View v) { Cards.daily(host, host.reloader()); }
        });
        b.setLayoutParams(UI.lp(UI.WRAP, UI.WRAP));
        if (!ready) b.setAlpha(0.6f);
        r.addView(b);
        card.addView(r);
        return card;
    }

    private void fill(LinearLayout body, Data d) {
        if (d.cfg.dailyReward > 0) {
            View dc = dailyCard(d.cfg);
            body.addView(dc);
            UI.animateIn(dc, 1);
        }

        int open = 0;
        for (Ticket t : d.tickets) if (!Ticket.CLOSED.equals(t.status)) open++;
        List<View> stats = new ArrayList<View>();
        stats.add(Cards.stat(host, "library", "Meus itens", String.valueOf(d.owned.size()), Theme.accent));
        stats.add(Cards.stat(host, "support", "Tickets abertos", String.valueOf(open), Theme.info));
        stats.add(Cards.stat(host, "store", "Na loja", String.valueOf(d.items.size()), Theme.success));
        body.addView(UI.grid(host, stats, 3, 10));

        if (!d.notices.isEmpty()) {
            body.addView(UI.section(host, "Avisos"));
            int i = 1;
            for (Notice n : d.notices) {
                if (i > 4) break;
                View c = Cards.notice(host, n);
                body.addView(c);
                UI.animateIn(c, i++);
            }
        }

        List<StoreItem> feat = new ArrayList<StoreItem>();
        for (StoreItem it : d.items) if (it.featured) feat.add(it);
        if (!feat.isEmpty()) {
            body.addView(UI.section(host, "Destaques"));
            HorizontalScrollView hs = new HorizontalScrollView(host);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout row = UI.hbox(host);
            for (final StoreItem it : feat) {
                LinearLayout c = Cards.item(host, it, d.owned.contains(it.id), new View.OnClickListener() {
                    @Override public void onClick(View v) { host.push(new ItemDetailPage(it.id)); }
                });
                c.setLayoutParams(UI.margins(UI.lp(UI.dp(host, 250), UI.WRAP), host, 0, 0, 10, 0));
                row.addView(c);
            }
            hs.addView(row);
            body.addView(hs);
        }

        body.addView(UI.section(host, "Atividade recente"));
        LinearLayout act = UI.card(host);
        if (d.txns.isEmpty()) act.addView(UI.caption(host, "Nenhuma movimentação ainda."));
        for (int i = 0; i < Math.min(5, d.txns.size()); i++) act.addView(Cards.txn(host, d.txns.get(i)));
        if (d.txns.size() > 5) act.addView(UI.link(host, "Ver carteira completa", new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new SettingsPages.Wallet()); }
        }));
        body.addView(act);
    }
}
