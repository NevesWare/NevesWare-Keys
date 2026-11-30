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

import java.util.List;

/** Sistema de avisos: criar, editar, fixar e apagar. */
public class NoticesPage extends Page {

    @Override public String title() { return "Avisos"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        root.addView(UI.button(host, "Novo aviso", "plus", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { edit(new Notice()); }
        }));
        root.addView(UI.space(host, 12));
        final LinearLayout list = UI.vbox(host);
        root.addView(list);
        Async.run(new Async.Job<List<Notice>>() {
            @Override public List<Notice> run() throws Exception { return Hub.api().notices(); }
            @Override public void ok(List<Notice> ns) {
                if (ns.isEmpty()) { list.addView(UI.empty(host, "megaphone", "Nenhum aviso", "Os avisos aparecem no início do app do cliente.")); return; }
                java.util.List<View> rows = new java.util.ArrayList<View>();
                for (final Notice n : ns) {
                    LinearLayout r = Cards.noticeRow(host, n);
                    r.setPadding(UI.dp(host, 6), UI.dp(host, 8), UI.dp(host, 4), UI.dp(host, 8));
                    if (n.pinned) r.addView(UI.icon(host, "star", com.flowlabs.hub.admin.ui.Theme.warn, 16), 1);
                    r.addView(UI.iconButton(host, "edit", 38, new View.OnClickListener() {
                        @Override public void onClick(View v) { edit(n); }
                    }));
                    View del = UI.iconButton(host, "trash", 38, new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            UI.confirm(host, "Apagar aviso", "Apagar \"" + n.title + "\"?", "Apagar", true, new Runnable() {
                                @Override public void run() {
                                    Async.run(new Async.Job<Boolean>() {
                                        @Override public Boolean run() throws Exception { Hub.api().deleteNotice(n.id); return true; }
                                        @Override public void ok(Boolean x) { host.reload(); }
                                    });
                                }
                            });
                        }
                    });
                    ((LinearLayout.LayoutParams) del.getLayoutParams()).leftMargin = UI.dp(host, 6);
                    r.addView(del);
                    rows.add(r);
                }
                LinearLayout card = UI.card(host);
                card.setPadding(UI.dp(host, 8), UI.dp(host, 6), UI.dp(host, 8), UI.dp(host, 6));
                card.addView(new com.flowlabs.hub.admin.ui.Paged(host, rows, 1, host.rowsFit(64, 62 + 52 + 40), 0));
                list.addView(card);
            }
        });
        return root;
    }

    private void edit(final Notice n) {
        LinearLayout f = UI.vbox(host);
        final EditText title = UI.input(host, "Título", false);
        title.setText(n.title);
        final EditText body = UI.area(host, "Mensagem", 4);
        body.setText(n.body);
        f.addView(title);
        f.addView(body);
        final String[] kinds = {"info", "aviso", "promo"};
        final int[] sel = {0};
        for (int i = 0; i < kinds.length; i++) if (kinds[i].equals(n.kind)) sel[0] = i;
        final LinearLayout segBox = UI.vbox(host);
        final Runnable[] paint = new Runnable[1];
        paint[0] = new Runnable() {
            @Override public void run() {
                segBox.removeAllViews();
                segBox.addView(UI.segmented(host, new String[]{"Info", "Aviso", "Promoção"}, sel[0], new UI.OnIndex() {
                    @Override public void on(int i) { sel[0] = i; paint[0].run(); }
                }));
            }
        };
        paint[0].run();
        f.addView(segBox);
        final boolean[] pinned = {n.pinned};
        f.addView(UI.toggleRow(host, "star", "Fixar no topo", null, n.pinned, new UI.OnBool() {
            @Override public void on(boolean on) { pinned[0] = on; }
        }));
        UI.dialog(host, n.id == null ? "Novo aviso" : "Editar aviso", null, f, "Publicar", new Runnable() {
            @Override public void run() {
                n.title = title.getText().toString().trim();
                n.body = body.getText().toString().trim();
                n.kind = kinds[sel[0]];
                n.pinned = pinned[0];
                Async.run(new Async.Job<Boolean>() {
                    @Override public Boolean run() throws Exception { Hub.api().saveNotice(n); return true; }
                    @Override public void ok(Boolean x) { UI.toast(host, "Aviso publicado"); host.reload(); }
                    @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                });
            }
        }, "Cancelar", false);
    }
}
