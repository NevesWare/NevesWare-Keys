package com.flowlabs.hub.admin.panel;

import android.graphics.Typeface;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.UI;

/**
 * Editor de item em abas (cada aba cabe numa tela): Info, Conteúdo e Venda.
 * Tudo da loja é editável: tipo, nome, textos, script, link, preço, preço "de", selo, visibilidade.
 */
public class ItemEditorPage extends Page {
    private final String itemId;
    private StoreItem item;
    private int tab;
    private EditText name, game, shortDesc, version, desc, content, url, price, oldPrice, badge;

    public ItemEditorPage(String itemId) { this.itemId = itemId; }

    @Override public String title() { return itemId == null ? "Novo item" : "Editar item"; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        if (item == null && itemId == null) item = new StoreItem();
        if (item != null) { form(root); return root; }
        Async.run(new Async.Job<StoreItem>() {
            @Override public StoreItem run() throws Exception { return Hub.api().getItem(itemId); }
            @Override public void ok(StoreItem it) { item = it; form(root); }
        });
        return root;
    }

    /** Guarda o que foi digitado na aba atual antes de trocar de aba/salvar. */
    private void collect() {
        if (name != null) { item.name = name.getText().toString().trim(); item.game = game.getText().toString().trim();
            item.shortDesc = shortDesc.getText().toString().trim();
            item.version = version.getText().toString().trim().isEmpty() ? "1.0" : version.getText().toString().trim(); }
        if (desc != null) { item.description = desc.getText().toString().trim(); item.content = content.getText().toString();
            item.downloadUrl = url.getText().toString().trim(); }
        if (price != null) { item.price = UI.parseLong(price.getText().toString(), -1);
            item.oldPrice = Math.max(0, UI.parseLong(oldPrice.getText().toString(), 0));
            item.badge = badge.getText().toString().trim(); }
    }

    private void form(final LinearLayout root) {
        root.removeAllViews();
        name = game = shortDesc = version = desc = content = url = price = oldPrice = badge = null;
        root.addView(UI.segmented(host, new String[]{"Info", "Conteúdo", "Venda"}, tab, new UI.OnIndex() {
            @Override public void on(int i) { collect(); tab = i; form(root); }
        }));
        root.addView(UI.space(host, 10));
        LinearLayout c = UI.card(host);
        root.addView(c);

        if (tab == 0) {
            HorizontalScrollView hs = new HorizontalScrollView(host);
            hs.setHorizontalScrollBarEnabled(false);
            final LinearLayout chips = UI.hbox(host);
            chips.setPadding(0, 0, 0, UI.dp(host, 12));
            hs.addView(chips);
            paintTypes(chips);
            c.addView(hs);
            name = field(c, "Nome", item.name);
            game = field(c, "Jogo / plataforma (ex.: Roblox Studio)", item.game);
            shortDesc = field(c, "Resumo (aparece no cartão)", item.shortDesc);
            version = field(c, "Versão", item.version);
        } else if (tab == 1) {
            desc = UI.area(host, "Descrição completa", 3);
            desc.setText(item.description);
            c.addView(UI.labeled(host, "Descrição", desc));
            content = UI.area(host, "Script (Luau) ou conteúdo liberado após a compra", 5);
            content.setTypeface(Typeface.MONOSPACE);
            content.setTextSize(12.5f);
            content.setText(item.content);
            c.addView(UI.labeled(host, "Script / conteúdo", content));
            url = UI.input(host, "https://…", false);
            url.setText(item.downloadUrl);
            c.addView(UI.labeled(host, "Link de download (APK, arquivo, projeto, site)", url));
        } else {
            LinearLayout pr = UI.hbox(host);
            price = UI.number(host, "0", false);
            price.setText(String.valueOf(item.price));
            View pl = UI.labeled(host, "Preço (FC, 0 = grátis)", price);
            pl.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            oldPrice = UI.number(host, "0", false);
            oldPrice.setText(String.valueOf(item.oldPrice));
            View ol = UI.labeled(host, "Preço \"de\" (promo)", oldPrice);
            ol.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
            pr.addView(pl);
            pr.addView(ol);
            c.addView(pr);
            badge = field(c, "Selo no cartão (ex.: NOVO, PROMO) — opcional", item.badge);
            c.addView(UI.toggleRow(host, "eye", "Ativo na loja", "Desligado = oculto para os clientes", item.active, new UI.OnBool() {
                @Override public void on(boolean on) { item.active = on; }
            }));
            c.addView(UI.toggleRow(host, "star", "Destaque", "Aparece primeiro na loja", item.featured, new UI.OnBool() {
                @Override public void on(boolean on) { item.featured = on; }
            }));
            if (itemId != null) c.addView(UI.caption(host, item.sales + " vendas · criado em " + UI.date(item.createdAt)));
        }

        LinearLayout btns = UI.hbox(host);
        LinearLayout save = UI.button(host, itemId == null ? "Publicar" : "Salvar", "check", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { collect(); save(); }
        });
        save.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        btns.addView(save);
        if (itemId != null) {
            LinearLayout del = UI.button(host, null, "trash", 2, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    UI.confirm(host, "Excluir item", "Excluir \"" + item.name + "\"? Quem já comprou perde o acesso.", "Excluir", true, new Runnable() {
                        @Override public void run() {
                            Async.run(new Async.Job<Boolean>() {
                                @Override public Boolean run() throws Exception { Hub.api().deleteItem(item.id); return true; }
                                @Override public void ok(Boolean x) { UI.toast(host, "Item excluído"); host.pop(); }
                            });
                        }
                    });
                }
            });
            del.setLayoutParams(UI.margins(UI.lp(UI.dp(host, 64), UI.WRAP), host, 10, 0, 0, 0));
            btns.addView(del);
        }
        root.addView(btns);
    }

    private EditText field(LinearLayout parent, String label, String value) {
        EditText e = UI.input(host, label, false);
        e.setText(value);
        parent.addView(UI.labeled(host, label, e));
        return e;
    }

    private void paintTypes(final LinearLayout chips) {
        chips.removeAllViews();
        for (int i = 0; i < Models.ITEM_TYPES.length; i++) {
            final String t = Models.ITEM_TYPES[i];
            chips.addView(UI.chip(host, Models.ITEM_TYPE_LABELS[i], t.equals(item.type), new View.OnClickListener() {
                @Override public void onClick(View v) { item.type = t; paintTypes(chips); }
            }));
        }
    }

    private void save() {
        if (item.oldPrice > 0 && item.oldPrice <= item.price) { UI.toast(host, "O preço \"de\" precisa ser maior que o preço atual"); return; }
        final StoreItem it = item;
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().saveItem(it); return true; }
            @Override public void ok(Boolean v) {
                host.pop();
                if (itemId == null) com.flowlabs.hub.admin.ui.Fx.success(host, "Item publicado!", "\"" + it.name + "\" já está na loja.");
                else UI.toast(host, "Alterações salvas");
            }
            @Override public void err(Exception e) { UI.alert(host, "Não foi possível salvar", Async.msg(e)); }
        });
    }
}
