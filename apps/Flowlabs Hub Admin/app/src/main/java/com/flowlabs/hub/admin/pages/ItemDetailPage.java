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
        if (!it.coverUrl.isEmpty()) {
            android.widget.ImageView cover = new android.widget.ImageView(host);
            cover.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            cover.setBackground(UI.solid(host, Theme.alpha(Theme.text, 0.06f), 20));
            cover.setClipToOutline(true);
            com.flowlabs.hub.admin.ui.Files.loadInto(cover, it.coverUrl, 1000);
            cover.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { com.flowlabs.hub.admin.ui.Files.viewImage(host, it.coverUrl); }
            });
            head.addView(cover, UI.margins(UI.lp(UI.MATCH, UI.dp(host, wide ? 120 : 140)), host, 0, 0, 0, 12));
        }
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
        if (it.soldOut() && !owned) pills.addView(UI.pill(host, "ESGOTADO", Theme.danger));
        else if (it.stock > 0 && !owned) pills.addView(UI.pill(host, (it.stock - it.sales) + " restantes", Theme.warn));
        else if (!it.badge.isEmpty()) pills.addView(UI.pill(host, it.badge.toUpperCase(), Theme.text));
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
        TextView meta = UI.ellipsize(UI.caption(host, it.sales + " vendas · " + UI.day(it.updatedAt)
                + (it.fileName.isEmpty() ? "" : " · " + it.fileName + (it.fileSize > 0 ? " (" + Models.size(it.fileSize) + ")" : ""))), 1);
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
                    @Override public void onClick(View v) {
                        if ("site".equals(it.type) && it.fileName.isEmpty()) UI.open(host, it.downloadUrl);
                        else com.flowlabs.hub.admin.ui.Files.download(host, it.downloadUrl, it.fileName.isEmpty() ? it.name : it.fileName);
                    }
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
            LinearLayout buy = UI.button(host, it.soldOut() ? "Esgotado" : it.price <= 0 ? "Obter grátis" : "Comprar por " + UI.coins(it.price) + " FC", "cart", 0, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (it.soldOut()) { UI.toast(host, "Este item esgotou"); return; }
                    checkout(it);
                }
            });
            if (it.soldOut()) buy.setAlpha(0.5f);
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

    /** Checkout: campo de código promocional, mostra o total e confirma. */
    private void checkout(final StoreItem it) {
        LinearLayout f = UI.vbox(host);
        final android.widget.EditText promo = UI.input(host, "Código promocional (opcional)", false);
        promo.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        f.addView(promo);
        final TextView total = UI.centered(UI.text(host, "Total: " + Cards.price(it.price), 18, Theme.text, true));
        f.addView(total);
        final TextView info = UI.centered(UI.caption(host, "Seu saldo: " + UI.coins(Hub.user().balance) + " FC"));
        f.addView(info);
        final String[] applied = {""};
        f.addView(UI.space(host, 8));
        f.addView(UI.button(host, "Aplicar código", "tag", 1, new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String code = promo.getText().toString().trim();
                final String uid = Hub.user().id;
                Async.run(new Async.Job<com.flowlabs.hub.admin.core.Models.Quote>() {
                    @Override public com.flowlabs.hub.admin.core.Models.Quote run() throws Exception { return Hub.api().quote(uid, it.id, code); }
                    @Override public void ok(com.flowlabs.hub.admin.core.Models.Quote q) {
                        applied[0] = q.code;
                        if (q.code.isEmpty()) { total.setText("Total: " + Cards.price(q.total)); return; }
                        total.setText("Total: " + Cards.price(q.total) + "  (" + q.label + ")");
                        info.setText("De " + UI.coins(q.original) + " por " + UI.coins(q.total) + " FC · economia de " + UI.coins(q.discount));
                        info.setTextColor(Theme.success);
                    }
                    @Override public void err(Exception e) { applied[0] = ""; info.setText(Async.msg(e)); info.setTextColor(Theme.danger); }
                });
            }
        }));
        UI.dialog(host, "Comprar " + it.name, null, f, "Confirmar", new Runnable() {
            @Override public void run() { buy(it, applied[0]); }
        }, "Cancelar", false);
    }

    private void buy(final StoreItem it, final String promoCode) {
        final String uid = Hub.user().id;
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().purchase(uid, it.id, promoCode, Hub.deviceId()); return true; }
            @Override public void ok(Boolean v) {
                com.flowlabs.hub.admin.ui.Fx.success(host, "Compra concluída!", "\"" + it.name + "\" já está na sua Biblioteca.");
                host.refreshUser(host.reloader());
            }
            @Override public void err(Exception e) {
                String m = Async.msg(e);
                if (m.contains("Saldo insuficiente")) {
                    UI.dialog(host, "Saldo insuficiente", "Pegue a recompensa diária ou resgate um código de saldo.", null, "Resgatar código", new Runnable() {
                        @Override public void run() { Cards.redeem(host, host.reloader()); }
                    }, "Fechar", false);
                } else UI.alert(host, "Não foi possível comprar", m);
            }
        });
    }
}
