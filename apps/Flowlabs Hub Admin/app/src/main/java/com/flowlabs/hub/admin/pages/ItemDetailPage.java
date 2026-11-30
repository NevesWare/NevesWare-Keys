package com.flowlabs.hub.admin.pages;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.core.Prefs;
import com.flowlabs.hub.admin.ui.Icon;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.List;

public class ItemDetailPage extends Page {
    private final String itemId;
    private boolean showCode;

    public ItemDetailPage(String itemId) { this.itemId = itemId; }

    @Override public String title() { return "Detalhes"; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        root.addView(UI.caption(host, "Carregando…"));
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
        int tc = Cards.typeColor(it.type);
        boolean wide = host.wide();

        LinearLayout head = UI.card(host);
        LinearLayout hr = UI.hbox(host);
        hr.setGravity(Gravity.TOP);
        hr.addView(UI.iconTile(host, Models.typeIcon(it.type), tc, 64));
        LinearLayout tt = UI.vbox(host);
        tt.setPadding(UI.dp(host, 16), 0, UI.dp(host, 8), 0);
        tt.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        tt.addView(UI.h2(host, it.name));
        tt.addView(UI.caption(host, Models.typeLabel(it.type) + (it.game.isEmpty() ? "" : " • " + it.game) + " • v" + it.version));
        LinearLayout pills = UI.hbox(host);
        pills.setPadding(0, UI.dp(host, 8), 0, 0);
        pills.addView(UI.pill(host, owned ? "ADQUIRIDO" : Cards.price(it.price), owned ? Theme.success : Theme.warn));
        if (it.featured) {
            TextView s = UI.pill(host, "DESTAQUE", Theme.accent);
            ((LinearLayout.LayoutParams) s.getLayoutParams()).leftMargin = UI.dp(host, 6);
            pills.addView(s);
        }
        tt.addView(pills);
        hr.addView(tt);

        // favorito
        final boolean[] fav = {Prefs.favorites(Hub.user().id).contains(it.id)};
        final FrameLayout heart = UI.iconButton(host, "star", 42, null);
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
        root.addView(head);
        UI.animateIn(head, 0);

        LinearLayout desc = UI.card(host);
        desc.addView(UI.h3(host, "Descrição"));
        TextView d = UI.body(host, it.description.isEmpty() ? it.shortDesc : it.description);
        d.setPadding(0, UI.dp(host, 6), 0, 0);
        desc.addView(d);
        desc.addView(UI.divider(host));
        desc.addView(UI.caption(host, it.sales + " vendas • atualizado " + UI.date(it.updatedAt)));

        LinearLayout actions = UI.card(host);
        if (owned) {
            if ("script".equals(it.type) && !it.content.isEmpty()) {
                actions.addView(UI.h3(host, "Seu script"));
                TextView how = UI.caption(host, "Roblox Studio → View → Command Bar → cole o script → Enter.");
                how.setPadding(0, UI.dp(host, 4), 0, UI.dp(host, 12));
                actions.addView(how);
                actions.addView(UI.button(host, "Copiar script", "copy", 0, new View.OnClickListener() {
                    @Override public void onClick(View v) { UI.copy(host, it.name, it.content); }
                }));
                actions.addView(UI.space(host, 8));
                actions.addView(UI.button(host, showCode ? "Esconder código" : "Ver código", "code", 1, new View.OnClickListener() {
                    @Override public void onClick(View v) { showCode = !showCode; host.reload(); }
                }));
                if (showCode) {
                    LinearLayout code = UI.vbox(host);
                    code.setBackground(UI.solid(host, Theme.dark ? 0x66000000 : 0x110F1222, 14));
                    int p = UI.dp(host, 14);
                    code.setPadding(p, p, p, p);
                    HorizontalScrollView hs = new HorizontalScrollView(host);
                    hs.addView(UI.mono(host, it.content));
                    code.addView(hs);
                    code.setLayoutParams(UI.margins(UI.lp(UI.MATCH, UI.WRAP), host, 0, 12, 0, 0));
                    actions.addView(code);
                }
            } else {
                actions.addView(UI.h3(host, "Pronto para usar"));
                actions.addView(UI.space(host, 10));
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
            actions.addView(UI.h3(host, it.price <= 0 ? "Item gratuito" : "Comprar"));
            TextView bal = UI.caption(host, "Seu saldo: " + UI.coins(Hub.user().balance) + " FC");
            bal.setPadding(0, UI.dp(host, 4), 0, UI.dp(host, 12));
            actions.addView(bal);
            final boolean enough = Hub.user().balance >= it.price;
            LinearLayout buy = UI.button(host, it.price <= 0 ? "Obter grátis" : "Comprar por " + UI.coins(it.price) + " FC", "wallet", 0, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (!enough) {
                        UI.dialog(host, "Saldo insuficiente", "Você precisa de " + UI.coins(it.price - Hub.user().balance)
                                + " FC a mais. Pegue a recompensa diária ou resgate um código.", null, "Resgatar código", new Runnable() {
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

        if (wide) {
            LinearLayout row = UI.hbox(host);
            row.setGravity(Gravity.TOP);
            desc.setLayoutParams(UI.lp(0, UI.WRAP, 1.3f));
            actions.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 12, 0, 0, 12));
            row.addView(desc);
            row.addView(actions);
            root.addView(row);
            UI.animateIn(row, 1);
        } else {
            root.addView(actions);
            root.addView(desc);
            UI.animateIn(actions, 1);
            UI.animateIn(desc, 2);
        }
    }

    private void buy(final StoreItem it) {
        final String uid = Hub.user().id;
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().purchase(uid, it.id); return true; }
            @Override public void ok(Boolean v) {
                UI.toast(host, "Compra concluída!");
                host.refreshUser(host.reloader());
            }
            @Override public void err(Exception e) { UI.alert(host, "Não foi possível comprar", Async.msg(e)); }
        });
    }
}
