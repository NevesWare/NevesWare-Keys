package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.Code;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.Paged;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Lista de códigos com filtro por tipo e busca. Toque para editar e ver os usos. */
public class CodesPage extends Page {
    private String filter;
    private String query = "";
    private List<Code> codes = new ArrayList<Code>();
    private LinearLayout list, chips;

    @Override public String title() { return "Códigos"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        root.addView(UI.button(host, "Novo código / lote", "plus", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new CodeEditorPage(null)); }
        }));
        root.addView(UI.space(host, 10));
        EditText search = UI.input(host, "Buscar código ou anotação", false);
        search.setText(query);
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) { query = s.toString(); render(); }
        });
        root.addView(search);
        HorizontalScrollView hs = new HorizontalScrollView(host);
        hs.setHorizontalScrollBarEnabled(false);
        chips = UI.hbox(host);
        chips.setPadding(0, 0, 0, UI.dp(host, 10));
        hs.addView(chips);
        root.addView(hs);
        paintChips();
        list = UI.vbox(host);
        list.addView(com.flowlabs.hub.admin.ui.Fx.skeleton(host, 4, 64, 1));
        root.addView(list);
        Async.run(new Async.Job<List<Code>>() {
            @Override public List<Code> run() throws Exception { return Hub.api().listCodes(); }
            @Override public void ok(List<Code> r) { codes = r; render(); }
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
        chip("Saldo / VIP", Code.SALDO);
        chip("Item", Code.ITEM);
        chip("Promocional", Code.PROMO);
        chip("Ativos", "__ativo");
    }

    private void render() {
        if (list == null) return;
        list.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<View> rows = new ArrayList<View>();
        for (final Code c : codes) {
            if ("__ativo".equals(filter)) { if (!c.usable()) continue; }
            else if (filter != null && !filter.equals(c.kind)) continue;
            if (!q.isEmpty() && !(c.code + " " + c.note).toLowerCase(Locale.ROOT).contains(q)) continue;
            rows.add(row(c));
        }
        if (rows.isEmpty()) { list.addView(UI.empty(host, "key", "Nenhum código", "Crie códigos de saldo, de item ou promocionais.")); return; }
        LinearLayout card = UI.card(host);
        card.setPadding(UI.dp(host, 6), UI.dp(host, 4), UI.dp(host, 6), UI.dp(host, 4));
        card.addView(new Paged(host, rows, 1, host.rowsFit(70, 62 + 62 + 52 + 52), 0));
        list.addView(card);
    }

    private View row(final Code c) {
        LinearLayout r = UI.hbox(host);
        r.setPadding(UI.dp(host, 8), UI.dp(host, 10), UI.dp(host, 8), UI.dp(host, 10));
        r.setBackground(UI.ripple(host, new android.graphics.drawable.ColorDrawable(0), 16));
        r.addView(UI.iconTile(host, Code.ITEM.equals(c.kind) ? "store" : Code.PROMO.equals(c.kind) ? "tag" : "key",
                c.usable() ? CodeEditorPage.kindColor(c.kind) : Theme.textFaint, 42));
        LinearLayout t = UI.vbox(host);
        t.setPadding(UI.dp(host, 12), 0, UI.dp(host, 8), 0);
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        TextView code = UI.ellipsize(UI.text(host, c.code, 15, Theme.text, true), 1);
        code.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        t.addView(code);
        String lim = c.uses + (c.maxUses > 0 ? "/" + c.maxUses : "") + " usos";
        if (c.maxDevices > 0) lim += " · " + c.devices() + "/" + c.maxDevices + " aparelhos";
        if (c.expiresAt > 0) lim += " · até " + UI.day(c.expiresAt);
        t.addView(UI.ellipsize(UI.caption(host, c.summary() + " · " + lim + (c.note.isEmpty() ? "" : " · " + c.note)), 1));
        r.addView(t);
        String st = !c.active ? "OFF" : c.expired() ? "VENCIDO" : c.exhausted() ? "ESGOTADO" : "ATIVO";
        r.addView(UI.pill(host, st, "ATIVO".equals(st) ? Theme.success : Theme.textFaint));
        View copy = UI.iconButton(host, "copy", 36, new View.OnClickListener() {
            @Override public void onClick(View v) { UI.copy(host, "Código", c.code); }
        });
        ((LinearLayout.LayoutParams) copy.getLayoutParams()).leftMargin = UI.dp(host, 8);
        r.addView(copy);
        r.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new CodeEditorPage(c)); }
        });
        return r;
    }
}
