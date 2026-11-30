package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.pages.Cards;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.Paged;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/** Loja do admin: todos os itens (inclusive ocultos), em páginas, com acesso ao editor. */
public class AdminStorePage extends Page {
    private String filter;
    private int section;
    private List<StoreItem> items = new ArrayList<StoreItem>();
    private LinearLayout list, chips;

    @Override public String title() { return "Gerenciar loja"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        root.addView(UI.segmented(host, new String[]{"Itens", "Packs de saldo", "Pedidos"}, section, new UI.OnIndex() {
            @Override public void on(int i) { section = i; host.reload(); }
        }));
        root.addView(UI.space(host, 10));
        if (section == 1) { packs(root); return root; }
        if (section == 2) {
            com.flowlabs.hub.admin.pages.OrdersPage op = new com.flowlabs.hub.admin.pages.OrdersPage();
            op.attach(host);
            root.addView(op.build());
            return root;
        }
        root.addView(UI.button(host, "Novo item na loja", "plus", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new ItemEditorPage(null)); }
        }));
        HorizontalScrollView hs = new HorizontalScrollView(host);
        hs.setHorizontalScrollBarEnabled(false);
        chips = UI.hbox(host);
        chips.setPadding(0, UI.dp(host, 10), 0, UI.dp(host, 10));
        hs.addView(chips);
        root.addView(hs);
        paintChips();
        list = UI.vbox(host);
        root.addView(list);
        Async.run(new Async.Job<List<StoreItem>>() {
            @Override public List<StoreItem> run() throws Exception { return Hub.api().listItems(true); }
            @Override public void ok(List<StoreItem> r) { items = r; render(); }
        });
        return root;
    }

    /** Packs de saldo: lista com status, preço e vendas. */
    private void packs(LinearLayout root) {
        root.addView(UI.button(host, "Novo pack de saldo", "plus", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new PackEditorPage(null)); }
        }));
        root.addView(UI.space(host, 10));
        final LinearLayout box = UI.vbox(host);
        root.addView(box);
        Async.run(new Async.Job<List<com.flowlabs.hub.admin.core.Models.CoinPack>>() {
            @Override public List<com.flowlabs.hub.admin.core.Models.CoinPack> run() throws Exception { return Hub.api().listPacks(true); }
            @Override public void ok(List<com.flowlabs.hub.admin.core.Models.CoinPack> ps) {
                if (ps.isEmpty()) { box.addView(UI.empty(host, "coin", "Nenhum pack", "Crie packs de Flow Coins para vender por Pix.")); return; }
                List<View> rows = new ArrayList<View>();
                for (final com.flowlabs.hub.admin.core.Models.CoinPack p : ps) {
                    LinearLayout r = UI.hbox(host);
                    r.setPadding(UI.dp(host, 8), UI.dp(host, 10), UI.dp(host, 8), UI.dp(host, 10));
                    r.setBackground(UI.ripple(host, new android.graphics.drawable.ColorDrawable(0), 16));
                    r.addView(UI.iconTile(host, "coin", PackEditorPage.statusColor(p), 44));
                    LinearLayout t = UI.vbox(host);
                    t.setPadding(UI.dp(host, 12), 0, UI.dp(host, 8), 0);
                    t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
                    t.addView(UI.ellipsize(UI.text(host, p.name + " · " + UI.coins(p.totalCoins()) + " FC", 15, com.flowlabs.hub.admin.ui.Theme.text, true), 1));
                    t.addView(UI.ellipsize(UI.caption(host, com.flowlabs.hub.admin.core.Models.brl(p.priceCents)
                            + (p.promoActive() ? " (de " + com.flowlabs.hub.admin.core.Models.brl(p.oldPriceCents) + ")" : "")
                            + " · " + p.sold + " vendidos" + (p.stock > 0 ? "/" + p.stock : "")), 1));
                    r.addView(t);
                    r.addView(UI.pill(host, p.statusLabel().toUpperCase(), PackEditorPage.statusColor(p)));
                    r.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) { host.push(new PackEditorPage(p)); }
                    });
                    rows.add(r);
                }
                LinearLayout card = UI.card(host);
                card.setPadding(UI.dp(host, 6), UI.dp(host, 4), UI.dp(host, 6), UI.dp(host, 4));
                card.addView(new Paged(host, rows, 1, host.rowsFit(70, 60 + 60 + 52), 0));
                box.addView(card);
            }
        });
    }

    private void chip(String label, final String value) {
        boolean sel = value == null ? filter == null : value.equals(filter);
        chips.addView(UI.chip(host, label, sel, new View.OnClickListener() {
            @Override public void onClick(View v) { filter = value; paintChips(); render(); }
        }));
    }

    private void paintChips() {
        chips.removeAllViews();
        chip("Todos", null);
        for (int i = 0; i < Models.ITEM_TYPES.length; i++) chip(Models.ITEM_TYPE_LABELS[i], Models.ITEM_TYPES[i]);
    }

    private void render() {
        list.removeAllViews();
        List<View> cards = new ArrayList<View>();
        for (final StoreItem it : items) {
            if (filter != null && !filter.equals(it.type)) continue;
            cards.add(Cards.item(host, it, false, new View.OnClickListener() {
                @Override public void onClick(View v) { host.push(new ItemEditorPage(it.id)); }
            }));
        }
        if (cards.isEmpty()) { list.addView(UI.empty(host, "store", "Nenhum item", "Toque em \"Novo item\" para começar.")); return; }
        int cols = Math.max(2, host.cols(170));
        int rows = host.rowsFit(162, 60 + 58 + 52);
        list.addView(new Paged(host, cards, cols, cols * rows, 10));
    }
}
