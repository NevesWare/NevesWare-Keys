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

    public static LinearLayout item(Context c, StoreItem it, boolean owned, View.OnClickListener click) {
        LinearLayout card = UI.card(c);
        card.setBackground(UI.ripple(c, UI.glass(c, 22, false), 22));
        int tc = typeColor(it.type);
        LinearLayout head = UI.hbox(c);
        head.addView(UI.iconTile(c, Models.typeIcon(it.type), tc, 44));
        LinearLayout tt = UI.vbox(c);
        tt.setPadding(UI.dp(c, 12), 0, 0, 0);
        tt.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        TextView name = UI.h3(c, it.name);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        tt.addView(name);
        tt.addView(UI.caption(c, Models.typeLabel(it.type) + (it.game.isEmpty() ? "" : " • " + it.game)));
        head.addView(tt);
        card.addView(head);
        TextView d = UI.body(c, it.shortDesc);
        d.setMaxLines(2);
        d.setEllipsize(TextUtils.TruncateAt.END);
        d.setPadding(0, UI.dp(c, 10), 0, UI.dp(c, 12));
        card.addView(d);
        LinearLayout foot = UI.hbox(c);
        if (owned) foot.addView(UI.pill(c, "ADQUIRIDO", Theme.success));
        else foot.addView(UI.pill(c, price(it.price), it.price <= 0 ? Theme.success : Theme.warn));
        foot.addView(UI.flex(c));
        if (it.featured) foot.addView(UI.icon(c, "star", Theme.warn, 16));
        if (!it.active) foot.addView(UI.pill(c, "OCULTO", Theme.danger));
        card.addView(foot);
        card.setOnClickListener(v -> { UI.press(v); click.onClick(v); });
        return card;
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

    public static LinearLayout stat(Context c, String icon, String label, String value, int color) {
        LinearLayout card = UI.card(c);
        card.addView(UI.iconTile(c, icon, color, 36));
        TextView v = UI.text(c, value, 22, Theme.text, true);
        v.setPadding(0, UI.dp(c, 10), 0, 0);
        card.addView(v);
        card.addView(UI.caption(c, label));
        return card;
    }
}
