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

/** Criar / editar um item da loja: tipo, preço, conteúdo do script, link de download, visibilidade. */
public class ItemEditorPage extends Page {
    private final String itemId;
    private StoreItem item;
    private LinearLayout typeChips;
    private EditText name, game, shortDesc, desc, price, version, content, url;

    public ItemEditorPage(String itemId) { this.itemId = itemId; }

    @Override public String title() { return itemId == null ? "Novo item" : "Editar item"; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        if (item != null) { form(root); return root; }
        if (itemId == null) {
            item = new StoreItem();
            form(root);
        } else {
            Async.run(new Async.Job<StoreItem>() {
                @Override public StoreItem run() throws Exception { return Hub.api().getItem(itemId); }
                @Override public void ok(StoreItem it) { item = it; form(root); }
            });
        }
        return root;
    }

    private void form(LinearLayout root) {
        root.removeAllViews();
        root.addView(UI.section(host, "Tipo"));
        HorizontalScrollView hs = new HorizontalScrollView(host);
        hs.setHorizontalScrollBarEnabled(false);
        typeChips = UI.hbox(host);
        hs.addView(typeChips);
        root.addView(hs);
        paintTypes();

        LinearLayout c = UI.card(host);
        c.setLayoutParams(UI.margins(UI.lp(UI.MATCH, UI.WRAP), host, 0, 12, 0, 12));
        name = field(c, "Nome", item.name);
        game = field(c, "Jogo / plataforma (ex.: Roblox Studio)", item.game);
        shortDesc = field(c, "Resumo (aparece no cartão)", item.shortDesc);
        desc = UI.area(host, "Descrição completa", 4);
        desc.setText(item.description);
        c.addView(UI.labeled(host, "Descrição completa", desc));
        LinearLayout pr = UI.hbox(host);
        price = UI.number(host, "0", false);
        price.setText(String.valueOf(item.price));
        View pl = UI.labeled(host, "Preço (Flow Coins, 0 = grátis)", price);
        pl.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        version = UI.input(host, "1.0", false);
        version.setText(item.version);
        View vl = UI.labeled(host, "Versão", version);
        vl.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
        pr.addView(pl);
        pr.addView(vl);
        c.addView(pr);
        root.addView(c);

        root.addView(UI.section(host, "Conteúdo"));
        LinearLayout cc = UI.card(host);
        content = UI.area(host, "Cole aqui o script (Luau) ou o conteúdo de texto", 8);
        content.setTypeface(Typeface.MONOSPACE);
        content.setTextSize(12.5f);
        content.setText(item.content);
        cc.addView(UI.labeled(host, "Script / conteúdo (liberado após a compra)", content));
        url = UI.input(host, "https://…", false);
        url.setText(item.downloadUrl);
        cc.addView(UI.labeled(host, "Link de download (APK, arquivo, projeto, site)", url));
        root.addView(cc);

        root.addView(UI.section(host, "Visibilidade"));
        LinearLayout vc = UI.card(host);
        vc.addView(UI.toggleRow(host, "eye", "Ativo na loja", "Desligado = oculto para os clientes", item.active, new UI.OnBool() {
            @Override public void on(boolean on) { item.active = on; }
        }));
        vc.addView(UI.toggleRow(host, "star", "Destaque", "Aparece em Destaques no início", item.featured, new UI.OnBool() {
            @Override public void on(boolean on) { item.featured = on; }
        }));
        root.addView(vc);

        root.addView(UI.button(host, itemId == null ? "Publicar item" : "Salvar alterações", "check", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { save(); }
        }));
        if (itemId != null) {
            root.addView(UI.space(host, 8));
            root.addView(UI.button(host, "Excluir item", "trash", 2, new View.OnClickListener() {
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
            }));
            root.addView(UI.space(host, 8));
            root.addView(UI.caption(host, item.sales + " vendas • criado em " + UI.date(item.createdAt)));
        }
    }

    private EditText field(LinearLayout parent, String label, String value) {
        EditText e = UI.input(host, label, false);
        e.setText(value);
        parent.addView(UI.labeled(host, label, e));
        return e;
    }

    private void paintTypes() {
        typeChips.removeAllViews();
        for (int i = 0; i < Models.ITEM_TYPES.length; i++) {
            final String t = Models.ITEM_TYPES[i];
            typeChips.addView(UI.chip(host, Models.ITEM_TYPE_LABELS[i], t.equals(item.type), new View.OnClickListener() {
                @Override public void onClick(View v) { item.type = t; paintTypes(); }
            }));
        }
    }

    private void save() {
        item.name = name.getText().toString().trim();
        item.game = game.getText().toString().trim();
        item.shortDesc = shortDesc.getText().toString().trim();
        item.description = desc.getText().toString().trim();
        item.price = UI.parseLong(price.getText().toString(), -1);
        item.version = version.getText().toString().trim().isEmpty() ? "1.0" : version.getText().toString().trim();
        item.content = content.getText().toString();
        item.downloadUrl = url.getText().toString().trim();
        final StoreItem it = item;
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().saveItem(it); return true; }
            @Override public void ok(Boolean v) {
                UI.toast(host, itemId == null ? "Item publicado!" : "Alterações salvas");
                host.pop();
            }
            @Override public void err(Exception e) { UI.alert(host, "Não foi possível salvar", Async.msg(e)); }
        });
    }
}
