package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.Txn;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.pages.Cards;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.Avatar;
import com.flowlabs.hub.admin.ui.Paged;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/** Editar conta em abas: Dados (cargo, VIP, ban), Saldo, Senha e Histórico. */
public class UserEditorPage extends Page {
    private final String userId;
    private int tab;

    public UserEditorPage(String userId) { this.userId = userId; }

    @Override public String title() { return "Editar conta"; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception {
                return new Object[]{Hub.api().getUser(userId), Hub.api().transactions(userId), Hub.api().purchasedIds(userId)};
            }
            @SuppressWarnings("unchecked")
            @Override public void ok(Object[] r) { fill(root, (User) r[0], (List<Txn>) r[1], ((List<String>) r[2]).size()); }
            @Override public void err(Exception e) { root.addView(UI.empty(host, "info", "Conta não encontrada", Async.msg(e))); }
        });
        return root;
    }

    private void fill(LinearLayout root, User u, List<Txn> txns, int owned) {
        LinearLayout head = UI.card(host);
        head.setBackground(UI.glass(host, 30, true));
        LinearLayout hr = UI.hbox(host);
        Avatar av = new Avatar(host).set(u.nick, u.avatarPath);
        av.setLayoutParams(UI.lp(UI.dp(host, 52), UI.dp(host, 52)));
        hr.addView(av);
        LinearLayout ht = UI.vbox(host);
        ht.setPadding(UI.dp(host, 14), 0, 0, 0);
        ht.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        ht.addView(UI.ellipsize(UI.text(host, u.nick, 18, Theme.text, true), 1));
        ht.addView(UI.ellipsize(UI.caption(host, UI.roleLabel(u.role) + " · " + UI.coins(u.balance) + " FC · " + owned + " itens"
                + (u.vipUntil > 0 ? " · VIP até " + UI.day(u.vipUntil) : "") + (u.banned ? " · BANIDO" : "")), 2));
        hr.addView(ht);
        head.addView(hr);
        root.addView(head);

        root.addView(UI.segmented(host, new String[]{"Dados", "Saldo", "Itens", "Chat", "Mais"}, tab, new UI.OnIndex() {
            @Override public void on(int i) { tab = i; host.reload(); }
        }));
        root.addView(UI.space(host, 10));
        if (tab == 0) data(root, u);
        else if (tab == 1) balance(root, u);
        else if (tab == 2) items(root, u);
        else if (tab == 3) chatMod(root, u);
        else { password(root, u); history(root, txns); }
    }

    private void data(LinearLayout root, final User u) {
        final boolean self = u.id.equals(Hub.user().id);
        final boolean canEditRoles = Hub.user().isAdmin();
        LinearLayout data = UI.card(host);
        final EditText nick = UI.input(host, "Nick", false); nick.setText(u.nick);
        final EditText email = UI.input(host, "E-mail", false); email.setText(u.email);
        LinearLayout r = UI.hbox(host);
        View nl = UI.labeled(host, "Nick", nick);
        nl.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        View el = UI.labeled(host, "E-mail", email);
        el.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1.3f), host, 10, 0, 0, 0));
        r.addView(nl); r.addView(el);
        data.addView(r);

        final String[] roles = {Models.ROLE_USER, Models.ROLE_VIP, Models.ROLE_STAFF, Models.ROLE_ADMIN};
        final String[] roleNames = {"Membro", "VIP", "Staff", "Admin"};
        int sel = 0;
        for (int i = 0; i < roles.length; i++) if (roles[i].equals(u.role)) sel = i;
        final int[] selected = {sel};
        final LinearLayout segHolder = UI.vbox(host);
        final Runnable[] paint = new Runnable[1];
        paint[0] = new Runnable() {
            @Override public void run() {
                segHolder.removeAllViews();
                segHolder.addView(UI.segmented(host, roleNames, selected[0], new UI.OnIndex() {
                    @Override public void on(int i) {
                        if (!canEditRoles) { UI.toast(host, "Só admins podem mudar cargos"); return; }
                        if (self && !Models.ROLE_ADMIN.equals(roles[i])) { UI.toast(host, "Você não pode remover seu próprio admin"); return; }
                        selected[0] = i;
                        paint[0].run();
                    }
                }));
            }
        };
        paint[0].run();
        data.addView(UI.labeled(host, "Cargo", segHolder));
        final EditText vipDays = UI.number(host, "0 = permanente", false);
        long left = u.vipUntil > 0 ? Math.max(1, (u.vipUntil - System.currentTimeMillis() + 86399999L) / 86400000L) : 0;
        vipDays.setText(String.valueOf(left));
        View vl = UI.labeled(host, "Dias de VIP (só cargo VIP · 0 = permanente)", vipDays);
        vl.setLayoutParams(UI.margins(UI.lp(UI.MATCH, UI.WRAP), host, 0, 10, 0, 0));
        data.addView(vl);
        final boolean[] banned = {u.banned};
        if (!self) data.addView(UI.toggleRow(host, "lock", "Conta banida", "Impede o login", u.banned, new UI.OnBool() {
            @Override public void on(boolean on) { banned[0] = on; }
        }));
        root.addView(data);
        root.addView(UI.button(host, "Salvar dados", "check", 0, new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String n = nick.getText().toString().trim(), em = email.getText().toString().trim();
                final String newRole = roles[selected[0]];
                final long days = UI.parseLong(vipDays.getText().toString(), 0);
                Async.run(new Async.Job<Boolean>() {
                    @Override public Boolean run() throws Exception {
                        User cur = Hub.api().getUser(u.id); // saldo mais recente
                        cur.nick = n; cur.email = em; cur.role = newRole; cur.banned = banned[0];
                        cur.vipUntil = days > 0 ? System.currentTimeMillis() + days * 86400000L : 0;
                        Hub.api().updateUser(cur);
                        return true;
                    }
                    @Override public void ok(Boolean x) { UI.toast(host, "Conta atualizada"); host.reload(); }
                    @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                });
            }
        }));
    }

    private void balance(LinearLayout root, final User u) {
        LinearLayout bal = UI.card(host);
        LinearLayout big = UI.hbox(host);
        big.setGravity(android.view.Gravity.CENTER);
        big.addView(UI.icon(host, "coin", Theme.warn, 26));
        TextView v = UI.text(host, UI.coins(u.balance) + " FC", 30, Theme.text, true);
        v.setPadding(UI.dp(host, 10), 0, 0, UI.dp(host, 10));
        big.addView(v);
        bal.addView(big);
        final EditText amount = UI.number(host, "Quantidade", false);
        bal.addView(amount);
        LinearLayout quick = UI.hbox(host);
        quick.setPadding(0, 0, 0, UI.dp(host, 10));
        long[] presets = {100, 500, 1000, 5000};
        for (final long q : presets) {
            quick.addView(UI.chip(host, "+" + UI.coins(q), false, new View.OnClickListener() {
                @Override public void onClick(View x) { amount.setText(String.valueOf(q)); }
            }));
        }
        bal.addView(quick);
        final EditText reason = UI.input(host, "Motivo (aparece no histórico)", false);
        bal.addView(reason);
        root.addView(bal);
        LinearLayout btns = UI.hbox(host);
        LinearLayout add = UI.button(host, "Adicionar", "plus", 0, new View.OnClickListener() {
            @Override public void onClick(View x) { adjust(u, amount, reason, 1); }
        });
        add.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout rem = UI.button(host, "Remover", "minus", 2, new View.OnClickListener() {
            @Override public void onClick(View x) { adjust(u, amount, reason, -1); }
        });
        rem.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
        LinearLayout set = UI.button(host, "Definir", "edit", 1, new View.OnClickListener() {
            @Override public void onClick(View x) { adjust(u, amount, reason, 0); }
        });
        set.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
        btns.addView(add); btns.addView(rem); btns.addView(set);
        root.addView(btns);
    }

    private void password(LinearLayout root, final User u) {
        LinearLayout pw = UI.card(host);
        final EditText p1 = UI.input(host, "Nova senha (mín. 6)", true);
        final EditText p2 = UI.input(host, "Confirmar senha", true);
        pw.addView(UI.labeled(host, "Nova senha para " + u.nick, p1));
        pw.addView(p2);
        root.addView(pw);
        root.addView(UI.button(host, "Redefinir senha", "key", 0, new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String a = p1.getText().toString();
                if (!a.equals(p2.getText().toString())) { UI.toast(host, "As senhas não conferem"); return; }
                Async.run(new Async.Job<Boolean>() {
                    @Override public Boolean run() throws Exception { Hub.api().setPassword(u.id, a); return true; }
                    @Override public void ok(Boolean x) { UI.toast(host, "Senha redefinida"); p1.setText(""); p2.setText(""); }
                    @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                });
            }
        }));
    }

    interface Action { void go() throws Exception; }

    private void act(final Action a, final String ok) {
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { a.go(); return true; }
            @Override public void ok(Boolean v) { UI.toast(host, ok); host.reload(); }
            @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
        });
    }

    /** Itens da conta: liberar ou remover qualquer item da loja. */
    private void items(final LinearLayout root, final User u) {
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception { return new Object[]{Hub.api().listItems(true), Hub.api().purchasedIds(u.id)}; }
            @SuppressWarnings("unchecked")
            @Override public void ok(Object[] r) {
                List<com.flowlabs.hub.admin.core.Models.StoreItem> all = (List<com.flowlabs.hub.admin.core.Models.StoreItem>) r[0];
                final List<String> owned = (List<String>) r[1];
                List<View> rows = new ArrayList<View>();
                for (final com.flowlabs.hub.admin.core.Models.StoreItem it : all) {
                    final boolean has = owned.contains(it.id);
                    LinearLayout row = UI.row(host, com.flowlabs.hub.admin.core.Models.typeIcon(it.type), it.name, has ? "Na biblioteca" : "Não possui", null);
                    View b = UI.button(host, has ? "Remover" : "Liberar", has ? "minus" : "plus", has ? 2 : 1, new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            act(new Action() { public void go() throws Exception { Hub.api().grantItem(u.id, it.id, !has); } },
                                    has ? "Item removido de " + u.nick : "Item liberado para " + u.nick);
                        }
                    });
                    b.setLayoutParams(UI.lp(UI.WRAP, UI.WRAP));
                    row.addView(b);
                    rows.add(row);
                }
                LinearLayout card = UI.card(host);
                card.setPadding(UI.dp(host, 6), UI.dp(host, 4), UI.dp(host, 6), UI.dp(host, 4));
                card.addView(UI.caption(host, owned.size() + " itens na biblioteca"));
                card.addView(new Paged(host, rows, 1, host.rowsFit(66, 100 + 56 + 40 + 52), 0));
                root.addView(card);
            }
        });
    }

    /** Moderação do chat desta conta. */
    private void chatMod(LinearLayout root, final User u) {
        LinearLayout c = UI.card(host);
        String st = u.chatBanned ? "Banido do chat" : u.muted() ? "Silenciado até " + UI.date(u.chatMutedUntil) : "Pode falar no chat";
        c.addView(UI.row(host, u.chatBanned ? "lock" : u.muted() ? "clock" : "chat", st, u.warnings + (u.warnings == 1 ? " advertência" : " advertências"), null));
        root.addView(c);
        String[] labels = {"Silenciar 10 min", "Silenciar 1 hora", "Silenciar 1 dia", "Silenciar 7 dias"};
        final int[] mins = {10, 60, 1440, 10080};
        List<View> btns = new ArrayList<View>();
        for (int i = 0; i < labels.length; i++) {
            final int m = mins[i];
            final String l = labels[i];
            btns.add(UI.button(host, l, "clock", 1, new View.OnClickListener() {
                @Override public void onClick(View v) { act(new Action() { public void go() throws Exception { Hub.api().muteUser(u.id, m); } }, u.nick + ": " + l.toLowerCase()); }
            }));
        }
        root.addView(UI.grid(host, btns, 2, 8));
        root.addView(UI.button(host, "Advertir", "info", 1, new View.OnClickListener() {
            @Override public void onClick(View v) { act(new Action() { public void go() throws Exception { Hub.api().warnUser(u.id); } }, u.nick + " advertido"); }
        }));
        root.addView(UI.space(host, 8));
        root.addView(UI.button(host, u.chatBanned ? "Desbanir do chat" : "Banir do chat", "lock", u.chatBanned ? 1 : 2, new View.OnClickListener() {
            @Override public void onClick(View v) { act(new Action() { public void go() throws Exception { Hub.api().setChatBan(u.id, !u.chatBanned); } }, "Pronto"); }
        }));
        if (u.muted()) {
            root.addView(UI.space(host, 8));
            root.addView(UI.button(host, "Tirar silêncio", "check", 0, new View.OnClickListener() {
                @Override public void onClick(View v) { act(new Action() { public void go() throws Exception { Hub.api().muteUser(u.id, 0); } }, "Silêncio removido"); }
            }));
        }
    }

    private void history(LinearLayout root, List<Txn> txns) {
        LinearLayout hist = UI.card(host);
        if (txns.isEmpty()) hist.addView(UI.caption(host, "Sem movimentações."));
        else {
            List<View> rows = new ArrayList<View>();
            for (Txn t : txns) rows.add(Cards.txn(host, t));
            hist.addView(new Paged(host, rows, 1, host.rowsFit(54, 100 + 56 + 52 + 40 + 230), 0));
        }
        root.addView(hist);
    }

    private void adjust(final User u, EditText amount, EditText reason, final int mode) {
        final long v = UI.parseLong(amount.getText().toString(), -1);
        if (v < 0) { UI.toast(host, "Digite uma quantidade válida"); return; }
        final String why = reason.getText().toString().trim();
        Async.run(new Async.Job<Long>() {
            @Override public Long run() throws Exception {
                User cur = Hub.api().getUser(u.id);
                long delta = mode == 0 ? v - cur.balance : mode * v;
                if (delta == 0) return 0L;
                Hub.api().adjustBalance(u.id, delta, why.isEmpty() ? (delta > 0 ? "Crédito da equipe" : "Débito da equipe") : why);
                return delta;
            }
            @Override public void ok(Long d) { UI.toast(host, d == 0 ? "Nada mudou" : "Saldo atualizado"); host.refreshUser(host.reloader()); }
            @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
        });
    }
}
