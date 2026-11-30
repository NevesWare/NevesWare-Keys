package com.flowlabs.hub.admin.panel;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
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
    private EditText name, game, shortDesc, version, desc, content, url, price, oldPrice, badge, stock;
    private android.widget.TextView fileInfo;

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
        if (stock != null) item.stock = (int) Math.max(0, UI.parseLong(stock.getText().toString(), 0));
        if (price != null) { item.price = UI.parseLong(price.getText().toString(), -1);
            item.oldPrice = Math.max(0, UI.parseLong(oldPrice.getText().toString(), 0));
            item.badge = badge.getText().toString().trim(); }
    }

    private void form(final LinearLayout root) {
        root.removeAllViews();
        name = game = shortDesc = version = desc = content = url = price = oldPrice = badge = stock = null;
        String[] tabs = itemId == null ? new String[]{"Info", "Arquivo", "Venda"} : new String[]{"Info", "Arquivo", "Venda", "Códigos"};
        root.addView(UI.segmented(host, tabs, tab, new UI.OnIndex() {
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
            fileInfo = UI.caption(host, fileLabel());
            LinearLayout fr = UI.hbox(host);
            fr.addView(com.flowlabs.hub.admin.pages.Cards.thumb(host, item, 52));
            LinearLayout ft = UI.vbox(host);
            ft.setPadding(UI.dp(host, 12), 0, 0, 0);
            ft.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            ft.addView(UI.text(host, "Arquivo à venda", 15, com.flowlabs.hub.admin.ui.Theme.text, true));
            ft.addView(fileInfo);
            fr.addView(ft);
            c.addView(fr);
            LinearLayout fb = UI.hbox(host);
            fb.setPadding(0, UI.dp(host, 10), 0, UI.dp(host, 6));
            LinearLayout up = UI.button(host, "Enviar arquivo", "upload", 0, new View.OnClickListener() {
                @Override public void onClick(View v) { collect(); com.flowlabs.hub.admin.ui.Files.pickAny(host, com.flowlabs.hub.admin.ui.Files.PICK_FILE); }
            });
            up.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            LinearLayout cv = UI.button(host, "Capa", "image", 1, new View.OnClickListener() {
                @Override public void onClick(View v) { collect(); com.flowlabs.hub.admin.ui.Files.pickImage(host, com.flowlabs.hub.admin.ui.Files.PICK_COVER); }
            });
            cv.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 0.7f), host, 10, 0, 0, 0));
            fb.addView(up); fb.addView(cv);
            c.addView(fb);
            c.addView(UI.caption(host, "Qualquer tipo: APK, ZIP, pasta compactada, imagem, planilha, código, PDF…"));
            c.addView(UI.space(host, 8));
            desc = UI.area(host, "Descrição completa", 2);
            desc.setText(item.description);
            c.addView(UI.labeled(host, "Descrição", desc));
            content = UI.area(host, "Script ou texto liberado após a compra (opcional)", 3);
            content.setTypeface(Typeface.MONOSPACE);
            content.setTextSize(12.5f);
            content.setText(item.content);
            c.addView(UI.labeled(host, "Script / conteúdo", content));
            url = UI.input(host, "https://… (preenchido ao enviar arquivo)", false);
            url.setText(item.downloadUrl);
            c.addView(UI.labeled(host, "Link do arquivo / site", url));
        } else if (tab == 3) {
            codesTab(c);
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
            LinearLayout br = UI.hbox(host);
            badge = UI.input(host, "NOVO, PROMO…", false);
            badge.setText(item.badge);
            View bl = UI.labeled(host, "Selo no cartão", badge);
            bl.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            stock = UI.number(host, "0", false);
            stock.setText(String.valueOf(item.stock));
            View sl = UI.labeled(host, "Estoque (0 = ∞)", stock);
            sl.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 0.8f), host, 10, 0, 0, 0));
            br.addView(bl); br.addView(sl);
            c.addView(br);
            c.addView(UI.toggleRow(host, "eye", "Ativo na loja", "Desligado = oculto para os clientes", item.active, new UI.OnBool() {
                @Override public void on(boolean on) { item.active = on; }
            }));
            c.addView(UI.toggleRow(host, "star", "Destaque", "Aparece primeiro na loja", item.featured, new UI.OnBool() {
                @Override public void on(boolean on) { item.featured = on; }
            }));
            if (itemId != null) c.addView(UI.caption(host, item.sales + " vendas · criado em " + UI.date(item.createdAt)));
        }

        if (tab == 3) return;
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

    private String fileLabel() {
        if (item.fileName.isEmpty()) return item.downloadUrl.isEmpty() ? "Nenhum arquivo enviado" : "Link externo";
        return item.fileName + (item.fileSize > 0 ? " · " + com.flowlabs.hub.admin.core.Models.size(item.fileSize) : "");
    }

    /** Aba Códigos: gerar keys que liberam este item e ver as que já existem. */
    private void codesTab(final LinearLayout c) {
        c.addView(UI.text(host, "Keys deste item", 16, com.flowlabs.hub.admin.ui.Theme.text, true));
        c.addView(UI.caption(host, "Códigos que liberam \"" + item.name + "\" direto na biblioteca, com limite de usos, por conta e por aparelho."));
        c.addView(UI.space(host, 10));
        c.addView(UI.button(host, "Gerar keys deste item", "key", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(CodeEditorPage.forItem(item.id, item.name)); }
        }));
        c.addView(UI.space(host, 6));
        c.addView(UI.button(host, "Código promocional deste item", "tag", 1, new View.OnClickListener() {
            @Override public void onClick(View v) {
                CodeEditorPage p = CodeEditorPage.forItem(item.id, item.name);
                p.asPromo();
                host.push(p);
            }
        }));
        final LinearLayout list = UI.vbox(host);
        list.setPadding(0, UI.dp(host, 10), 0, 0);
        c.addView(list);
        Async.run(new Async.Job<java.util.List<com.flowlabs.hub.admin.core.Models.Code>>() {
            @Override public java.util.List<com.flowlabs.hub.admin.core.Models.Code> run() throws Exception { return Hub.api().listCodes(); }
            @Override public void ok(java.util.List<com.flowlabs.hub.admin.core.Models.Code> all) {
                java.util.List<View> rows = new java.util.ArrayList<View>();
                int free = 0;
                StringBuilder unused = new StringBuilder();
                for (final com.flowlabs.hub.admin.core.Models.Code k : all) {
                    if (!item.id.equals(k.itemId)) continue;
                    if (k.usable() && com.flowlabs.hub.admin.core.Models.Code.ITEM.equals(k.kind)) { free++; unused.append(k.code).append('\n'); }
                    rows.add(UI.row(host, com.flowlabs.hub.admin.core.Models.Code.PROMO.equals(k.kind) ? "tag" : "key", k.code,
                            k.summary() + " · " + k.uses + (k.maxUses > 0 ? "/" + k.maxUses : "") + " usos", new View.OnClickListener() {
                                @Override public void onClick(View v) { host.push(new CodeEditorPage(k)); }
                            }));
                }
                if (rows.isEmpty()) { list.addView(UI.caption(host, "Nenhum código deste item ainda.")); return; }
                final String allFree = unused.toString().trim();
                if (free > 0) list.addView(UI.button(host, "Copiar " + free + " keys disponíveis", "copy", 1, new View.OnClickListener() {
                    @Override public void onClick(View v) { UI.copy(host, "Keys", allFree); }
                }));
                list.addView(new com.flowlabs.hub.admin.ui.Paged(host, rows, 1, host.rowsFit(62, 400), 0));
            }
        });
    }

    @Override public void onResult(int req, int res, Intent data) {
        if (res != Activity.RESULT_OK || data == null || data.getData() == null) return;
        if (req != com.flowlabs.hub.admin.ui.Files.PICK_FILE && req != com.flowlabs.hub.admin.ui.Files.PICK_COVER) return;
        final boolean cover = req == com.flowlabs.hub.admin.ui.Files.PICK_COVER;
        final Uri uri = data.getData();
        UI.toast(host, cover ? "Enviando capa…" : "Enviando arquivo…");
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception {
                com.flowlabs.hub.admin.ui.Files.Picked p = cover
                        ? com.flowlabs.hub.admin.ui.Files.compressImage(host, uri, 1280)
                        : com.flowlabs.hub.admin.ui.Files.copyToCache(host, uri);
                String link = Hub.api().uploadFile(p.path, p.name, cover ? "capas" : "itens");
                return new Object[]{p, link};
            }
            @Override public void ok(Object[] r) {
                com.flowlabs.hub.admin.ui.Files.Picked p = (com.flowlabs.hub.admin.ui.Files.Picked) r[0];
                String link = (String) r[1];
                if (cover) item.coverUrl = link;
                else {
                    item.downloadUrl = link;
                    item.fileName = p.name;
                    item.fileSize = p.size;
                    item.fileMime = p.mime;
                    if (item.name.isEmpty()) item.name = p.name.replaceAll("\\.[^.]+$", "");
                    String t = com.flowlabs.hub.admin.core.Models.typeForFile(p.name);
                    if ("script".equals(item.type) || item.id == null) item.type = t;
                }
                UI.toast(host, cover ? "Capa enviada" : "Arquivo enviado: " + p.name);
                host.reload();
            }
            @Override public void err(Exception e) { UI.alert(host, "Falha no envio", Async.msg(e)); }
        });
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
