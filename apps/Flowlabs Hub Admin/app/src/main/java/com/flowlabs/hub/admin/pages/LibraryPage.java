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
        LinearLayout root = UI.vbox(host);
        final String uid = Hub.user().id;
        Async.call(() -> {
            List<String> owned = Hub.api().purchasedIds(uid);
            List<StoreItem> out = new ArrayList<>();
            for (String id : owned) { try { out.add(Hub.api().getItem(id)); } catch (Exception ignored) {} }
            return out;
        }, items -> {
            if (items.isEmpty()) {
                root.addView(UI.empty(host, "library", "Sua biblioteca está vazia", "Os itens que você comprar aparecem aqui."));
                LinearLayout b = UI.button(host, "Explorar a loja", "store", 0, v -> host.selectTab("store"));
                root.addView(b);
                return;
            }
            root.addView(UI.section(host, items.size() + (items.size() == 1 ? " item" : " itens")));
            List<View> cards = new ArrayList<>();
            for (StoreItem it : items) cards.add(Cards.item(host, it, true, v -> host.push(new ItemDetailPage(it.id))));
            root.addView(UI.grid(host, cards, host.cols(240), 12));
            for (int i = 0; i < cards.size(); i++) UI.animateIn(cards.get(i), i);
        });
        return root;
    }
}
