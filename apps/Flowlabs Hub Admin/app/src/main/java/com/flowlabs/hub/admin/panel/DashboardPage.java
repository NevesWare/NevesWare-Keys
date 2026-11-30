package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.ChatMsg;
import com.flowlabs.hub.admin.core.Models.Code;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.core.Models.Ticket;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.pages.Cards;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.pages.SupportPage;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Visão geral: números da loja, contas, tickets e atalhos. */
public class DashboardPage extends Page {

    private static class Data {
        AppConfig cfg; List<User> users; List<StoreItem> items; List<Ticket> tickets; List<ChatMsg> chat; List<Code> codes;
    }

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
                d.chat = Hub.api().chat(500);
                d.codes = Hub.api().listCodes();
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
        int redeemed = 0;
        for (Code c : d.codes) redeemed += c.uses;

        LinearLayout st = UI.card(host);
        LinearLayout sr = UI.hbox(host);
        sr.addView(UI.iconTile(host, d.cfg.maintenance ? "wrench" : "check", d.cfg.maintenance ? Theme.warn : Theme.success, 48));
        LinearLayout stt = UI.vbox(host);
        stt.setPadding(UI.dp(host, 14), 0, 0, 0);
        stt.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        stt.addView(UI.h3(host, d.cfg.maintenance ? "App em manutenção" : "App no ar"));
        stt.addView(UI.caption(host, "Versão publicada: " + d.cfg.latestVersionName + " (" + d.cfg.latestVersionCode + ")"
                + (d.cfg.forceUpdate ? " • obrigatória" : "")));
        sr.addView(stt);
        st.addView(sr);
        st.addView(UI.space(host, 12));
        st.addView(UI.toggleRow(host, "power", "Modo manutenção", "Bloqueia o app do cliente (equipe continua entrando)", d.cfg.maintenance, new UI.OnBool() {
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
        stats.add(Cards.stat(host, "users", "Contas • " + vips + " VIP", String.valueOf(d.users.size()), Theme.accent));
        stats.add(Cards.stat(host, "store", "Itens na loja", String.valueOf(d.items.size()), Theme.info));
        stats.add(Cards.stat(host, "wallet", "Vendas", String.valueOf(sales), Theme.success));
        stats.add(Cards.stat(host, "coin", "Receita (FC)", UI.coins(revenue), Theme.warn));
        stats.add(Cards.stat(host, "support", "Tickets abertos", String.valueOf(open), open > 0 ? Theme.danger : Theme.textFaint));
        stats.add(Cards.stat(host, "layers", "FC em circulação", UI.coins(coins), Theme.accent2));
        stats.add(Cards.stat(host, "key", "Códigos resgatados", String.valueOf(redeemed), Theme.accent));
        stats.add(Cards.stat(host, "chat", "Mensagens no chat", String.valueOf(d.chat.size()), Theme.info));
        stats.add(Cards.stat(host, "megaphone", "Códigos ativos", String.valueOf(activeCodes(d.codes)), Theme.success));
        int cols = Math.max(2, host.cols(160));
        root.addView(UI.grid(host, stats, Math.min(cols, 3), 10));
        for (int i = 0; i < stats.size(); i++) UI.animateIn(stats.get(i), i + 1);

        root.addView(UI.section(host, "Ações rápidas"));
        LinearLayout q = UI.card(host);
        q.addView(UI.row(host, "plus", "Enviar novo script / item", "Publicar na loja", new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new ItemEditorPage(null)); }
        }));
        q.addView(UI.row(host, "key", "Gerar código de resgate", "Moedas e/ou VIP", tab("codes")));
        q.addView(UI.row(host, "megaphone", "Novo aviso", "Aparece no início do app", tab("notices")));
        q.addView(UI.row(host, "upload", "Enviar atualização / novo APK", "Versão, link e changelog", tab("system")));
        q.addView(UI.row(host, "users", "Gerenciar contas", "Saldo, senha, cargo, banimento", tab("users")));
        root.addView(q);

        root.addView(UI.section(host, "Mais vendidos"));
        LinearLayout top = UI.card(host);
        List<StoreItem> sorted = new ArrayList<StoreItem>(d.items);
        Collections.sort(sorted, new Comparator<StoreItem>() {
            @Override public int compare(StoreItem a, StoreItem b) { return b.sales - a.sales; }
        });
        for (int i = 0; i < Math.min(5, sorted.size()); i++) {
            final StoreItem it = sorted.get(i);
            top.addView(UI.row(host, Models.typeIcon(it.type), it.name, it.sales + " vendas • " + Cards.price(it.price), new View.OnClickListener() {
                @Override public void onClick(View v) { host.push(new ItemEditorPage(it.id)); }
            }));
        }
        if (sorted.isEmpty()) top.addView(UI.caption(host, "Nenhum item cadastrado."));
        root.addView(top);

        root.addView(UI.section(host, "Tickets recentes"));
        LinearLayout tk = UI.vbox(host);
        int n = 0;
        for (Ticket t : d.tickets) {
            if (Ticket.CLOSED.equals(t.status)) continue;
            if (n++ >= 3) break;
            tk.addView(SupportPage.ticketCard(host, t, true));
        }
        if (n == 0) {
            TextView none = UI.caption(host, "Nenhum ticket aberto.");
            none.setPadding(UI.dp(host, 4), 0, 0, 0);
            tk.addView(none);
        }
        root.addView(tk);
    }

    private static int activeCodes(List<Code> codes) {
        int n = 0;
        for (Code c : codes) if (c.active && !c.expired() && !c.exhausted()) n++;
        return n;
    }
}
