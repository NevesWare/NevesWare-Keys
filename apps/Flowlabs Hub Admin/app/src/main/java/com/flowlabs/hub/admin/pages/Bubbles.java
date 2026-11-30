package com.flowlabs.hub.admin.pages;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.flowlabs.hub.admin.ui.Avatar;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/** Peças de conversa estilo WhatsApp (chat global e tickets). */
final class Bubbles {
    private Bubbles() {}

    interface OnSend { void send(String text, EditText field); }

    static final int TICK_NONE = -1, TICK_SENT = 0, TICK_SEEN = 1;

    static int mineBg() { return Theme.mono ? (Theme.dark ? 0xFF2E2E33 : 0xFF1C1C1F) : Theme.accent; }
    static int mineFg() { return Theme.mono ? 0xFFF5F5F7 : Theme.onAccent; }

    /** Balão com "rabinho" (canto reto do lado de quem falou), hora e tiques. */
    static LinearLayout bubble(Context c, String nick, String role, String text, long at, boolean mine, boolean showNick, int tick) {
        return bubble(c, nick, role, text, "", at, mine, showNick, tick);
    }

    static LinearLayout bubble(final Context c, String nick, String role, String text, final String imageUrl, long at, boolean mine, boolean showNick, int tick) {
        LinearLayout wrap = UI.vbox(c);
        wrap.setGravity(mine ? Gravity.END : Gravity.START);
        wrap.setPadding(mine ? UI.dp(c, 48) : 0, UI.dp(c, 2), mine ? 0 : UI.dp(c, 48), UI.dp(c, 2));
        LinearLayout b = UI.vbox(c);
        float r = UI.dp(c, 18), s = UI.dp(c, 5);
        GradientDrawable g = new GradientDrawable();
        g.setColor(mine ? mineBg() : (Theme.dark ? 0xFF1E1E21 : 0xFFFFFFFF));
        if (!mine) g.setStroke(Math.max(1, UI.dp(c, 1)), Theme.stroke);
        g.setCornerRadii(mine ? new float[]{r, r, s, s, r, r, r, r} : new float[]{s, s, r, r, r, r, r, r});
        b.setBackground(g);
        b.setPadding(UI.dp(c, 12), UI.dp(c, 7), UI.dp(c, 12), UI.dp(c, 6));
        int fg = mine ? mineFg() : Theme.text;
        if (showNick && !mine) {
            LinearLayout who = UI.hbox(c);
            who.addView(UI.text(c, nick, 12.5f, UI.roleColor(role) == Theme.textFaint ? Theme.info : UI.roleColor(role), true));
            if (role != null && !"user".equals(role)) {
                TextView p = UI.text(c, " · " + UI.roleLabel(role), 10.5f, Theme.textFaint, true);
                who.addView(p);
            }
            who.setPadding(0, 0, 0, UI.dp(c, 2));
            b.addView(who);
        }
        if (imageUrl != null && !imageUrl.isEmpty()) {
            android.widget.ImageView iv = new android.widget.ImageView(c);
            iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(UI.solid(c, Theme.alpha(Theme.text, 0.08f), 14));
            iv.setClipToOutline(true);
            com.flowlabs.hub.admin.ui.Files.loadInto(iv, imageUrl, 720);
            iv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { if (c instanceof android.app.Activity) com.flowlabs.hub.admin.ui.Files.viewImage((android.app.Activity) c, imageUrl); }
            });
            LinearLayout.LayoutParams ip = UI.lp(UI.dp(c, 220), UI.dp(c, 180));
            ip.topMargin = UI.dp(c, 2);
            ip.bottomMargin = UI.dp(c, 4);
            b.addView(iv, ip);
        }
        if (text != null && !text.isEmpty()) {
            TextView t = UI.text(c, text, 15, fg, false);
            t.setMaxWidth(Math.min((int) (c.getResources().getDisplayMetrics().widthPixels * 0.74f), UI.dp(c, 520)));
            b.addView(t);
        }
        LinearLayout meta = UI.hbox(c);
        meta.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        meta.addView(UI.text(c, UI.time(at), 10.5f, mine ? Theme.alpha(fg, 0.65f) : Theme.textFaint, false));
        if (mine && tick != TICK_NONE) {
            View ic = UI.icon(c, tick == TICK_SEEN ? "ticks" : "tick", tick == TICK_SEEN ? Theme.info : Theme.alpha(fg, 0.65f), 15);
            LinearLayout.LayoutParams lp = UI.lp(UI.dp(c, 15), UI.dp(c, 15));
            lp.leftMargin = UI.dp(c, 4);
            ic.setLayoutParams(lp);
            meta.addView(ic);
        }
        b.addView(meta, UI.lp(UI.MATCH, UI.WRAP));
        b.setLayoutParams(UI.lp(UI.WRAP, UI.WRAP));
        wrap.addView(b);
        wrap.setLayoutParams(UI.lp(UI.MATCH, UI.WRAP));
        return wrap;
    }

    /** Separador de data ("Hoje", "Ontem", 12/03/2026). */
    static View dateChip(Context c, long at) {
        long day = 86400000L, today = System.currentTimeMillis() / day, d = at / day;
        String label = d == today ? "Hoje" : d == today - 1 ? "Ontem" : UI.day(at);
        LinearLayout box = UI.vbox(c);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, UI.dp(c, 8), 0, UI.dp(c, 6));
        TextView t = UI.text(c, label, 12, Theme.textDim, true);
        t.setBackground(UI.glass(c, 99, true));
        t.setPadding(UI.dp(c, 12), UI.dp(c, 4), UI.dp(c, 12), UI.dp(c, 4));
        box.addView(t);
        return box;
    }

    static boolean sameDay(long a, long b) { return a / 86400000L == b / 86400000L; }

    /** Cabeçalho da conversa (avatar, nome, status). */
    static LinearLayout header(Context c, String iconOrNull, String nickForAvatar, TextView title, TextView status, View right) {
        LinearLayout h = UI.hbox(c);
        h.setBackground(UI.glass(c, 26, true));
        h.setPadding(UI.dp(c, 12), UI.dp(c, 10), UI.dp(c, 12), UI.dp(c, 10));
        if (iconOrNull != null) h.addView(UI.iconTile(c, iconOrNull, Theme.accent, 42));
        else {
            Avatar av = new Avatar(c).set(nickForAvatar, null);
            av.setLayoutParams(UI.lp(UI.dp(c, 42), UI.dp(c, 42)));
            h.addView(av);
        }
        LinearLayout t = UI.vbox(c);
        t.setPadding(UI.dp(c, 12), 0, UI.dp(c, 8), 0);
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        t.addView(title);
        t.addView(status);
        h.addView(t);
        if (right != null) h.addView(right);
        return h;
    }

    static LinearLayout inputBar(Context c, String hint, final OnSend on) { return inputBar(c, hint, on, null); }

    /** Barra de digitação com botão de anexar imagem (attach pode ser null). */
    static LinearLayout inputBar(Context c, String hint, final OnSend on, View.OnClickListener attach) {
        LinearLayout bar = UI.hbox(c);
        bar.setPadding(0, UI.dp(c, 8), 0, 0);
        if (attach != null) {
            FrameLayout clip = UI.iconButton(c, "image", 50, attach);
            LinearLayout.LayoutParams cp = UI.lp(UI.dp(c, 50), UI.dp(c, 50));
            cp.rightMargin = UI.dp(c, 8);
            clip.setLayoutParams(cp);
            bar.addView(clip);
        }
        final EditText e = UI.input(c, hint, false);
        e.setBackground(UI.glass(c, 99, true));
        e.setSingleLine(false);
        e.setMaxLines(4);
        e.setImeOptions(EditorInfo.IME_ACTION_SEND);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout.LayoutParams ep = UI.lp(0, UI.WRAP, 1f);
        e.setLayoutParams(ep);
        bar.addView(e);
        FrameLayout send = UI.fab(c, "send", 50, new View.OnClickListener() {
            @Override public void onClick(View v) { on.send(e.getText().toString(), e); }
        });
        LinearLayout.LayoutParams sp = UI.lp(UI.dp(c, 50), UI.dp(c, 50));
        sp.leftMargin = UI.dp(c, 8);
        send.setLayoutParams(sp);
        bar.addView(send);
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent ev) { on.send(e.getText().toString(), e); return true; }
        });
        return bar;
    }

    static void scrollToBottom(final ScrollView sv) {
        sv.post(new Runnable() { @Override public void run() { sv.fullScroll(View.FOCUS_DOWN); } });
    }
}
