package com.flowlabs.hub.admin.pages;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Loja: abas por tipo (scripts, jogos, APKs, arquivos, projetos, sites) + busca. */
public class StorePage extends Page {

    private String filter = null, query = "";
    private List<StoreItem> items = new ArrayList<>();
    private List<String> owned = new ArrayList<>();
    private LinearLayout list, chips;

    @Override public String title() { return "Loja"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);

        FrameLayout sf = new FrameLayout(host);
        EditText search = UI.input(host, "Buscar scripts, projetos, sites…", false);
        search.setPadding(UI.dp(host, 46), UI.dp(host, 13), UI.dp(host, 16), UI.dp(host, 13));
        search.setText(query);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { query = s.toString(); render(); }
        });
        sf.addView(search);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(UI.dp(host, 20), UI.dp(host, 20), android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
        ip.leftMargin = UI.dp(host, 16);
        ip.bottomMargin = UI.dp(host, 5);
        sf.addView(UI.icon(host, "search", Theme.textFaint, 20), ip);
        root.addView(sf);

        HorizontalScrollView hs = new HorizontalScrollView(host);
        hs.setHorizontalScrollBarEnabled(false);
        chips = UI.hbox(host);
        chips.setPadding(0, UI.dp(host, 2), 0, UI.dp(host, 12));
        hs.addView(chips);
        root.addView(hs);
        paintChips();

        list = UI.vbox(host);
        root.addView(list);
        list.addView(UI.caption(host, "Carregando…"));

        final String uid = Hub.user().id;
        Async.call(() -> new Object[]{Hub.api().listItems(false), Hub.api().purchasedIds(uid)}, r -> {
            @SuppressWarnings("unchecked") List<StoreItem> a = (List<StoreItem>) r[0];
            @SuppressWarnings("unchecked") List<String> b = (List<String>) r[1];
            items = a; owned = b;
            render();
        });
        return root;
    }

    private void paintChips() {
        chips.removeAllViews();
        chips.addView(UI.chip(host, "Todos", filter == null, v -> { filter = null; paintChips(); render(); }));
        for (int i = 0; i < Models.ITEM_TYPES.length; i++) {
            final String t = Models.ITEM_TYPES[i];
            chips.addView(UI.chip(host, Models.ITEM_TYPE_LABELS[i], t.equals(filter), v -> { filter = t; paintChips(); render(); }));
        }
    }

    private void render() {
        if (list == null) return;
        list.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<View> cards = new ArrayList<>();
        for (StoreItem it : items) {
            if (filter != null && !filter.equals(it.type)) continue;
            if (!q.isEmpty() && !(it.name + " " + it.game + " " + it.shortDesc).toLowerCase(Locale.ROOT).contains(q)) continue;
            cards.add(Cards.item(host, it, owned.contains(it.id), v -> host.push(new ItemDetailPage(it.id))));
        }
        if (cards.isEmpty()) {
            list.addView(UI.empty(host, "search", "Nada encontrado", "Tente outra busca ou categoria."));
            return;
        }
        list.addView(UI.grid(host, cards, host.cols(240), 12));
        for (int i = 0; i < cards.size(); i++) UI.animateIn(cards.get(i), i);
    }
}
