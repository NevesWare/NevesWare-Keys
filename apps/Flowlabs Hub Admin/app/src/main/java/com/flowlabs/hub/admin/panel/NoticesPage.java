package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.Notice;
import com.flowlabs.hub.admin.pages.Cards;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.UI;

/** Sistema de avisos: criar, editar, fixar e apagar. */
public class NoticesPage extends Page {

    @Override public String title() { return "Avisos"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        root.addView(UI.button(host, "Novo aviso", "plus", 0, v -> edit(new Notice())));
        root.addView(UI.space(host, 12));
        LinearLayout list = UI.vbox(host);
        root.addView(list);
        Async.call(() -> Hub.api().notices(), ns -> {
            if (ns.isEmpty()) { list.addView(UI.empty(host, "megaphone", "Nenhum aviso", "Os avisos aparecem no início do app do cliente.")); return; }
            int i = 0;
            for (Notice n : ns) {
                LinearLayout c = Cards.notice(host, n);
                LinearLayout acts = UI.hbox(host);
                acts.setPadding(0, UI.dp(host, 10), 0, 0);
                LinearLayout e = UI.button(host, "Editar", "edit", 1, v -> edit(n));
                e.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
                LinearLayout d = UI.button(host, "Apagar", "trash", 2, v -> UI.confirm(host, "Apagar aviso", "Apagar \"" + n.title + "\"?", "Apagar", true, () ->
                        Async.call(() -> { Hub.api().deleteNotice(n.id); return true; }, ok -> host.reload())));
                d.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
                acts.addView(e);
                acts.addView(d);
                c.addView(acts);
                list.addView(c);
                UI.animateIn(c, i++);
            }
        });
        return root;
    }

    private void edit(Notice n) {
        LinearLayout f = UI.vbox(host);
        EditText title = UI.input(host, "Título", false);
        title.setText(n.title);
        EditText body = UI.area(host, "Mensagem", 4);
        body.setText(n.body);
        f.addView(title);
        f.addView(body);
        String[] kinds = {"info", "aviso", "promo"};
        final int[] sel = {0};
        for (int i = 0; i < kinds.length; i++) if (kinds[i].equals(n.kind)) sel[0] = i;
        LinearLayout segBox = UI.vbox(host);
        Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            segBox.removeAllViews();
            segBox.addView(UI.segmented(host, new String[]{"Info", "Aviso", "Promoção"}, sel[0], i -> { sel[0] = i; paint[0].run(); }));
        };
        paint[0].run();
        f.addView(segBox);
        final boolean[] pinned = {n.pinned};
        f.addView(UI.toggleRow(host, "star", "Fixar no topo", null, n.pinned, on -> pinned[0] = on));
        UI.dialog(host, n.id == null ? "Novo aviso" : "Editar aviso", null, f, "Publicar", () -> {
            n.title = title.getText().toString().trim();
            n.body = body.getText().toString().trim();
            n.kind = kinds[sel[0]];
            n.pinned = pinned[0];
            Async.call(() -> { Hub.api().saveNotice(n); return true; }, ok -> { UI.toast(host, "Aviso publicado"); host.reload(); },
                    e -> UI.alert(host, "Ops", e.getMessage()));
        }, "Cancelar", false);
    }
}
