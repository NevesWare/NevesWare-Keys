package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.Ticket;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.pages.SupportPage;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/** Todos os tickets de suporte, com filtro por status e chave de "suporte online". */
public class AdminTicketsPage extends Page {
    private String filter = Ticket.OPEN;
    private List<Ticket> tickets = new ArrayList<>();
    private LinearLayout list, chips;

    @Override public String title() { return "Tickets de suporte"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        LinearLayout sw = UI.card(host);
        root.addView(sw);
        Async.call(() -> Hub.api().getConfig(), (AppConfig cfg) ->
                sw.addView(UI.toggleRow(host, "support", "Suporte online", "Mostra aos clientes que a equipe está disponível", cfg.supportOnline, on -> {
                    cfg.supportOnline = on;
                    Async.call(() -> { Hub.api().saveConfig(cfg); return true; }, ok -> UI.toast(host, on ? "Suporte online" : "Suporte offline"));
                })));

        HorizontalScrollView hs = new HorizontalScrollView(host);
        hs.setHorizontalScrollBarEnabled(false);
        chips = UI.hbox(host);
        chips.setPadding(0, UI.dp(host, 4), 0, UI.dp(host, 12));
        hs.addView(chips);
        root.addView(hs);
        paintChips();
        list = UI.vbox(host);
        root.addView(list);
        Async.call(() -> Hub.api().tickets(null), r -> { tickets = r; render(); });
        return root;
    }

    private void paintChips() {
        chips.removeAllViews();
        String[] keys = {Ticket.OPEN, Ticket.ANSWERED, Ticket.CLOSED, null};
        String[] names = {"Abertos", "Respondidos", "Fechados", "Todos"};
        for (int i = 0; i < keys.length; i++) {
            final String k = keys[i];
            boolean sel = k == null ? filter == null : k.equals(filter);
            chips.addView(UI.chip(host, names[i], sel, v -> { filter = k; paintChips(); render(); }));
        }
    }

    private void render() {
        list.removeAllViews();
        int n = 0;
        for (Ticket t : tickets) {
            if (filter != null && !filter.equals(t.status)) continue;
            View c = SupportPage.ticketCard(host, t, true);
            list.addView(c);
            UI.animateIn(c, n++);
        }
        if (n == 0) list.addView(UI.empty(host, "support", "Nenhum ticket aqui", null));
    }
}
