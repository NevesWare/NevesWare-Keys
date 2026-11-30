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
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/** Lista de itens da loja (inclui ocultos) com acesso ao editor. */
public class AdminStorePage extends Page {
    private String filter;
    private List<StoreItem> items = new ArrayList<StoreItem>();
    private LinearLayout list, chips;

    @Override public String title() { return "Gerenciar loja"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        root.addView(UI.button(host, "Enviar novo script / item", "plus", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new ItemEditorPage(null)); }
        }));
        root.addView(UI.space(host, 12));
        HorizontalScrollView hs = new HorizontalScrollView(host);
        hs.setHorizontalScrollBarEnabled(false);
        chips = UI.hbox(host);
        chips.setPadding(0, 0, 0, UI.dp(host, 12));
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
            LinearLayout c = Cards.item(host, it, false, new View.OnClickListener() {
                @Override public void onClick(View v) { host.push(new ItemEditorPage(it.id)); }
            });
            c.addView(UI.caption(host, it.sales + " vendas • editado " + UI.ago(it.updatedAt)));
            cards.add(c);
        }
        if (cards.isEmpty()) { list.addView(UI.empty(host, "store", "Nenhum item", "Toque em \"Enviar novo\" para começar.")); return; }
        list.addView(UI.grid(host, cards, host.cols(240), 12));
        for (int i = 0; i < cards.size(); i++) UI.animateIn(cards.get(i), i);
    }
}
