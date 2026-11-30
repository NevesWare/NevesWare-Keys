package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.Code;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.security.SecureRandom;
import java.util.List;

/** Códigos de resgate (keys): dão Flow Coins e/ou dias de VIP, com limite de usos e validade. */
public class CodesPage extends Page {

    @Override public String title() { return "Códigos de resgate"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        root.addView(UI.button(host, "Gerar novo código", "plus", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { edit(null); }
        }));
        root.addView(UI.space(host, 6));
        TextView help = UI.centered(UI.caption(host, "Resgate no app: Início → Resgatar código · 1 uso por conta"));
        help.setPadding(0, 0, 0, UI.dp(host, 8));
        root.addView(help);
        final LinearLayout list = UI.vbox(host);
        root.addView(list);
        Async.run(new Async.Job<List<Code>>() {
            @Override public List<Code> run() throws Exception { return Hub.api().listCodes(); }
            @Override public void ok(List<Code> codes) {
                if (codes.isEmpty()) { list.addView(UI.empty(host, "key", "Nenhum código", "Gere códigos para dar moedas ou VIP.")); return; }
                java.util.List<View> cards = new java.util.ArrayList<View>();
                for (Code c : codes) cards.add(card(c));
                int cols = host.wide() ? 2 : 1;
                list.addView(new com.flowlabs.hub.admin.ui.Paged(host, cards, cols, cols * host.rowsFit(168, 60 + 40 + 52), 0));
            }
        });
        return root;
    }

    private View card(final Code c) {
        LinearLayout card = UI.card(host);
        LinearLayout h = UI.hbox(host);
        h.addView(UI.iconTile(host, "key", c.active && !c.expired() && !c.exhausted() ? Theme.accent : Theme.textFaint, 42));
        LinearLayout t = UI.vbox(host);
        t.setPadding(UI.dp(host, 12), 0, 0, 0);
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        TextView code = UI.mono(host, c.code);
        code.setTextSize(16);
        code.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        t.addView(code);
        StringBuilder sb = new StringBuilder();
        if (c.coins > 0) sb.append(UI.coins(c.coins)).append(" FC");
        if (c.vipDays > 0) sb.append(sb.length() > 0 ? " + " : "").append(c.vipDays).append(" dias VIP");
        t.addView(UI.caption(host, sb.toString() + (c.note.isEmpty() ? "" : " • " + c.note)));
        h.addView(t);
        String status = !c.active ? "DESATIVADO" : c.expired() ? "EXPIRADO" : c.exhausted() ? "ESGOTADO" : "ATIVO";
        h.addView(UI.pill(host, status, "ATIVO".equals(status) ? Theme.success : Theme.textFaint));
        card.addView(h);
        TextView meta = UI.caption(host, "Usos: " + c.uses + (c.maxUses > 0 ? "/" + c.maxUses : " (ilimitado)")
                + " • " + (c.expiresAt > 0 ? "vence " + UI.date(c.expiresAt) : "sem validade"));
        meta.setPadding(0, UI.dp(host, 8), 0, UI.dp(host, 8));
        card.addView(meta);
        LinearLayout acts = UI.hbox(host);
        LinearLayout cp = UI.button(host, "Copiar", "copy", 1, new View.OnClickListener() {
            @Override public void onClick(View v) { UI.copy(host, "Código", c.code); }
        });
        cp.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout ed = UI.button(host, "Editar", "edit", 1, new View.OnClickListener() {
            @Override public void onClick(View v) { edit(c); }
        });
        ed.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
        LinearLayout del = UI.button(host, null, "trash", 2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                UI.confirm(host, "Apagar código", "Apagar o código " + c.code + "?", "Apagar", true, new Runnable() {
                    @Override public void run() {
                        Async.run(new Async.Job<Boolean>() {
                            @Override public Boolean run() throws Exception { Hub.api().deleteCode(c.code); return true; }
                            @Override public void ok(Boolean v) { host.reload(); }
                        });
                    }
                });
            }
        });
        del.setLayoutParams(UI.margins(UI.lp(UI.WRAP, UI.WRAP), host, 8, 0, 0, 0));
        acts.addView(cp); acts.addView(ed); acts.addView(del);
        card.addView(acts);
        return card;
    }

    private static String randomCode() {
        String abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder("FL-");
        for (int i = 0; i < 8; i++) { if (i == 4) sb.append('-'); sb.append(abc.charAt(r.nextInt(abc.length()))); }
        return sb.toString();
    }

    private void edit(final Code existing) {
        final boolean isNew = existing == null;
        final Code c = isNew ? new Code() : existing;
        if (isNew) c.code = randomCode();

        LinearLayout f = UI.vbox(host);
        final EditText code = UI.input(host, "Código", false);
        code.setText(c.code);
        code.setEnabled(isNew);
        f.addView(UI.labeled(host, isNew ? "Código (pode editar)" : "Código", code));
        LinearLayout r1 = UI.hbox(host);
        final EditText coins = UI.number(host, "0", false);
        coins.setText(String.valueOf(c.coins));
        View cl = UI.labeled(host, "Flow Coins", coins);
        cl.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        final EditText vip = UI.number(host, "0", false);
        vip.setText(String.valueOf(c.vipDays));
        View vl = UI.labeled(host, "Dias de VIP", vip);
        vl.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
        r1.addView(cl); r1.addView(vl);
        f.addView(r1);
        LinearLayout r2 = UI.hbox(host);
        final EditText uses = UI.number(host, "1", false);
        uses.setText(String.valueOf(c.maxUses));
        View ul = UI.labeled(host, "Máx. de usos (0 = ilimitado)", uses);
        ul.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        final EditText days = UI.number(host, "0", false);
        long left = c.expiresAt > 0 ? Math.max(1, (c.expiresAt - System.currentTimeMillis() + 86399999L) / 86400000L) : 0;
        days.setText(String.valueOf(left));
        View dl = UI.labeled(host, "Vence em (dias, 0 = nunca)", days);
        dl.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
        r2.addView(ul); r2.addView(dl);
        f.addView(r2);
        final EditText note = UI.input(host, "Ex.: sorteio do Discord", false);
        note.setText(c.note);
        f.addView(UI.labeled(host, "Anotação (só a equipe vê)", note));
        final boolean[] active = {c.active};
        f.addView(UI.toggleRow(host, "check", "Código ativo", null, c.active, new UI.OnBool() {
            @Override public void on(boolean on) { active[0] = on; }
        }));

        UI.dialog(host, isNew ? "Novo código" : "Editar código", null, f, "Salvar", new Runnable() {
            @Override public void run() {
                c.code = code.getText().toString();
                c.coins = Math.max(0, UI.parseLong(coins.getText().toString(), 0));
                c.vipDays = (int) Math.max(0, UI.parseLong(vip.getText().toString(), 0));
                c.maxUses = (int) Math.max(0, UI.parseLong(uses.getText().toString(), 1));
                long d = UI.parseLong(days.getText().toString(), 0);
                c.expiresAt = d > 0 ? System.currentTimeMillis() + d * 86400000L : 0;
                c.note = note.getText().toString().trim();
                c.active = active[0];
                Async.run(new Async.Job<Boolean>() {
                    @Override public Boolean run() throws Exception { Hub.api().saveCode(c); return true; }
                    @Override public void ok(Boolean v) {
                        if (isNew) {
                            UI.copy(host, "Código", c.code);
                            com.flowlabs.hub.admin.ui.Fx.success(host, "Código criado!", c.code + " já foi copiado. É só divulgar.");
                        } else UI.toast(host, "Código salvo");
                        host.reload();
                    }
                    @Override public void err(Exception e) { UI.alert(host, "Não foi possível salvar", Async.msg(e)); }
                });
            }
        }, "Cancelar", false);
    }
}
