package com.flowlabs.hub.admin.panel;

import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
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

/** Lista de contas com busca e filtro por cargo. */
public class UsersPage extends Page {
    private List<User> users = new ArrayList<User>();
    private LinearLayout list, chips;
    private String query = "", role = null;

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
        HorizontalScrollView hs = new HorizontalScrollView(host);
        hs.setHorizontalScrollBarEnabled(false);
        chips = UI.hbox(host);
        chips.setPadding(0, 0, 0, UI.dp(host, 10));
        hs.addView(chips);
        root.addView(hs);
        paintChips();
        list = UI.vbox(host);
        root.addView(list);
        Async.run(new Async.Job<List<User>>() {
            @Override public List<User> run() throws Exception { return Hub.api().listUsers(); }
            @Override public void ok(List<User> r) { users = r; render(); }
        });
        return root;
    }

    private void chip(String label, final String value) {
        boolean sel = value == null ? role == null : value.equals(role);
        chips.addView(UI.chip(host, label, sel, new View.OnClickListener() {
            @Override public void onClick(View v) { role = value; paintChips(); render(); }
        }));
    }

    private void paintChips() {
        chips.removeAllViews();
        chip("Todas", null);
        chip("Membros", "user");
        chip("VIP", "vip");
        chip("Staff", "staff");
        chip("Admin", "admin");
        chip("Banidas", "__banned");
    }

    private void render() {
        if (list == null) return;
        list.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<View> rows = new ArrayList<View>();
        for (User u : users) {
            if ("__banned".equals(role)) { if (!u.banned) continue; }
            else if (role != null && !role.equals(u.role)) continue;
            if (!q.isEmpty() && !(u.nick + " " + u.email + " " + u.id).toLowerCase(Locale.ROOT).contains(q)) continue;
            rows.add(userRow(u));
        }
        if (rows.isEmpty()) { list.addView(UI.empty(host, "users", "Nenhuma conta encontrada", null)); return; }
        LinearLayout card = UI.card(host);
        card.setPadding(UI.dp(host, 8), UI.dp(host, 6), UI.dp(host, 8), UI.dp(host, 6));
        card.addView(new com.flowlabs.hub.admin.ui.Paged(host, rows, 1, host.rowsFit(64, 62 + 52 + 40 + 52), 0));
        list.addView(card);
    }

    private View userRow(final User u) {
        LinearLayout r = UI.hbox(host);
        r.setPadding(UI.dp(host, 6), UI.dp(host, 8), UI.dp(host, 6), UI.dp(host, 8));
        r.setBackground(UI.ripple(host, new ColorDrawable(0), 14));
        Avatar av = new Avatar(host).set(u.nick, u.avatarPath);
        av.setLayoutParams(UI.lp(UI.dp(host, 42), UI.dp(host, 42)));
        r.addView(av);
        LinearLayout t = UI.vbox(host);
        t.setPadding(UI.dp(host, 12), 0, 0, 0);
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout nl = UI.hbox(host);
        nl.addView(UI.text(host, u.nick, 15, Theme.text, true));
        nl.addView(smallPill(UI.roleLabel(u.role), UI.roleColor(u.role)));
        if (u.banned) nl.addView(smallPill("BANIDO", Theme.danger));
        t.addView(nl);
        String sub = u.email == null || u.email.isEmpty() ? "sem e-mail" : u.email;
        if (u.vipUntil > 0) sub += " • VIP até " + UI.date(u.vipUntil).substring(0, 10);
        t.addView(UI.caption(host, sub));
        r.addView(t);
        r.addView(UI.coinPill(host, u.balance));
        r.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new UserEditorPage(u.id)); }
        });
        return r;
    }

    private TextView smallPill(String s, int color) {
        TextView p = UI.pill(host, s, color);
        p.setTextSize(9.5f);
        ((LinearLayout.LayoutParams) p.getLayoutParams()).leftMargin = UI.dp(host, 6);
        return p;
    }
}
