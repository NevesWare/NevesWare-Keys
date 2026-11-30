package com.flowlabs.hub.admin.panel;

import android.view.Gravity;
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
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.List;

/** Editar conta: dados, cargo (com prazo de VIP), saldo, senha, banimento e histórico. */
public class UserEditorPage extends Page {
    private final String userId;

    public UserEditorPage(String userId) { this.userId = userId; }

    @Override public String title() { return "Editar conta"; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception {
                return new Object[]{Hub.api().getUser(userId), Hub.api().transactions(userId), Hub.api().purchasedIds(userId)};
            }
            @SuppressWarnings("unchecked")
            @Override public void ok(Object[] r) {
                fill(root, (User) r[0], (List<Txn>) r[1], ((List<String>) r[2]).size());
            }
            @Override public void err(Exception e) { root.addView(UI.empty(host, "info", "Conta não encontrada", Async.msg(e))); }
        });
        return root;
    }

    private void fill(LinearLayout root, final User u, List<Txn> txns, int ownedCount) {
        final boolean self = u.id.equals(Hub.user().id);
        final boolean canEditRoles = Hub.user().isAdmin();

        LinearLayout head = UI.card(host);
        LinearLayout hr = UI.hbox(host);
        Avatar av = new Avatar(host).set(u.nick, u.avatarPath);
        av.setLayoutParams(UI.lp(UI.dp(host, 64), UI.dp(host, 64)));
        hr.addView(av);
        LinearLayout ht = UI.vbox(host);
        ht.setPadding(UI.dp(host, 14), 0, 0, 0);
        ht.addView(UI.h2(host, u.nick));
        ht.addView(UI.caption(host, u.id + " • desde " + UI.date(u.createdAt)));
        ht.addView(UI.caption(host, ownedCount + " itens comprados" + (u.vipUntil > 0 ? " • VIP até " + UI.date(u.vipUntil) : "")));
        hr.addView(ht);
        head.addView(hr);
        root.addView(head);

        // ---- dados
        root.addView(UI.section(host, "Dados"));
        LinearLayout data = UI.card(host);
        final EditText nick = UI.input(host, "Nick", false); nick.setText(u.nick);
        final EditText email = UI.input(host, "E-mail", false); email.setText(u.email);
        final EditText bio = UI.area(host, "Bio", 2); bio.setText(u.bio);
        data.addView(UI.labeled(host, "Nick", nick));
        data.addView(UI.labeled(host, "E-mail", email));
        data.addView(UI.labeled(host, "Bio", bio));

        data.addView(UI.caption(host, "Cargo"));
        data.addView(UI.space(host, 6));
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
        data.addView(segHolder);
        final EditText vipDays = UI.number(host, "0 = permanente", false);
        long left = u.vipUntil > 0 ? Math.max(1, (u.vipUntil - System.currentTimeMillis() + 86399999L) / 86400000L) : 0;
        vipDays.setText(String.valueOf(left));
        View vl = UI.labeled(host, "Dias de VIP (só para cargo VIP, 0 = permanente)", vipDays);
        vl.setLayoutParams(UI.margins(UI.lp(UI.MATCH, UI.WRAP), host, 0, 10, 0, 0));
        data.addView(vl);
        final boolean[] banned = {u.banned};
        if (!self) data.addView(UI.toggleRow(host, "lock", "Conta banida", "Impede o login e desconecta o usuário", u.banned, new UI.OnBool() {
            @Override public void on(boolean on) { banned[0] = on; }
        }));
        data.addView(UI.space(host, 8));
        data.addView(UI.button(host, "Salvar dados", "check", 0, new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String n = nick.getText().toString().trim(), em = email.getText().toString().trim(), b = bio.getText().toString().trim();
                final String newRole = roles[selected[0]];
                final long days = UI.parseLong(vipDays.getText().toString(), 0);
                Async.run(new Async.Job<Boolean>() {
                    @Override public Boolean run() throws Exception {
                        User cur = Hub.api().getUser(u.id); // pega o saldo mais recente
                        cur.nick = n; cur.email = em; cur.bio = b; cur.role = newRole; cur.banned = banned[0];
                        cur.vipUntil = days > 0 ? System.currentTimeMillis() + days * 86400000L : 0;
                        Hub.api().updateUser(cur);
                        return true;
                    }
                    @Override public void ok(Boolean x) { UI.toast(host, "Conta atualizada"); host.reload(); }
                    @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                });
            }
        }));
        root.addView(data);

        // ---- saldo
        root.addView(UI.section(host, "Saldo (Flow Coins)"));
        LinearLayout bal = UI.card(host);
        bal.addView(UI.text(host, UI.coins(u.balance) + " FC", 26, Theme.text, true));
        final EditText amount = UI.number(host, "Quantidade", false);
        amount.setLayoutParams(UI.margins(UI.lp(UI.MATCH, UI.WRAP), host, 0, 10, 0, 10));
        bal.addView(amount);
        final EditText reason = UI.input(host, "Motivo (aparece no histórico)", false);
        bal.addView(reason);
        LinearLayout quick = UI.hbox(host);
        quick.setGravity(Gravity.START);
        long[] presets = {100, 500, 1000, 5000};
        for (final long q : presets) {
            quick.addView(UI.chip(host, "+" + UI.coins(q), false, new View.OnClickListener() {
                @Override public void onClick(View v) { amount.setText(String.valueOf(q)); }
            }));
        }
        bal.addView(quick);
        bal.addView(UI.space(host, 10));
        LinearLayout btns = UI.hbox(host);
        LinearLayout add = UI.button(host, "Adicionar", "plus", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { adjust(u, amount, reason, 1); }
        });
        add.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout rem = UI.button(host, "Remover", "minus", 2, new View.OnClickListener() {
            @Override public void onClick(View v) { adjust(u, amount, reason, -1); }
        });
        rem.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
        LinearLayout set = UI.button(host, "Definir", "edit", 1, new View.OnClickListener() {
            @Override public void onClick(View v) { adjust(u, amount, reason, 0); }
        });
        set.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
        btns.addView(add); btns.addView(rem); btns.addView(set);
        bal.addView(btns);
        root.addView(bal);

        // ---- senha
        root.addView(UI.section(host, "Senha"));
        LinearLayout pw = UI.card(host);
        pw.addView(UI.row(host, "key", "Redefinir senha", "Define uma nova senha para esta conta", new View.OnClickListener() {
            @Override public void onClick(View v) {
                UI.prompt(host, "Nova senha para " + u.nick, new String[]{"Nova senha (mín. 6)", "Confirmar senha"}, null, null, "Redefinir", new UI.OnTexts() {
                    @Override public void on(final String[] r) {
                        if (!r[0].equals(r[1])) { UI.toast(host, "As senhas não conferem"); return; }
                        Async.run(new Async.Job<Boolean>() {
                            @Override public Boolean run() throws Exception { Hub.api().setPassword(u.id, r[0]); return true; }
                            @Override public void ok(Boolean x) { UI.toast(host, "Senha redefinida"); }
                            @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                        });
                    }
                });
            }
        }));
        root.addView(pw);

        // ---- histórico
        root.addView(UI.section(host, "Histórico"));
        LinearLayout hist = UI.card(host);
        if (txns.isEmpty()) hist.addView(UI.caption(host, "Sem movimentações."));
        for (int i = 0; i < Math.min(30, txns.size()); i++) hist.addView(Cards.txn(host, txns.get(i)));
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
