package com.flowlabs.hub.admin.pages;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.core.Models.Ticket;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.core.Prefs;
import com.flowlabs.hub.admin.ui.Icon;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.List;

/** Detalhes do item: cabeçalho, descrição resumida, comprar/usar e falar com o suporte — sem rolagem. */
public class ItemDetailPage extends Page {
    private final String itemId;

    public ItemDetailPage(String itemId) { this.itemId = itemId; }

    @Override public String title() { return "Detalhes"; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        root.addView(com.flowlabs.hub.admin.ui.Fx.skeleton(host, 3, 120, 1));
        final String uid = Hub.user().id;
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception {
                return new Object[]{Hub.api().getItem(itemId), Hub.api().purchasedIds(uid)};
            }
            @SuppressWarnings("unchecked")
            @Override public void ok(Object[] r) {
                StoreItem it = (StoreItem) r[0];
                List<String> owned = (List<String>) r[1];
                root.removeAllViews();
                fill(root, it, owned.contains(it.id));
            }
            @Override public void err(Exception e) {
                root.removeAllViews();
                root.addView(UI.empty(host, "info", "Item indisponível", Async.msg(e)));
            }
        });
        return root;
    }

    private void fill(LinearLayout root, final StoreItem it, boolean owned) {
        boolean wide = host.wide();

        // ---- cabeçalho
        LinearLayout head = UI.card(host);
        head.setBackground(UI.glass(host, 30, true));
        LinearLayout hr = UI.hbox(host);
        hr.addView(UI.iconTile(host, Models.typeIcon(it.type), Cards.typeColor(it.type), 60));
        LinearLayout tt = UI.vbox(host);
        tt.setPadding(UI.dp(host, 14), 0, UI.dp(host, 8), 0);
        tt.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        tt.addView(UI.ellipsize(UI.text(host, it.name, 20, Theme.text, true), 2));
        tt.addView(UI.ellipsize(UI.caption(host, Models.typeLabel(it.type) + (it.game.isEmpty() ? "" : " · " + it.game) + " · v" + it.version), 1));
        hr.addView(tt);
        final boolean[] fav = {Prefs.favorites(Hub.user().id).contains(it.id)};
        final FrameLayout heart = UI.iconButton(host, "star", 44, null);
        final Icon hi = (Icon) heart.getChildAt(0);
        hi.setColor(fav[0] ? Theme.warn : Theme.textFaint);
        heart.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                UI.press(v);
                fav[0] = Prefs.toggleFavorite(Hub.user().id, it.id);
                hi.setColor(fav[0] ? Theme.warn : Theme.textFaint);
                UI.toast(host, fav[0] ? "Adicionado aos favoritos" : "Removido dos favoritos");
            }
        });
        hr.addView(heart);
        head.addView(hr);
        LinearLayout pills = UI.hbox(host);
        pills.setPadding(0, UI.dp(host, 12), 0, 0);
        if (owned) pills.addView(UI.pill(host, "ADQUIRIDO", Theme.success));
        else pills.addView(Cards.priceView(host, it, 18));
        pills.addView(UI.flex(host));
        if (!it.badge.isEmpty()) pills.addView(UI.pill(host, it.badge.toUpperCase(), Theme.text));
        head.addView(pills);
        root.addView(head);
        UI.animateIn(head, 0);

        // ---- descrição (resumida)
        LinearLayout desc = UI.card(host);
        desc.addView(UI.h3(host, "Descrição"));
        final String full = it.description.isEmpty() ? it.shortDesc : it.description;
        TextView d = UI.ellipsize(UI.body(host, full), wide ? 6 : 4);
        d.setPadding(0, UI.dp(host, 6), 0, UI.dp(host, 4));
        desc.addView(d);
        LinearLayout dr = UI.hbox(host);
        TextView meta = UI.caption(host, it.sales + " vendas · " + UI.day(it.updatedAt));
        meta.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        dr.addView(meta);
        if (full.length() > 140) dr.addView(UI.link(host, "Ler tudo", new View.OnClickListener() {
            @Override public void onClick(View v) { UI.showText(host, it.name, full, false); }
        }));
        desc.addView(dr);

        // ---- ações
        LinearLayout actions = UI.card(host);
        if (owned) {
            if ("script".equals(it.type) && !it.content.isEmpty()) {
                actions.addView(UI.centered(UI.h3(host, "Seu script")));
                TextView how = UI.centered(UI.caption(host, "Studio → View → Command Bar → cole → Enter"));
                how.setPadding(0, UI.dp(host, 2), 0, UI.dp(host, 12));
                actions.addView(how);
                actions.addView(UI.button(host, "Copiar script", "copy", 0, new View.OnClickListener() {
                    @Override public void onClick(View v) { UI.copy(host, it.name, it.content); }
                }));
                actions.addView(UI.space(host, 8));
                actions.addView(UI.button(host, "Ver código", "code", 1, new View.OnClickListener() {
                    @Override public void onClick(View v) { UI.showText(host, it.name, it.content, true); }
                }));
            } else {
                actions.addView(UI.centered(UI.h3(host, "Pronto para usar")));
                actions.addView(UI.space(host, 12));
                String label = "apk".equals(it.type) ? "Baixar APK" : "site".equals(it.type) ? "Abrir / baixar" : "Baixar";
                actions.addView(UI.button(host, label, "download", 0, new View.OnClickListener() {
                    @Override public void onClick(View v) { UI.open(host, it.downloadUrl); }
                }));
                if (!it.content.isEmpty()) {
                    actions.addView(UI.space(host, 8));
                    actions.addView(UI.button(host, "Copiar conteúdo", "copy", 1, new View.OnClickListener() {
                        @Override public void onClick(View v) { UI.copy(host, it.name, it.content); }
                    }));
                }
            }
        } else {
            TextView bal = UI.centered(UI.caption(host, "Seu saldo: " + UI.coins(Hub.user().balance) + " FC"));
            bal.setPadding(0, 0, 0, UI.dp(host, 10));
            actions.addView(bal);
            final boolean enough = Hub.user().balance >= it.price;
            LinearLayout buy = UI.button(host, it.price <= 0 ? "Obter grátis" : "Comprar por " + UI.coins(it.price) + " FC", "cart", 0, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (!enough) {
                        UI.dialog(host, "Saldo insuficiente", "Faltam " + UI.coins(it.price - Hub.user().balance)
                                + " FC. Pegue a recompensa diária ou resgate um código.", null, "Resgatar código", new Runnable() {
                            @Override public void run() { Cards.redeem(host, host.reloader()); }
                        }, "Fechar", false);
                        return;
                    }
                    UI.confirm(host, "Confirmar compra", "Comprar \"" + it.name + "\" por " + Cards.price(it.price) + "?", "Comprar", false, new Runnable() {
                        @Override public void run() { buy(it); }
                    });
                }
            });
            if (!enough) buy.setAlpha(0.6f);
            actions.addView(buy);
        }
        actions.addView(UI.space(host, 8));
        actions.addView(UI.button(host, "Falar com o suporte", "chat", 1, new View.OnClickListener() {
            @Override public void onClick(View v) { askSupport(it); }
        }));

        if (wide) {
            LinearLayout row = UI.hbox(host);
            row.setGravity(Gravity.TOP);
            desc.setLayoutParams(UI.lp(0, UI.WRAP, 1.3f));
            actions.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 10));
            row.addView(desc);
            row.addView(actions);
            root.addView(row);
            UI.animateIn(row, 1);
        } else {
            root.addView(desc);
            root.addView(actions);
            UI.animateIn(desc, 1);
            UI.animateIn(actions, 2);
        }
    }

    /** Abre um ticket já com o assunto do item e vai direto para a conversa. */
    private void askSupport(final StoreItem it) {
        UI.prompt(host, "Falar com o suporte", new String[]{"Sua mensagem sobre " + it.name}, null, new boolean[]{true}, "Enviar", new UI.OnTexts() {
            @Override public void on(final String[] v) {
                final User u = Hub.user();
                Async.run(new Async.Job<Ticket>() {
                    @Override public Ticket run() throws Exception { return Hub.api().createTicket(u, "Dúvida: " + it.name, v[0]); }
                    @Override public void ok(Ticket t) { host.push(new TicketPage(t.id, false)); }
                    @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                });
            }
        });
    }

    private void buy(final StoreItem it) {
        final String uid = Hub.user().id;
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().purchase(uid, it.id); return true; }
            @Override public void ok(Boolean v) {
                com.flowlabs.hub.admin.ui.Fx.success(host, "Compra concluída!", "\"" + it.name + "\" já está na sua Biblioteca.");
                host.refreshUser(host.reloader());
            }
            @Override public void err(Exception e) { UI.alert(host, "Não foi possível comprar", Async.msg(e)); }
        });
    }
}
