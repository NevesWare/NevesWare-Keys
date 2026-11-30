package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.CoinPack;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.Fx;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/** Criar/editar pack de saldo em abas: Pack (moedas e preço), Status (disponível, esgotado, em breve…) e Vitrine. */
public class PackEditorPage extends Page {
    private final CoinPack p;
    private final boolean isNew;
    private int tab;
    private long promoDays;
    private EditText name, desc, coins, bonus, price, oldPrice, badge, stock, perUser, order, days;

    public PackEditorPage(CoinPack existing) {
        isNew = existing == null;
        p = isNew ? new CoinPack() : existing;
        promoDays = p.promoEndsAt > System.currentTimeMillis() ? (p.promoEndsAt - System.currentTimeMillis() + 86399999L) / 86400000L : 0;
    }

    @Override public String title() { return isNew ? "Novo pack de saldo" : p.name; }

    private void collect() {
        if (name != null) {
            p.name = name.getText().toString().trim();
            p.description = desc.getText().toString().trim();
            p.coins = Math.max(0, UI.parseLong(coins.getText().toString(), 0));
            p.bonusCoins = Math.max(0, UI.parseLong(bonus.getText().toString(), 0));
            p.priceCents = Math.max(0, UI.parseCents(price.getText().toString(), 0));
            p.oldPriceCents = Math.max(0, UI.parseCents(oldPrice.getText().toString(), 0));
        }
        if (stock != null) {
            p.stock = (int) Math.max(0, UI.parseLong(stock.getText().toString(), 0));
            p.perUser = (int) Math.max(0, UI.parseLong(perUser.getText().toString(), 0));
        }
        if (badge != null) {
            p.badge = badge.getText().toString().trim();
            p.sortOrder = (int) UI.parseLong(order.getText().toString(), 0);
            promoDays = Math.max(0, UI.parseLong(days.getText().toString(), 0));
        }
    }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        name = desc = coins = bonus = price = oldPrice = badge = stock = perUser = order = days = null;
        root.addView(UI.segmented(host, new String[]{"Pack", "Status", "Vitrine"}, tab, new UI.OnIndex() {
            @Override public void on(int i) { collect(); tab = i; host.reload(); }
        }));
        root.addView(UI.space(host, 10));
        LinearLayout c = UI.card(host);
        root.addView(c);

        if (tab == 0) {
            name = field(c, "Nome do pack", p.name, false);
            desc = field(c, "Descrição (ex.: inclui bônus de 20%)", p.description, false);
            LinearLayout r1 = UI.hbox(host);
            coins = UI.number(host, "1000", false); coins.setText(p.coins > 0 ? String.valueOf(p.coins) : "");
            View a = UI.labeled(host, "Flow Coins", coins); a.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            bonus = UI.number(host, "0", false); bonus.setText(String.valueOf(p.bonusCoins));
            View b = UI.labeled(host, "Bônus", bonus); b.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
            r1.addView(a); r1.addView(b);
            c.addView(r1);
            LinearLayout r2 = UI.hbox(host);
            price = UI.input(host, "9,90", false);
            price.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            price.setText(p.priceCents > 0 ? UI.centsText(p.priceCents) : "");
            View d = UI.labeled(host, "Preço (R$)", price); d.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            oldPrice = UI.input(host, "0,00", false);
            oldPrice.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            oldPrice.setText(p.oldPriceCents > 0 ? UI.centsText(p.oldPriceCents) : "");
            View e = UI.labeled(host, "Preço \"de\" (promo)", oldPrice); e.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
            r2.addView(d); r2.addView(e);
            c.addView(r2);
            if (p.coins > 0 && p.priceCents > 0) {
                c.addView(UI.caption(host, "≈ " + Models.brl(p.priceCents * 1000 / Math.max(1, p.totalCoins())) + " a cada 1.000 FC · total "
                        + UI.coins(p.totalCoins()) + " FC"));
            }
        } else if (tab == 1) {
            final String[] st = {CoinPack.AVAILABLE, CoinPack.SOLD_OUT, CoinPack.SOON, CoinPack.HIDDEN};
            int sel = 0;
            for (int i = 0; i < st.length; i++) if (st[i].equals(p.status)) sel = i;
            c.addView(UI.labeled(host, "Status na loja", UI.segmented(host, new String[]{"Disponível", "Esgotado", "Em breve", "Oculto"}, sel, new UI.OnIndex() {
                @Override public void on(int i) { collect(); p.status = st[i]; host.reload(); }
            })));
            TextView help = UI.caption(host, CoinPack.SOON.equals(p.status) ? "Aparece na loja com o selo EM BREVE, sem poder comprar."
                    : CoinPack.SOLD_OUT.equals(p.status) ? "Aparece como ESGOTADO." : CoinPack.HIDDEN.equals(p.status) ? "Não aparece para os clientes."
                    : "Os clientes podem comprar.");
            help.setPadding(UI.dp(host, 6), UI.dp(host, 6), 0, UI.dp(host, 10));
            c.addView(help);
            LinearLayout r = UI.hbox(host);
            stock = UI.number(host, "0", false); stock.setText(String.valueOf(p.stock));
            View a = UI.labeled(host, "Estoque (0 = ∞)", stock); a.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            perUser = UI.number(host, "0", false); perUser.setText(String.valueOf(p.perUser));
            View b = UI.labeled(host, "Limite por conta (0 = ∞)", perUser); b.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
            r.addView(a); r.addView(b);
            c.addView(r);
            c.addView(UI.caption(host, p.sold + " vendidos" + (p.stock > 0 ? " · " + Math.max(0, p.stock - p.sold) + " restantes" : "")
                    + " (o estoque esgota sozinho)"));
        } else {
            badge = field(c, "Selo (ex.: MAIS VENDIDO, MELHOR CUSTO)", p.badge, false);
            LinearLayout r = UI.hbox(host);
            order = UI.number(host, "0", true); order.setText(String.valueOf(p.sortOrder));
            View a = UI.labeled(host, "Ordem na vitrine", order); a.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            days = UI.number(host, "0", false); days.setText(String.valueOf(promoDays));
            View b = UI.labeled(host, "Promo acaba em (dias)", days); b.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
            r.addView(a); r.addView(b);
            c.addView(r);
            c.addView(UI.toggleRow(host, "star", "Destaque", "Borda em destaque na vitrine", p.featured, new UI.OnBool() {
                @Override public void on(boolean on) { p.featured = on; }
            }));
            c.addView(UI.caption(host, "A contagem da promoção aparece no cartão quando há preço \"de\" maior que o preço."));
        }

        LinearLayout btns = UI.hbox(host);
        LinearLayout save = UI.button(host, isNew ? "Publicar pack" : "Salvar", "check", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { collect(); save(); }
        });
        save.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        btns.addView(save);
        if (!isNew) {
            LinearLayout del = UI.button(host, null, "trash", 2, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    UI.confirm(host, "Remover pack", "Remover \"" + p.name + "\" da loja? Pedidos antigos continuam no histórico.", "Remover", true, new Runnable() {
                        @Override public void run() {
                            Async.run(new Async.Job<Boolean>() {
                                @Override public Boolean run() throws Exception { Hub.api().deletePack(p.id); return true; }
                                @Override public void ok(Boolean x) { UI.toast(host, "Pack removido"); host.pop(); }
                            });
                        }
                    });
                }
            });
            del.setLayoutParams(UI.margins(UI.lp(UI.dp(host, 64), UI.WRAP), host, 10, 0, 0, 0));
            btns.addView(del);
        }
        root.addView(btns);
        return root;
    }

    private EditText field(LinearLayout parent, String label, String value, boolean num) {
        EditText e = num ? UI.number(host, label, false) : UI.input(host, label, false);
        e.setText(value);
        parent.addView(UI.labeled(host, label, e));
        return e;
    }

    private void save() {
        p.promoEndsAt = promoDays > 0 ? System.currentTimeMillis() + promoDays * 86400000L : 0;
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().savePack(p); return true; }
            @Override public void ok(Boolean v) {
                host.pop();
                if (isNew) Fx.success(host, "Pack publicado!", p.name + " já está na loja de saldo.");
                else UI.toast(host, "Pack salvo");
            }
            @Override public void err(Exception e) { UI.alert(host, "Não foi possível salvar", Async.msg(e)); }
        });
    }

    static int statusColor(CoinPack p) {
        if (p.soldOut()) return Theme.danger;
        if (CoinPack.SOON.equals(p.status)) return Theme.info;
        if (CoinPack.HIDDEN.equals(p.status)) return Theme.textFaint;
        return Theme.success;
    }
}
