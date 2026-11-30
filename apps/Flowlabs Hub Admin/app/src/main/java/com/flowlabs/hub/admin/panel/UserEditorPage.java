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
import com.flowlabs.hub.admin.ui.UI;

import java.util.List;

/** Editar conta: dados, cargo, saldo, senha, banimento e histórico. */
public class UserEditorPage extends Page {
    private final String userId;

    public UserEditorPage(String userId) { this.userId = userId; }

    @Override public String title() { return "Editar conta"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        Async.call(() -> new Object[]{Hub.api().getUser(userId), Hub.api().transactions(userId), Hub.api().purchasedIds(userId)}, r -> {
            User u = (User) r[0];
            @SuppressWarnings("unchecked") List<Txn> txns = (List<Txn>) r[1];
            @SuppressWarnings("unchecked") List<String> owned = (List<String>) r[2];
            fill(root, u, txns, owned.size());
        }, e -> root.addView(UI.empty(host, "info", "Conta não encontrada", e.getMessage())));
        return root;
    }

    private void fill(LinearLayout root, User u, List<Txn> txns, int ownedCount) {
        boolean self = u.id.equals(Hub.user().id);
        boolean canEditRoles = Hub.user().isAdmin();

        LinearLayout head = UI.card(host);
        LinearLayout hr = UI.hbox(host);
        Avatar av = new Avatar(host).set(u.nick, u.avatarPath);
        av.setLayoutParams(UI.lp(UI.dp(host, 64), UI.dp(host, 64)));
        hr.addView(av);
        LinearLayout ht = UI.vbox(host);
        ht.setPadding(UI.dp(host, 14), 0, 0, 0);
        ht.addView(UI.h2(host, u.nick));
        ht.addView(UI.caption(host, u.id + " • desde " + UI.date(u.createdAt)));
        ht.addView(UI.caption(host, ownedCount + " itens comprados"));
        hr.addView(ht);
        head.addView(hr);
        root.addView(head);

        // ---- dados
        root.addView(UI.section(host, "Dados"));
        LinearLayout data = UI.card(host);
        EditText nick = UI.input(host, "Nick", false); nick.setText(u.nick);
        EditText email = UI.input(host, "E-mail", false); email.setText(u.email);
        EditText bio = UI.area(host, "Bio", 2); bio.setText(u.bio);
        data.addView(UI.labeled(host, "Nick", nick));
        data.addView(UI.labeled(host, "E-mail", email));
        data.addView(UI.labeled(host, "Bio", bio));

        data.addView(UI.caption(host, "Cargo"));
        data.addView(UI.space(host, 6));
        String[] roles = {Models.ROLE_USER, Models.ROLE_VIP, Models.ROLE_STAFF, Models.ROLE_ADMIN};
        String[] roleNames = {"Membro", "VIP", "Staff", "Admin"};
        int sel = 0;
        for (int i = 0; i < roles.length; i++) if (roles[i].equals(u.role)) sel = i;
        final String[] newRole = {u.role};
        final LinearLayout[] segHolder = {UI.vbox(host)};
        Runnable[] paint = new Runnable[1];
        final int[] selected = {sel};
        paint[0] = () -> {
            segHolder[0].removeAllViews();
            segHolder[0].addView(UI.segmented(host, roleNames, selected[0], i -> {
                if (!canEditRoles) { UI.toast(host, "Só admins podem mudar cargos"); return; }
                if (self && !Models.ROLE_ADMIN.equals(roles[i])) { UI.toast(host, "Você não pode remover seu próprio admin"); return; }
                selected[0] = i; newRole[0] = roles[i]; paint[0].run();
            }));
        };
        paint[0].run();
        data.addView(segHolder[0]);
        data.addView(UI.space(host, 10));
        final boolean[] banned = {u.banned};
        if (!self) data.addView(UI.toggleRow(host, "lock", "Conta banida", "Impede o login e desconecta o usuário", u.banned, on -> banned[0] = on));
        data.addView(UI.space(host, 8));
        data.addView(UI.button(host, "Salvar dados", "check", 0, v -> {
            u.nick = nick.getText().toString().trim();
            u.email = email.getText().toString().trim();
            u.bio = bio.getText().toString().trim();
            u.role = newRole[0];
            u.banned = banned[0];
            Async.call(() -> { Hub.api().updateUser(fresh(u)); return true; }, ok -> { UI.toast(host, "Conta atualizada"); host.reload(); },
                    e -> UI.alert(host, "Ops", e.getMessage()));
        }));
        root.addView(data);

        // ---- saldo
        root.addView(UI.section(host, "Saldo (Flow Coins)"));
        LinearLayout bal = UI.card(host);
        LinearLayout br = UI.hbox(host);
        TextView cur = UI.text(host, UI.coins(u.balance) + " FC", 26, com.flowlabs.hub.admin.ui.Theme.text, true);
        cur.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        br.addView(cur);
        bal.addView(br);
        EditText amount = UI.number(host, "Quantidade", false);
        EditText reason = UI.input(host, "Motivo (aparece no histórico)", false);
        LinearLayout ar = UI.hbox(host);
        ar.setPadding(0, UI.dp(host, 10), 0, 0);
        amount.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        ar.addView(amount);
        bal.addView(ar);
        bal.addView(reason);
        LinearLayout quick = UI.hbox(host);
        quick.setGravity(Gravity.START);
        for (long q : new long[]{100, 500, 1000, 5000}) quick.addView(UI.chip(host, "+" + UI.coins(q), false, v -> amount.setText(String.valueOf(q))));
        bal.addView(quick);
        bal.addView(UI.space(host, 10));
        LinearLayout btns = UI.hbox(host);
        LinearLayout add = UI.button(host, "Adicionar", "plus", 0, v -> adjust(u, amount, reason, 1));
        add.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout rem = UI.button(host, "Remover", "minus", 2, v -> adjust(u, amount, reason, -1));
        rem.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
        LinearLayout set = UI.button(host, "Definir", "edit", 1, v -> adjust(u, amount, reason, 0));
        set.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
        btns.addView(add); btns.addView(rem); btns.addView(set);
        bal.addView(btns);
        root.addView(bal);

        // ---- senha
        root.addView(UI.section(host, "Senha"));
        LinearLayout pw = UI.card(host);
        pw.addView(UI.row(host, "key", "Redefinir senha", "Define uma nova senha para esta conta", v ->
                UI.prompt(host, "Nova senha para " + u.nick, new String[]{"Nova senha (mín. 6)", "Confirmar senha"}, null, null, "Redefinir", r -> {
                    if (!r[0].equals(r[1])) { UI.toast(host, "As senhas não conferem"); return; }
                    Async.call(() -> { Hub.api().setPassword(u.id, r[0]); return true; }, ok -> UI.toast(host, "Senha redefinida"),
                            e -> UI.alert(host, "Ops", e.getMessage()));
                })));
        root.addView(pw);

        // ---- histórico
        root.addView(UI.section(host, "Histórico"));
        LinearLayout hist = UI.card(host);
        if (txns.isEmpty()) hist.addView(UI.caption(host, "Sem movimentações."));
        for (int i = 0; i < Math.min(30, txns.size()); i++) hist.addView(Cards.txn(host, txns.get(i)));
        root.addView(hist);
    }

    /** Copia só os campos editáveis para não sobrescrever saldo alterado em paralelo. */
    private User fresh(User edited) throws Exception {
        User cur = Hub.api().getUser(edited.id);
        cur.nick = edited.nick; cur.email = edited.email; cur.bio = edited.bio; cur.role = edited.role; cur.banned = edited.banned;
        return cur;
    }

    private void adjust(User u, EditText amount, EditText reason, int mode) {
        long v = UI.parseLong(amount.getText().toString(), -1);
        if (v < 0) { UI.toast(host, "Digite uma quantidade válida"); return; }
        String why = reason.getText().toString().trim();
        Async.call(() -> {
            User cur = Hub.api().getUser(u.id);
            long delta = mode == 0 ? v - cur.balance : mode * v;
            if (delta == 0) return 0L;
            Hub.api().adjustBalance(u.id, delta, why.isEmpty() ? (delta > 0 ? "Crédito da equipe" : "Débito da equipe") : why);
            return delta;
        }, d -> { UI.toast(host, d == 0 ? "Nada mudou" : "Saldo atualizado"); host.refreshUser(host::reload); },
                e -> UI.alert(host, "Ops", e.getMessage()));
    }
}
