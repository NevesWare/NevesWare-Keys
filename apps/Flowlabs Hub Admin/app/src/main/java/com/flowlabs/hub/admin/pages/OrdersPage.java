package com.flowlabs.hub.admin.pages;

import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.Flavor;
import com.flowlabs.hub.admin.MainActivity;
import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.Order;
import com.flowlabs.hub.admin.ui.Fx;
import com.flowlabs.hub.admin.ui.Paged;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/** Pedidos de saldo. No cliente: os seus. No admin (staff): todos, com filtro. Toque abre o atendimento. */
public class OrdersPage extends Page {
    private String filter = Flavor.ADMIN ? "__abertos" : null;
    private List<Order> orders = new ArrayList<Order>();
    private LinearLayout list, chips;

    @Override public String title() { return Flavor.ADMIN ? "Pedidos de saldo" : "Meus pedidos"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        HorizontalScrollView hs = new HorizontalScrollView(host);
        hs.setHorizontalScrollBarEnabled(false);
        chips = UI.hbox(host);
        chips.setPadding(0, 0, 0, UI.dp(host, 10));
        hs.addView(chips);
        root.addView(hs);
        paintChips();
        list = UI.vbox(host);
        list.addView(Fx.skeleton(host, 4, 64, 1));
        root.addView(list);
        final String uid = Flavor.ADMIN ? null : Hub.user().id;
        Async.run(new Async.Job<List<Order>>() {
            @Override public List<Order> run() throws Exception { return Hub.api().orders(uid); }
            @Override public void ok(List<Order> r) { orders = r; render(); }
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
        chip("Abertos", "__abertos");
        chip("Com comprovante", Order.PROOF);
        chip("Aprovados", Order.APPROVED);
        chip("Recusados", Order.REJECTED);
        chip("Todos", null);
    }

    private void render() {
        if (list == null) return;
        list.removeAllViews();
        List<View> rows = new ArrayList<View>();
        for (Order o : orders) {
            if ("__abertos".equals(filter)) { if (!o.open()) continue; }
            else if (filter != null && !filter.equals(o.status)) continue;
            rows.add(row(host, o, Flavor.ADMIN));
        }
        if (rows.isEmpty()) {
            list.addView(UI.empty(host, "wallet", "Nenhum pedido aqui", Flavor.ADMIN ? null : "Compre um pack na loja de saldo."));
            return;
        }
        LinearLayout card = UI.card(host);
        card.setPadding(UI.dp(host, 6), UI.dp(host, 4), UI.dp(host, 6), UI.dp(host, 4));
        card.addView(new Paged(host, rows, 1, host.rowsFit(70, 58 + 52), 0));
        list.addView(card);
    }

    public static int statusColor(String s) {
        if (Order.APPROVED.equals(s)) return Theme.success;
        if (Order.PROOF.equals(s)) return Theme.info;
        if (Order.REJECTED.equals(s) || Order.CANCELED.equals(s)) return Theme.textFaint;
        return Theme.warn;
    }

    public static View row(final MainActivity host, final Order o, final boolean staff) {
        LinearLayout r = UI.hbox(host);
        r.setPadding(UI.dp(host, 8), UI.dp(host, 10), UI.dp(host, 8), UI.dp(host, 10));
        r.setBackground(UI.ripple(host, new ColorDrawable(0), 16));
        r.addView(UI.iconTile(host, Order.APPROVED.equals(o.status) ? "check" : Order.PROOF.equals(o.status) ? "image" : "coin", statusColor(o.status), 44));
        LinearLayout t = UI.vbox(host);
        t.setPadding(UI.dp(host, 12), 0, UI.dp(host, 8), 0);
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        TextView n = UI.ellipsize(UI.text(host, (staff ? o.userNick + " · " : "") + o.packName, 15, Theme.text, true), 1);
        t.addView(n);
        t.addView(UI.ellipsize(UI.caption(host, Models.brl(o.totalCents) + " · " + UI.coins(o.coins) + " FC · " + UI.chatTime(o.updatedAt)
                + (o.promoCode.isEmpty() ? "" : " · " + o.promoCode)), 1));
        r.addView(t);
        r.addView(UI.pill(host, o.statusLabel().toUpperCase(), statusColor(o.status)));
        r.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (o.ticketId.isEmpty()) return;
                host.push(new TicketPage(o.ticketId, staff));
            }
        });
        return r;
    }
}
