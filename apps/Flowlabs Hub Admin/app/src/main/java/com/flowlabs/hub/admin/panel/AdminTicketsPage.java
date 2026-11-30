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
    private List<Ticket> tickets = new ArrayList<Ticket>();
    private LinearLayout list, chips;

    @Override public String title() { return "Tickets de suporte"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        final LinearLayout sw = UI.card(host);
        root.addView(sw);
        Async.run(new Async.Job<AppConfig>() {
            @Override public AppConfig run() throws Exception { return Hub.api().getConfig(); }
            @Override public void ok(final AppConfig cfg) {
                sw.addView(UI.toggleRow(host, "support", "Suporte online", "Mostra aos clientes que a equipe está disponível", cfg.supportOnline, new UI.OnBool() {
                    @Override public void on(final boolean on) {
                        cfg.supportOnline = on;
                        Async.run(new Async.Job<Boolean>() {
                            @Override public Boolean run() throws Exception { Hub.api().saveConfig(cfg); return true; }
                            @Override public void ok(Boolean v) { UI.toast(host, on ? "Suporte online" : "Suporte offline"); }
                        });
                    }
                }));
            }
        });

        HorizontalScrollView hs = new HorizontalScrollView(host);
        hs.setHorizontalScrollBarEnabled(false);
        chips = UI.hbox(host);
        chips.setPadding(0, UI.dp(host, 4), 0, UI.dp(host, 12));
        hs.addView(chips);
        root.addView(hs);
        paintChips();
        list = UI.vbox(host);
        root.addView(list);
        Async.run(new Async.Job<List<Ticket>>() {
            @Override public List<Ticket> run() throws Exception { return Hub.api().tickets(null); }
            @Override public void ok(List<Ticket> r) { tickets = r; render(); }
        });
        return root;
    }

    private void chip(String label, final String value) {
        boolean sel = value == null ? filter == null : value.equals(filter);
        chips.addView(UI.chip(host, label, sel, new View.OnClickListener() {
            @Override public void onClick(View v) { filter = value; paintChips(); render(); }
        }));
    }

    private void paintChips() {
        chips.removeAllViews();
        chip("Abertos", Ticket.OPEN);
        chip("Respondidos", Ticket.ANSWERED);
        chip("Fechados", Ticket.CLOSED);
        chip("Todos", null);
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
