package com.flowlabs.hub.admin.pages;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.Notice;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.core.Models.Txn;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/** Cartões reutilizados em várias páginas. */
public final class Cards {
    private Cards() {}

    public static int typeColor(String type) {
        switch (type == null ? "" : type) {
            case "script": return Theme.accent;
            case "jogo": return Theme.success;
            case "apk": return Theme.info;
            case "arquivo": return Theme.warn;
            case "projeto": return Theme.accent2;
            case "site": return 0xFFF472B6;
            default: return Theme.accent;
        }
    }

    public static String price(long p) { return p <= 0 ? "Grátis" : UI.coins(p) + " FC"; }

    /** Cartão compacto de item (altura fixa, para caber na grade paginada). */
    public static LinearLayout item(Context c, StoreItem it, boolean owned, final View.OnClickListener click) {
        LinearLayout card = UI.card(c);
        card.setBackground(UI.ripple(c, UI.glass(c, 26, false), 26));
        card.setPadding(UI.dp(c, 14), UI.dp(c, 14), UI.dp(c, 14), UI.dp(c, 12));
        int tc = typeColor(it.type);
        LinearLayout head = UI.hbox(c);
        head.addView(thumb(c, it, 40));
        head.addView(UI.flex(c));
        if (!it.badge.isEmpty()) head.addView(UI.pill(c, it.badge.toUpperCase(), Theme.text));
        else if (it.featured) head.addView(UI.icon(c, "star", Theme.warn, 16));
        card.addView(head);
        TextView name = UI.ellipsize(UI.text(c, it.name, 15.5f, Theme.text, true), 1);
        name.setPadding(0, UI.dp(c, 10), 0, 0);
        card.addView(name);
        card.addView(UI.ellipsize(UI.caption(c, Models.typeLabel(it.type) + (it.game.isEmpty() ? "" : " · " + it.game)), 1));
        LinearLayout foot = UI.hbox(c);
        foot.setPadding(0, UI.dp(c, 8), 0, 0);
        if (owned) foot.addView(UI.pill(c, "ADQUIRIDO", Theme.success));
        else foot.addView(priceView(c, it, 14));
        foot.addView(UI.flex(c));
        if (!it.active) foot.addView(UI.pill(c, "OCULTO", Theme.danger));
        card.addView(foot);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { UI.press(v); click.onClick(v); }
        });
        return card;
    }

    /** Capa do item (se houver) ou ícone do tipo. */
    public static View thumb(Context c, StoreItem it, float sizeDp) {
        if (it.coverUrl == null || it.coverUrl.isEmpty()) return UI.iconTile(c, Models.typeIcon(it.type), typeColor(it.type), sizeDp);
        android.widget.ImageView iv = new android.widget.ImageView(c);
        iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(UI.solid(c, Theme.alpha(Theme.text, 0.08f), sizeDp * 0.32f));
        iv.setClipToOutline(true);
        iv.setLayoutParams(UI.lp(UI.dp(c, sizeDp), UI.dp(c, sizeDp)));
        com.flowlabs.hub.admin.ui.Files.loadInto(iv, it.coverUrl, 256);
        return iv;
    }

    /** Preço com o valor antigo riscado quando há promoção. */
    public static LinearLayout priceView(Context c, StoreItem it, float sp) {
        LinearLayout l = UI.hbox(c);
        if (it.price > 0) l.addView(UI.icon(c, "coin", Theme.warn, sp + 1));
        TextView p = UI.text(c, it.price <= 0 ? "Grátis" : UI.coins(it.price), sp, it.price <= 0 ? Theme.success : Theme.text, true);
        p.setPadding(UI.dp(c, it.price > 0 ? 5 : 0), 0, 0, 0);
        l.addView(p);
        if (it.oldPrice > it.price) {
            TextView o = UI.text(c, UI.coins(it.oldPrice), sp - 2, Theme.textFaint, false);
            o.setPaintFlags(o.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
            o.setPadding(UI.dp(c, 6), 0, 0, 0);
            l.addView(o);
        }
        return l;
    }

    /** Linha compacta de aviso. */
    public static LinearLayout noticeRow(Context c, Notice n) {
        int col = "promo".equals(n.kind) ? Theme.highlight() : "aviso".equals(n.kind) ? Theme.warn : Theme.info;
        String ic = "promo".equals(n.kind) ? "sparkle" : "aviso".equals(n.kind) ? "megaphone" : "info";
        LinearLayout r = UI.hbox(c);
        r.setPadding(UI.dp(c, 4), UI.dp(c, 6), UI.dp(c, 4), UI.dp(c, 6));
        r.addView(UI.icon(c, ic, col, 22));
        LinearLayout t = UI.vbox(c);
        t.setPadding(UI.dp(c, 14), 0, 0, 0);
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        t.addView(UI.ellipsize(UI.text(c, n.title, 15, Theme.text, true), 1));
        t.addView(UI.ellipsize(UI.caption(c, n.body), 1));
        r.addView(t);
        r.addView(UI.caption(c, UI.ago(n.createdAt)));
        return r;
    }

    public static LinearLayout notice(Context c, Notice n) {
        LinearLayout card = UI.card(c);
        int col = "promo".equals(n.kind) ? Theme.accent : "aviso".equals(n.kind) ? Theme.warn : Theme.info;
        String ic = "promo".equals(n.kind) ? "sparkle" : "aviso".equals(n.kind) ? "megaphone" : "info";
        LinearLayout h = UI.hbox(c);
        h.setGravity(Gravity.TOP);
        h.addView(UI.iconTile(c, ic, col, 40));
        LinearLayout tx = UI.vbox(c);
        tx.setPadding(UI.dp(c, 12), 0, 0, 0);
        tx.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout tl = UI.hbox(c);
        TextView t = UI.h3(c, n.title);
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        tl.addView(t);
        if (n.pinned) tl.addView(UI.pill(c, "FIXADO", col));
        tx.addView(tl);
        TextView b = UI.body(c, n.body);
        b.setPadding(0, UI.dp(c, 4), 0, UI.dp(c, 6));
        tx.addView(b);
        tx.addView(UI.caption(c, UI.ago(n.createdAt)));
        h.addView(tx);
        card.addView(h);
        return card;
    }

    public static LinearLayout txn(Context c, Txn t) {
        LinearLayout r = UI.hbox(c);
        r.setPadding(UI.dp(c, 4), UI.dp(c, 8), UI.dp(c, 4), UI.dp(c, 8));
        boolean in = t.delta >= 0;
        r.addView(UI.iconTile(c, in ? "plus" : "minus", in ? Theme.success : Theme.danger, 34));
        LinearLayout tx = UI.vbox(c);
        tx.setPadding(UI.dp(c, 12), 0, 0, 0);
        tx.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        TextView rs = UI.text(c, t.reason, 14, Theme.text, true);
        rs.setSingleLine(true);
        rs.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(rs);
        tx.addView(UI.caption(c, UI.date(t.at)));
        r.addView(tx);
        r.addView(UI.text(c, (in ? "+" : "−") + UI.coins(Math.abs(t.delta)), 15, in ? Theme.success : Theme.danger, true));
        return r;
    }

    /** Diálogo para resgatar um código (key). after roda depois do sucesso. */
    public static void redeem(final com.flowlabs.hub.admin.MainActivity host, final Runnable after) {
        UI.prompt(host, "Resgatar código", new String[]{"Ex.: FLOWLABS"}, null, null, "Resgatar", new UI.OnTexts() {
            @Override public void on(final String[] v) {
                final String uid = com.flowlabs.hub.admin.core.Hub.user().id;
                com.flowlabs.hub.admin.core.Async.run(new com.flowlabs.hub.admin.core.Async.Job<String>() {
                    @Override public String run() throws Exception { return com.flowlabs.hub.admin.core.Hub.api().redeemCode(uid, com.flowlabs.hub.admin.core.Hub.deviceId(), v[0]); }
                    @Override public void ok(String msg) {
                        com.flowlabs.hub.admin.ui.Fx.success(host, "Código resgatado!", msg);
                        host.refreshUser(after);
                    }
                    @Override public void err(Exception e) { UI.alert(host, "Não deu certo", com.flowlabs.hub.admin.core.Async.msg(e)); }
                });
            }
        });
    }

    /** Resgata a recompensa diária. */
    public static void daily(final com.flowlabs.hub.admin.MainActivity host, final Runnable after) {
        final String uid = com.flowlabs.hub.admin.core.Hub.user().id;
        com.flowlabs.hub.admin.core.Async.run(new com.flowlabs.hub.admin.core.Async.Job<Long>() {
            @Override public Long run() throws Exception { return com.flowlabs.hub.admin.core.Hub.api().claimDaily(uid); }
            @Override public void ok(Long amount) {
                com.flowlabs.hub.admin.ui.Fx.success(host, "Recompensa diária", "+" + UI.coins(amount) + " Flow Coins na sua carteira. Volte amanhã!");
                host.refreshUser(after);
            }
            @Override public void err(Exception e) { UI.alert(host, "Recompensa diária", com.flowlabs.hub.admin.core.Async.msg(e)); }
        });
    }

    /** Bloco grande de ação (como "Aplicativo / Jogo 2D" no FlowLabs Studio). */
    public static LinearLayout tile(Context c, String icon, String title, String sub, final View.OnClickListener click) {
        LinearLayout t = UI.vbox(c);
        t.setBackground(UI.ripple(c, UI.glass(c, 30, false), 30));
        int p = UI.dp(c, 16);
        t.setPadding(p, p, p, p);
        t.addView(UI.icon(c, icon, Theme.highlight(), 30));
        TextView tt = UI.ellipsize(UI.text(c, title, 17, Theme.text, true), 1);
        tt.setPadding(0, UI.dp(c, 12), 0, UI.dp(c, 2));
        t.addView(tt);
        t.addView(UI.ellipsize(UI.text(c, sub, 13.5f, Theme.textDim, false), 1));
        t.setClickable(true);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { UI.press(v); if (click != null) click.onClick(v); }
        });
        return t;
    }

    /** Bloco pequeno (ícone + nome), usado na grade de Ajustes. */
    public static LinearLayout miniTile(Context c, String icon, String label, final View.OnClickListener click) {
        LinearLayout t = UI.vbox(c);
        t.setGravity(android.view.Gravity.CENTER);
        t.setBackground(UI.ripple(c, UI.glass(c, 24, false), 24));
        t.setPadding(UI.dp(c, 6), UI.dp(c, 14), UI.dp(c, 6), UI.dp(c, 12));
        t.addView(UI.icon(c, icon, Theme.text, 26));
        TextView l = UI.ellipsize(UI.text(c, label, 13, Theme.text, false), 1);
        l.setGravity(android.view.Gravity.CENTER);
        l.setPadding(0, UI.dp(c, 8), 0, 0);
        t.addView(l, UI.lp(UI.MATCH, UI.WRAP));
        t.setClickable(true);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { UI.press(v); if (click != null) click.onClick(v); }
        });
        return t;
    }

    public static LinearLayout stat(Context c, String icon, String label, String value, int color) {
        LinearLayout card = UI.card(c);
        card.setPadding(UI.dp(c, 14), UI.dp(c, 12), UI.dp(c, 14), UI.dp(c, 12));
        LinearLayout h = UI.hbox(c);
        h.addView(UI.icon(c, icon, Theme.mono ? Theme.text : color, 20));
        TextView v = UI.text(c, value, 20, Theme.text, true);
        v.setPadding(UI.dp(c, 10), 0, 0, 0);
        v.setSingleLine(true);
        h.addView(v);
        card.addView(h);
        TextView l = UI.ellipsize(UI.caption(c, label), 1);
        l.setPadding(0, UI.dp(c, 4), 0, 0);
        card.addView(l);
        return card;
    }
}
