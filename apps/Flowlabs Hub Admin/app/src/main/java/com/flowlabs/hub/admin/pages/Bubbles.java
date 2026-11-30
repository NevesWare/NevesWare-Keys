package com.flowlabs.hub.admin.pages;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/** Peças comuns do chat global e dos tickets. */
final class Bubbles {
    private Bubbles() {}

    interface OnSend { void send(String text, EditText field); }

    static LinearLayout bubble(Context c, String nick, String role, String text, long at, boolean mine) {
        LinearLayout wrap = UI.vbox(c);
        wrap.setGravity(mine ? Gravity.END : Gravity.START);
        wrap.setPadding(0, UI.dp(c, 3), 0, UI.dp(c, 3));
        if (!mine) {
            LinearLayout who = UI.hbox(c);
            who.setPadding(UI.dp(c, 6), 0, 0, UI.dp(c, 3));
            who.addView(UI.text(c, nick, 12.5f, Theme.text, true));
            if (role != null && !"user".equals(role)) {
                TextView p = UI.pill(c, UI.roleLabel(role), UI.roleColor(role));
                p.setTextSize(9);
                p.setPadding(UI.dp(c, 6), UI.dp(c, 1), UI.dp(c, 6), UI.dp(c, 1));
                LinearLayout.LayoutParams lp = UI.lp(UI.WRAP, UI.WRAP);
                lp.leftMargin = UI.dp(c, 6);
                p.setLayoutParams(lp);
                who.addView(p);
            }
            wrap.addView(who);
        }
        LinearLayout b = UI.vbox(c);
        b.setBackground(mine ? UI.gradient(c, 18) : UI.glass(c, 18, true));
        b.setPadding(UI.dp(c, 14), UI.dp(c, 9), UI.dp(c, 14), UI.dp(c, 7));
        TextView t = UI.text(c, text, 14.5f, mine ? Theme.onAccent : Theme.text, false);
        t.setTextIsSelectable(!com.flowlabs.hub.admin.Flavor.ADMIN); // no admin, segurar = apagar
        b.addView(t);
        TextView tm = UI.text(c, UI.time(at), 10.5f, mine ? 0xCCFFFFFF : Theme.textFaint, false);
        tm.setGravity(Gravity.END);
        b.addView(tm);
        int max = (int) (c.getResources().getDisplayMetrics().widthPixels * 0.78f);
        b.setLayoutParams(UI.lp(UI.WRAP, UI.WRAP));
        t.setMaxWidth(Math.min(max, UI.dp(c, 520)));
        wrap.addView(b);
        wrap.setLayoutParams(UI.lp(UI.MATCH, UI.WRAP));
        return wrap;
    }

    static LinearLayout inputBar(Context c, String hint, final OnSend on) {
        LinearLayout bar = UI.hbox(c);
        bar.setPadding(0, UI.dp(c, 8), 0, 0);
        final EditText e = UI.input(c, hint, false);
        e.setImeOptions(EditorInfo.IME_ACTION_SEND);
        e.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        bar.addView(e);
        View send = UI.iconButton(c, "send", 48, new View.OnClickListener() {
            @Override public void onClick(View v) { on.send(e.getText().toString(), e); }
        });
        send.setBackground(UI.ripple(c, UI.gradient(c, 24), 24));
        ((com.flowlabs.hub.admin.ui.Icon) ((android.widget.FrameLayout) send).getChildAt(0)).setColor(0xFFFFFFFF);
        LinearLayout.LayoutParams sp = UI.lp(UI.dp(c, 48), UI.dp(c, 48));
        sp.leftMargin = UI.dp(c, 8);
        send.setLayoutParams(sp);
        bar.addView(send);
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, android.view.KeyEvent ev) { on.send(e.getText().toString(), e); return true; }
        });
        return bar;
    }

    static void scrollToBottom(final ScrollView sv) {
        sv.post(new Runnable() { @Override public void run() { sv.fullScroll(View.FOCUS_DOWN); } });
    }
}
