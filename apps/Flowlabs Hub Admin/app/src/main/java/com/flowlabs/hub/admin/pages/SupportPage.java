package com.flowlabs.hub.admin.pages;

import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.MainActivity;
import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.Ticket;
import com.flowlabs.hub.admin.core.Models.TicketMsg;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.ui.Paged;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/** Suporte estilo WhatsApp: lista de conversas (tickets), nova conversa e dúvidas frequentes. */
public class SupportPage extends Page {

    @Override public String title() { return "Suporte"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);

        LinearLayout banner = UI.card(host);
        banner.setBackground(UI.glass(host, 30, true));
        LinearLayout br = UI.hbox(host);
        br.addView(UI.iconTile(host, "support", Theme.accent, 46));
        LinearLayout bt = UI.vbox(host);
        bt.setPadding(UI.dp(host, 14), 0, UI.dp(host, 8), 0);
        bt.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        bt.addView(UI.text(host, "Suporte FlowLabs", 16, Theme.text, true));
        final TextView stSub = UI.caption(host, "verificando…");
        bt.addView(stSub);
        br.addView(bt);
        br.addView(UI.iconButton(host, "info", 42, new View.OnClickListener() {
            @Override public void onClick(View v) { faq(); }
        }));
        banner.addView(br);
        banner.addView(UI.space(host, 12));
        banner.addView(UI.button(host, "Nova conversa", "plus", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { newTicket(); }
        }));
        root.addView(banner);
        UI.animateIn(banner, 0);

        root.addView(UI.section(host, "Conversas"));
        final LinearLayout list = UI.vbox(host);
        list.addView(com.flowlabs.hub.admin.ui.Fx.skeleton(host, 3, 64, 1));
        root.addView(list);

        final String uid = Hub.user().id;
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception { return new Object[]{Hub.api().getConfig(), Hub.api().tickets(uid)}; }
            @SuppressWarnings("unchecked")
            @Override public void ok(Object[] r) {
                AppConfig cfg = (AppConfig) r[0];
                List<Ticket> ts = (List<Ticket>) r[1];
                stSub.setText(cfg.supportOnline ? "● online agora · responde em tempo real" : "● offline · responderemos assim que possível");
                stSub.setTextColor(cfg.supportOnline ? Theme.success : Theme.textFaint);
                list.removeAllViews();
                if (ts.isEmpty()) {
                    list.addView(UI.empty(host, "chat", "Nenhuma conversa", "Toque em \"Nova conversa\" para falar com a equipe."));
                    return;
                }
                List<View> rows = new ArrayList<View>();
                for (Ticket t : ts) rows.add(ticketRow(host, t, false));
                int per = host.rowsFit(76, 190 + 40 + 52);
                LinearLayout card = UI.card(host);
                card.setPadding(UI.dp(host, 8), UI.dp(host, 6), UI.dp(host, 8), UI.dp(host, 6));
                card.addView(new Paged(host, rows, 1, per, 0));
                list.addView(card);
                UI.animateIn(card, 1);
            }
        });
        return root;
    }

    private void faq() {
        final String[][] qa = {
                {"Como compro um item?", "Abra a Loja, toque no item e em Comprar. O valor em Flow Coins é descontado do seu saldo e o item vai para a Biblioteca."},
                {"Como uso um script no Roblox Studio?", "No Studio, abra o seu jogo, vá em View → Command Bar, cole o script copiado da Biblioteca e aperte Enter."},
                {"Como consigo Flow Coins?", "Compre packs em Início → + (pagamento por Pix, liberado pelo suporte), pegue a recompensa diária e resgate códigos divulgados pela equipe."},
                {"O que é um código de resgate?", "São keys liberadas pela FlowLabs que dão Flow Coins e/ou dias de VIP. Resgate no Início."}
        };
        String[] qs = new String[qa.length];
        for (int i = 0; i < qa.length; i++) qs[i] = qa[i][0];
        UI.choose(host, "Dúvidas frequentes", qs, new UI.OnIndex() {
            @Override public void on(int i) { UI.alert(host, qa[i][0], qa[i][1]); }
        });
    }

    private void newTicket() {
        UI.prompt(host, "Nova conversa", new String[]{"Assunto", "Escreva sua mensagem"}, null, new boolean[]{false, true}, "Enviar", new UI.OnTexts() {
            @Override public void on(final String[] v) {
                final User u = Hub.user();
                Async.run(new Async.Job<Ticket>() {
                    @Override public Ticket run() throws Exception { return Hub.api().createTicket(u, v[0], v[1]); }
                    @Override public void ok(Ticket t) { host.push(new TicketPage(t.id, false)); }
                    @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                });
            }
        });
    }

    /** Quantas mensagens do outro lado chegaram depois da minha última (estilo "não lidas"). */
    public static int unread(Ticket t, boolean staff) {
        int n = 0;
        for (int i = t.messages.size() - 1; i >= 0; i--) {
            TicketMsg m = t.messages.get(i);
            boolean mine = staff ? m.staff : !m.staff;
            if (mine) break;
            n++;
        }
        return n;
    }

    /** Linha de conversa estilo WhatsApp (usada também no admin). */
    public static View ticketRow(final MainActivity host, final Ticket t, final boolean staff) {
        LinearLayout r = UI.hbox(host);
        r.setPadding(UI.dp(host, 8), UI.dp(host, 10), UI.dp(host, 8), UI.dp(host, 10));
        r.setBackground(UI.ripple(host, new ColorDrawable(0), 18));
        r.addView(UI.iconTile(host, staff ? "user" : "support", statusColor(t.status) == Theme.textFaint ? Theme.accent : statusColor(t.status), 48));
        LinearLayout tx = UI.vbox(host);
        tx.setPadding(UI.dp(host, 12), 0, 0, 0);
        tx.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout l1 = UI.hbox(host);
        TextView s = UI.ellipsize(UI.text(host, staff ? t.userNick + " · " + t.subject : t.subject, 15.5f, Theme.text, true), 1);
        s.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        l1.addView(s);
        int un = unread(t, staff);
        l1.addView(UI.text(host, UI.chatTime(t.updatedAt), 12, un > 0 && !Ticket.CLOSED.equals(t.status) ? Theme.success : Theme.textFaint, false));
        tx.addView(l1);
        LinearLayout l2 = UI.hbox(host);
        l2.setPadding(0, UI.dp(host, 3), 0, 0);
        TicketMsg last = t.messages.isEmpty() ? null : t.messages.get(t.messages.size() - 1);
        boolean lastMine = last != null && (staff ? last.staff : !last.staff);
        if (lastMine) {
            View tick = UI.icon(host, "tick", Theme.textFaint, 15);
            l2.addView(tick);
        }
        String lastText = last == null ? "" : (last.text.isEmpty() && !last.imageUrl.isEmpty() ? "Foto" : last.text);
        TextView prev = UI.ellipsize(UI.caption(host, Ticket.CLOSED.equals(t.status) ? "Conversa encerrada" : lastText), 1);
        prev.setPadding(UI.dp(host, lastMine ? 4 : 0), 0, 0, 0);
        prev.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        l2.addView(prev);
        if (un > 0 && !Ticket.CLOSED.equals(t.status)) {
            TextView badge = UI.text(host, String.valueOf(un), 11, 0xFF0C0C0D, true);
            badge.setGravity(Gravity.CENTER);
            badge.setMinWidth(UI.dp(host, 20));
            badge.setBackground(UI.solid(host, Theme.success, 99));
            badge.setPadding(UI.dp(host, 6), UI.dp(host, 1), UI.dp(host, 6), UI.dp(host, 1));
            l2.addView(badge);
        }
        tx.addView(l2);
        r.addView(tx);
        r.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(new TicketPage(t.id, staff)); }
        });
        r.setLayoutParams(UI.lp(UI.MATCH, UI.WRAP));
        return r;
    }

    /** Compatibilidade: cartão de ticket = linha de conversa. */
    public static View ticketCard(MainActivity host, Ticket t, boolean staff) { return ticketRow(host, t, staff); }

    public static int statusColor(String s) {
        if (Ticket.CLOSED.equals(s)) return Theme.textFaint;
        if (Ticket.ANSWERED.equals(s)) return Theme.success;
        return Theme.warn;
    }
}
