package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.LinearLayout;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.Code;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.core.Models.Ticket;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.pages.Cards;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/** Visão geral numa tela só: status, números e atalhos. */
public class DashboardPage extends Page {

    private static class Data { AppConfig cfg; List<User> users; List<StoreItem> items; List<Ticket> tickets; List<Code> codes; int reports; int openOrders; long revenueCents; }

    @Override public String title() { return "Painel"; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        root.addView(UI.caption(host, "Carregando…"));
        Async.run(new Async.Job<Data>() {
            @Override public Data run() throws Exception {
                Data d = new Data();
                d.cfg = Hub.api().getConfig();
                d.users = Hub.api().listUsers();
                d.items = Hub.api().listItems(true);
                d.tickets = Hub.api().tickets(null);
                d.codes = Hub.api().listCodes();
                int pend = 0;
                for (com.flowlabs.hub.admin.core.Models.Report r : Hub.api().reports()) if (!r.resolved) pend++;
                d.reports = pend;
                for (com.flowlabs.hub.admin.core.Models.Order o : Hub.api().orders(null)) {
                    if (o.open()) d.openOrders++;
                    if (com.flowlabs.hub.admin.core.Models.Order.APPROVED.equals(o.status)) d.revenueCents += o.totalCents;
                }
                return d;
            }
            @Override public void ok(Data d) { root.removeAllViews(); fill(root, d); }
        });
        return root;
    }

    private View.OnClickListener tab(final String id) {
        return new View.OnClickListener() { @Override public void onClick(View v) { host.selectTab(id); } };
    }

    private void fill(LinearLayout root, final Data d) {
        long sales = 0, revenue = 0, coins = 0;
        for (StoreItem it : d.items) { sales += it.sales; revenue += it.sales * it.price; }
        int vips = 0;
        for (User u : d.users) { coins += u.balance; if (Models.ROLE_VIP.equals(u.role)) vips++; }
        int open = 0;
        for (Ticket t : d.tickets) if (!Ticket.CLOSED.equals(t.status)) open++;
        int redeemed = 0, active = 0;
        for (Code c : d.codes) { redeemed += c.uses; if (c.active && !c.expired() && !c.exhausted()) active++; }

        LinearLayout st = UI.card(host);
        st.setBackground(UI.glass(host, 30, true));
        st.setPadding(UI.dp(host, 12), UI.dp(host, 6), UI.dp(host, 12), UI.dp(host, 6));
        st.addView(UI.toggleRow(host, d.cfg.maintenance ? "wrench" : "power",
                d.cfg.maintenance ? "App em manutenção" : "App no ar",
                "Versão publicada " + d.cfg.latestVersionName + " (" + d.cfg.latestVersionCode + ")" + (d.cfg.forceUpdate ? " · obrigatória" : ""),
                d.cfg.maintenance, new UI.OnBool() {
                    @Override public void on(final boolean on) {
                        d.cfg.maintenance = on;
                        Async.run(new Async.Job<Boolean>() {
                            @Override public Boolean run() throws Exception { Hub.api().saveConfig(d.cfg); return true; }
                            @Override public void ok(Boolean v) { UI.toast(host, on ? "Manutenção ativada" : "Manutenção desativada"); host.reload(); }
                        });
                    }
                }));
        root.addView(st);
        UI.animateIn(st, 0);

        List<View> stats = new ArrayList<View>();
        stats.add(Cards.stat(host, "users", "Contas · " + vips + " VIP", String.valueOf(d.users.size()), Theme.accent));
        stats.add(Cards.stat(host, "store", "Itens na loja", String.valueOf(d.items.size()), Theme.info));
        stats.add(Cards.stat(host, "cart", "Vendas", String.valueOf(sales), Theme.success));
        stats.add(Cards.stat(host, "coin", "Receita (FC)", UI.coins(revenue), Theme.warn));
        stats.add(Cards.stat(host, "support", "Tickets abertos", String.valueOf(open), open > 0 ? Theme.danger : Theme.textFaint));
        stats.add(Cards.stat(host, "wallet", "Pedidos Pix abertos", String.valueOf(d.openOrders), d.openOrders > 0 ? Theme.warn : Theme.textFaint));
        stats.add(Cards.stat(host, "coin", "Faturado (Pix)", com.flowlabs.hub.admin.core.Models.brl(d.revenueCents), Theme.success));
        stats.add(Cards.stat(host, "key", "Códigos ativos", String.valueOf(active), Theme.accent));
        stats.add(Cards.stat(host, "shield", "Denúncias", String.valueOf(d.reports), d.reports > 0 ? Theme.danger : Theme.textFaint));
        root.addView(UI.section(host, "Números"));
        root.addView(UI.grid(host, stats, host.wide() ? 5 : 3, 10));
        for (int i = 0; i < stats.size(); i++) UI.animateIn(stats.get(i), i + 1);

        root.addView(UI.section(host, "Atalhos"));
        List<View> q = new ArrayList<View>();
        q.add(Cards.miniTile(host, "plus", "Novo item", new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new ItemEditorPage(null)); }
        }));
        q.add(Cards.miniTile(host, "key", "Novo código", tab("codes")));
        q.add(Cards.miniTile(host, "megaphone", "Aviso", tab("notices")));
        q.add(Cards.miniTile(host, "shield", "Moderação", new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new ModerationPage()); }
        }));
        root.addView(UI.grid(host, q, 4, 10));
    }
}
