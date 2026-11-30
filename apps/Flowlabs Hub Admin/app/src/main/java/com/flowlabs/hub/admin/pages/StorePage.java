package com.flowlabs.hub.admin.pages;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.core.Prefs;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Loja: abas por tipo (scripts, jogos, APKs, arquivos, projetos, sites), favoritos e busca. */
public class StorePage extends Page {

    private static final String FAV = "__fav";
    private String filter = null, query = "";
    private List<StoreItem> items = new ArrayList<StoreItem>();
    private List<String> owned = new ArrayList<String>();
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
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(UI.dp(host, 20), UI.dp(host, 20), Gravity.START | Gravity.CENTER_VERTICAL);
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
        list.addView(com.flowlabs.hub.admin.ui.Fx.skeleton(host, 6, 140, 2));

        final String uid = Hub.user().id;
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception {
                return new Object[]{Hub.api().listItems(false), Hub.api().purchasedIds(uid)};
            }
            @SuppressWarnings("unchecked")
            @Override public void ok(Object[] r) {
                items = (List<StoreItem>) r[0];
                java.util.Collections.sort(items, new java.util.Comparator<StoreItem>() {
                    @Override public int compare(StoreItem a, StoreItem b) {
                        if (a.featured != b.featured) return a.featured ? -1 : 1;
                        return Long.compare(b.updatedAt, a.updatedAt);
                    }
                });
                owned = (List<String>) r[1];
                render();
            }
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
        chip("♥ Favoritos", FAV);
        for (int i = 0; i < Models.ITEM_TYPES.length; i++) chip(Models.ITEM_TYPE_LABELS[i], Models.ITEM_TYPES[i]);
    }

    private void render() {
        if (list == null) return;
        list.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        Set<String> favs = Prefs.favorites(Hub.user().id);
        List<View> cards = new ArrayList<View>();
        for (final StoreItem it : items) {
            if (FAV.equals(filter)) { if (!favs.contains(it.id)) continue; }
            else if (filter != null && !filter.equals(it.type)) continue;
            if (!q.isEmpty() && !(it.name + " " + it.game + " " + it.shortDesc).toLowerCase(Locale.ROOT).contains(q)) continue;
            cards.add(Cards.item(host, it, owned.contains(it.id), new View.OnClickListener() {
                @Override public void onClick(View v) { host.push(new ItemDetailPage(it.id)); }
            }));
        }
        if (cards.isEmpty()) {
            if (FAV.equals(filter)) list.addView(UI.empty(host, "star", "Sem favoritos", "Abra um item e toque no coração para salvar aqui."));
            else list.addView(UI.empty(host, "search", "Nada encontrado", "Tente outra busca ou categoria."));
            return;
        }
        int cols = Math.max(2, host.cols(170));
        int rows = host.rowsFit(162, 58 + 52 + 52);
        list.addView(new com.flowlabs.hub.admin.ui.Paged(host, cards, cols, cols * rows, 10));
        for (int i = 0; i < Math.min(cards.size(), cols * rows); i++) UI.animateIn(cards.get(i), i);
    }
}
