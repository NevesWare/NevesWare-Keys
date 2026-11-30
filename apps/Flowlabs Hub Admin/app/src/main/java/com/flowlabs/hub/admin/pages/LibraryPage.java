package com.flowlabs.hub.admin.pages;

import android.view.View;
import android.widget.LinearLayout;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/** Itens que o usuário já comprou. */
public class LibraryPage extends Page {

    @Override public String title() { return "Biblioteca"; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        root.addView(com.flowlabs.hub.admin.ui.Fx.skeleton(host, 4, 140, 2));
        final String uid = Hub.user().id;
        Async.run(new Async.Job<List<StoreItem>>() {
            @Override public List<StoreItem> run() throws Exception {
                List<String> owned = Hub.api().purchasedIds(uid);
                List<StoreItem> out = new ArrayList<StoreItem>();
                for (String id : owned) { try { out.add(Hub.api().getItem(id)); } catch (Exception ignored) {} }
                return out;
            }

            @Override public void ok(List<StoreItem> items) {
                root.removeAllViews();
                if (items.isEmpty()) {
                    root.addView(UI.empty(host, "library", "Sua biblioteca está vazia", "Os itens que você comprar aparecem aqui."));
                    root.addView(UI.button(host, "Explorar a loja", "store", 0, new View.OnClickListener() {
                        @Override public void onClick(View v) { host.selectTab("store"); }
                    }));
                    return;
                }
                root.addView(UI.section(host, items.size() + (items.size() == 1 ? " item" : " itens")));
                List<View> cards = new ArrayList<View>();
                for (final StoreItem it : items) {
                    cards.add(Cards.item(host, it, true, new View.OnClickListener() {
                        @Override public void onClick(View v) { host.push(new ItemDetailPage(it.id)); }
                    }));
                }
                int cols = Math.max(2, host.cols(170));
                int rows = host.rowsFit(162, 40 + 52);
                root.addView(new com.flowlabs.hub.admin.ui.Paged(host, cards, cols, cols * rows, 10));
                for (int i = 0; i < Math.min(cards.size(), cols * rows); i++) UI.animateIn(cards.get(i), i);
            }
        });
        return root;
    }
}
