package com.flowlabs.hub.admin.pages;

import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.CoinPack;
import com.flowlabs.hub.admin.core.Models.Order;
import com.flowlabs.hub.admin.core.Models.Quote;
import com.flowlabs.hub.admin.ui.Fx;
import com.flowlabs.hub.admin.ui.Paged;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/**
 * Loja de saldo: packs de Flow Coins pagos por Pix.
 * Comprar → abre um atendimento no suporte com o Pix → cliente envia o comprovante → equipe libera o código.
 */
public class CoinShopPage extends Page {

    @Override public String title() { return "Comprar Flow Coins"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        LinearLayout head = UI.card(host);
        head.setBackground(UI.glass(host, 30, true));
        LinearLayout hr = UI.hbox(host);
        hr.addView(UI.icon(host, "coin", Theme.warn, 28));
        LinearLayout ht = UI.vbox(host);
        ht.setPadding(UI.dp(host, 12), 0, 0, 0);
        ht.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        ht.addView(UI.text(host, UI.coins(Hub.user().balance) + " FC", 22, Theme.text, true));
        ht.addView(UI.caption(host, "Pagamento por Pix · liberação pelo suporte"));
        hr.addView(ht);
        hr.addView(UI.button(host, "Pedidos", "wallet", 1, new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new OrdersPage()); }
        }));
        ((LinearLayout.LayoutParams) hr.getChildAt(2).getLayoutParams()).width = UI.WRAP;
        head.addView(hr);
        root.addView(head);

        LinearLayout steps = UI.hbox(host);
        String[][] st = {{"cart", "Escolha"}, {"copy", "Pague o Pix"}, {"image", "Envie o comprovante"}, {"key", "Resgate o código"}};
        for (String[] s : st) {
            LinearLayout c = UI.vbox(host);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            c.addView(UI.icon(host, s[0], Theme.textDim, 20));
            TextView l = UI.centered(UI.text(host, s[1], 11, Theme.textDim, false));
            l.setMaxLines(2);
            c.addView(l);
            steps.addView(c);
        }
        steps.setPadding(0, UI.dp(host, 2), 0, UI.dp(host, 10));
        root.addView(steps);

        final LinearLayout list = UI.vbox(host);
        list.addView(Fx.skeleton(host, 4, 150, 2));
        root.addView(list);
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception { return new Object[]{Hub.api().listPacks(false), Hub.api().getConfig()}; }
            @SuppressWarnings("unchecked")
            @Override public void ok(Object[] r) {
                list.removeAllViews();
                List<CoinPack> packs = (List<CoinPack>) r[0];
                AppConfig cfg = (AppConfig) r[1];
                if (!cfg.coinShopEnabled) { list.addView(UI.empty(host, "lock", "Loja de saldo fechada", "Volte mais tarde ou fale com o suporte.")); return; }
                if (packs.isEmpty()) { list.addView(UI.empty(host, "coin", "Nenhum pack no momento", "A equipe vai adicionar novos packs em breve.")); return; }
                List<View> cards = new ArrayList<View>();
                for (CoinPack p : packs) cards.add(card(p));
                int cols = Math.max(2, host.cols(170));
                list.addView(new Paged(host, cards, cols, cols * host.rowsFit(176, 150 + 60 + 52), 10));
                for (int i = 0; i < Math.min(cards.size(), 4); i++) UI.animateIn(cards.get(i), i);
            }
        });
        return root;
    }

    private View card(final CoinPack p) {
        LinearLayout c = UI.card(host);
        boolean ok = p.buyable();
        GradientDrawable g = UI.glass(host, 26, p.featured);
        if (p.featured && ok) g.setStroke(Math.max(1, UI.dp(host, 2)), Theme.alpha(Theme.highlight(), 0.6f));
        c.setBackground(UI.ripple(host, g, 26));
        c.setPadding(UI.dp(host, 14), UI.dp(host, 14), UI.dp(host, 14), UI.dp(host, 12));
        LinearLayout top = UI.hbox(host);
        top.addView(UI.icon(host, "coin", Theme.warn, 22));
        top.addView(UI.flex(host));
        if (!ok) top.addView(UI.pill(host, p.statusLabel().toUpperCase(), p.soldOut() ? Theme.danger : Theme.textDim));
        else if (!p.badge.isEmpty()) top.addView(UI.pill(host, p.badge.toUpperCase(), Theme.text));
        c.addView(top);
        TextView coins = UI.text(host, UI.coins(p.coins), 24, Theme.text, true);
        coins.setPadding(0, UI.dp(host, 8), 0, 0);
        c.addView(coins);
        c.addView(UI.ellipsize(UI.text(host, p.bonusCoins > 0 ? "+" + UI.coins(p.bonusCoins) + " bônus" : p.name, 12.5f,
                p.bonusCoins > 0 ? Theme.success : Theme.textDim, true), 1));
        LinearLayout pr = UI.hbox(host);
        pr.setPadding(0, UI.dp(host, 8), 0, 0);
        pr.addView(UI.text(host, Models.brl(p.priceCents), 16, Theme.text, true));
        if (p.promoActive()) {
            TextView old = UI.text(host, Models.brl(p.oldPriceCents), 12, Theme.textFaint, false);
            old.setPaintFlags(old.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            old.setPadding(UI.dp(host, 6), 0, 0, 0);
            pr.addView(old);
        }
        c.addView(pr);
        String foot = "";
        if (p.promoActive() && p.promoEndsAt > 0) {
            long ms = p.promoEndsAt - System.currentTimeMillis();
            foot = "Promo acaba em " + (ms / 86400000L > 0 ? (ms / 86400000L) + "d " : "") + ((ms / 3600000L) % 24) + "h";
        } else if (p.stock > 0 && ok) foot = (p.stock - p.sold) + " restantes";
        if (!foot.isEmpty()) c.addView(UI.ellipsize(UI.text(host, foot, 11.5f, Theme.warn, true), 1));
        if (!ok) c.setAlpha(0.55f);
        c.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                UI.press(v);
                if (!p.buyable()) { UI.toast(host, "Este pack está " + p.statusLabel().toLowerCase()); return; }
                checkout(p);
            }
        });
        return c;
    }

    private void checkout(final CoinPack p) {
        LinearLayout f = UI.vbox(host);
        TextView what = UI.centered(UI.text(host, UI.coins(p.totalCoins()) + " Flow Coins", 22, Theme.text, true));
        f.addView(what);
        if (!p.description.isEmpty()) f.addView(UI.centered(UI.caption(host, p.description)));
        f.addView(UI.space(host, 10));
        final EditText promo = UI.input(host, "Código promocional (opcional)", false);
        promo.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        f.addView(promo);
        final TextView total = UI.centered(UI.text(host, "Total: " + Models.brl(p.priceCents), 18, Theme.text, true));
        f.addView(total);
        final TextView info = UI.centered(UI.caption(host, "Você vai pagar por Pix e enviar o comprovante no suporte."));
        f.addView(info);
        final String[] applied = {""};
        f.addView(UI.space(host, 8));
        f.addView(UI.button(host, "Aplicar código", "tag", 1, new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String code = promo.getText().toString().trim();
                final String uid = Hub.user().id;
                Async.run(new Async.Job<Quote>() {
                    @Override public Quote run() throws Exception { return Hub.api().quotePack(uid, p.id, code); }
                    @Override public void ok(Quote q) {
                        applied[0] = q.code;
                        total.setText("Total: " + Models.brl(q.total) + (q.code.isEmpty() ? "" : "  (" + q.label + ")"));
                        if (!q.code.isEmpty()) {
                            info.setText("De " + Models.brl(q.original) + " por " + Models.brl(q.total) + " · economia de " + Models.brl(q.discount));
                            info.setTextColor(Theme.success);
                        }
                    }
                    @Override public void err(Exception e) { applied[0] = ""; info.setText(Async.msg(e)); info.setTextColor(Theme.danger); }
                });
            }
        }));
        UI.dialog(host, p.name, null, f, "Gerar pedido Pix", new Runnable() {
            @Override public void run() { order(p, applied[0]); }
        }, "Cancelar", false);
    }

    private void order(final CoinPack p, final String promo) {
        final Models.User u = Hub.user();
        Async.run(new Async.Job<Order>() {
            @Override public Order run() throws Exception { return Hub.api().createOrder(u, p.id, promo); }
            @Override public void ok(Order o) {
                host.push(new TicketPage(o.ticketId, false));
                UI.toast(host, "Pedido criado! Pague o Pix e envie o comprovante.");
            }
            @Override public void err(Exception e) { UI.alert(host, "Não foi possível criar o pedido", Async.msg(e)); }
        });
    }
}
