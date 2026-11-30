package com.flowlabs.hub.admin.pages;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.Ticket;
import com.flowlabs.hub.admin.core.Models.TicketMsg;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/** Conversa de um ticket. staff = true no app admin (responde como equipe e pode fechar/reabrir). */
public class TicketPage extends Page {
    private final String ticketId;
    private final boolean staff;
    private LinearLayout list, actions;
    private ScrollView scroll;
    private TextView statusPill;
    private int lastCount = -1;
    private boolean active;

    private final Runnable poll = new Runnable() {
        @Override public void run() { if (!active) return; load(); Async.later(this, 4000); }
    };

    public TicketPage(String ticketId, boolean staff) { this.ticketId = ticketId; this.staff = staff; }

    @Override public String title() { return "Ticket"; }
    @Override public boolean scrollable() { return false; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        LinearLayout head = UI.hbox(host);
        head.setBackground(UI.glass(host, 16, false));
        head.setPadding(UI.dp(host, 14), UI.dp(host, 8), UI.dp(host, 8), UI.dp(host, 8));
        statusPill = UI.pill(host, "…", Theme.textFaint);
        head.addView(statusPill);
        head.addView(UI.flex(host));
        actions = UI.hbox(host);
        head.addView(actions);
        root.addView(head);

        list = UI.vbox(host);
        list.setPadding(0, UI.dp(host, 10), 0, UI.dp(host, 6));
        scroll = UI.scroll(host, list);
        root.addView(scroll, UI.lp(UI.MATCH, 0, 1f));

        root.addView(Bubbles.inputBar(host, staff ? "Responder como equipe…" : "Escreva sua mensagem…", new Bubbles.OnSend() {
            @Override public void send(final String text, final EditText field) {
                if (text.trim().isEmpty()) return;
                final User u = Hub.user();
                Async.run(new Async.Job<Boolean>() {
                    @Override public Boolean run() throws Exception { Hub.api().replyTicket(ticketId, u, text, staff); return true; }
                    @Override public void ok(Boolean v) { field.setText(""); load(); }
                    @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                });
            }
        }));

        lastCount = -1;
        active = true;
        Async.cancel(poll);
        Async.later(poll, 0);
        return root;
    }

    private void load() {
        Async.run(new Async.Job<Ticket>() {
            @Override public Ticket run() throws Exception { return Hub.api().getTicket(ticketId); }
            @Override public void ok(Ticket t) { show(t); }
            @Override public void err(Exception e) { active = false; UI.toast(host, Async.msg(e)); }
        });
    }

    private void show(Ticket t) {
        statusPill.setText(t.status.toUpperCase());
        statusPill.setTextColor(SupportPage.statusColor(t.status));
        renderActions(t);
        if (t.messages.size() == lastCount) return;
        lastCount = t.messages.size();
        list.removeAllViews();
        TextView subj = UI.h3(host, t.subject);
        subj.setPadding(UI.dp(host, 4), 0, 0, UI.dp(host, 2));
        list.addView(subj);
        TextView meta = UI.caption(host, "Aberto por " + t.userNick + " em " + UI.date(t.createdAt));
        meta.setPadding(UI.dp(host, 4), 0, 0, UI.dp(host, 10));
        list.addView(meta);
        String me = Hub.user().id;
        for (TicketMsg m : t.messages) {
            boolean mine = staff ? m.staff : m.authorId.equals(me);
            list.addView(Bubbles.bubble(host, m.authorNick + (m.staff ? " (equipe)" : ""), m.staff ? "staff" : "user", m.text, m.at, mine));
        }
        Bubbles.scrollToBottom(scroll);
    }

    private void renderActions(Ticket t) {
        actions.removeAllViews();
        final boolean closed = Ticket.CLOSED.equals(t.status);
        if (!staff && closed) return;
        LinearLayout b = UI.button(host, closed ? "Reabrir" : "Fechar", closed ? "refresh" : "check", 1, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Async.run(new Async.Job<Boolean>() {
                    @Override public Boolean run() throws Exception {
                        Hub.api().setTicketStatus(ticketId, closed ? Ticket.OPEN : Ticket.CLOSED);
                        return true;
                    }
                    @Override public void ok(Boolean x) { load(); }
                });
            }
        });
        b.setMinimumHeight(UI.dp(host, 36));
        b.setPadding(UI.dp(host, 12), UI.dp(host, 6), UI.dp(host, 12), UI.dp(host, 6));
        b.setLayoutParams(UI.lp(UI.WRAP, UI.WRAP));
        actions.addView(b);
    }

    @Override public void onHide() { active = false; Async.cancel(poll); }
}
