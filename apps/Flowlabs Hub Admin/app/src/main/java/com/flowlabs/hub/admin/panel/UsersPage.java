package com.flowlabs.hub.admin.panel;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.Avatar;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Lista de contas com busca. */
public class UsersPage extends Page {
    private List<User> users = new ArrayList<>();
    private LinearLayout list;
    private String query = "";

    @Override public String title() { return "Contas"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        EditText search = UI.input(host, "Buscar por nick, e-mail ou ID", false);
        search.setText(query);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { query = s.toString(); render(); }
        });
        root.addView(search);
        list = UI.vbox(host);
        root.addView(list);
        Async.call(() -> Hub.api().listUsers(), r -> { users = r; render(); });
        return root;
    }

    private void render() {
        list.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        LinearLayout card = UI.card(host);
        int n = 0;
        for (User u : users) {
            if (!q.isEmpty() && !(u.nick + " " + u.email + " " + u.id).toLowerCase(Locale.ROOT).contains(q)) continue;
            card.addView(userRow(u));
            n++;
        }
        list.addView(UI.section(host, n + (n == 1 ? " conta" : " contas")));
        if (n == 0) list.addView(UI.empty(host, "users", "Nenhuma conta encontrada", null));
        else list.addView(card);
    }

    private View userRow(User u) {
        LinearLayout r = UI.hbox(host);
        r.setPadding(UI.dp(host, 6), UI.dp(host, 8), UI.dp(host, 6), UI.dp(host, 8));
        r.setBackground(UI.ripple(host, new android.graphics.drawable.ColorDrawable(0), 14));
        Avatar av = new Avatar(host).set(u.nick, u.avatarPath);
        av.setLayoutParams(UI.lp(UI.dp(host, 42), UI.dp(host, 42)));
        r.addView(av);
        LinearLayout t = UI.vbox(host);
        t.setPadding(UI.dp(host, 12), 0, 0, 0);
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout nl = UI.hbox(host);
        nl.addView(UI.text(host, u.nick, 15, Theme.text, true));
        TextView rp = UI.pill(host, UI.roleLabel(u.role), UI.roleColor(u.role));
        rp.setTextSize(9.5f);
        ((LinearLayout.LayoutParams) rp.getLayoutParams()).leftMargin = UI.dp(host, 6);
        nl.addView(rp);
        if (u.banned) {
            TextView bp = UI.pill(host, "BANIDO", Theme.danger);
            bp.setTextSize(9.5f);
            ((LinearLayout.LayoutParams) bp.getLayoutParams()).leftMargin = UI.dp(host, 6);
            nl.addView(bp);
        }
        t.addView(nl);
        t.addView(UI.caption(host, (u.email == null || u.email.isEmpty() ? "sem e-mail" : u.email)));
        r.addView(t);
        r.addView(UI.coinPill(host, u.balance));
        r.setOnClickListener(v -> host.push(new UserEditorPage(u.id)));
        return r;
    }
}
