package com.flowlabs.hub.admin.pages;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.Ticket;
import com.flowlabs.hub.admin.core.Models.TicketMsg;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.ui.UI;

/** Conversa de um ticket. staff = true no app admin (responde como equipe e pode fechar/reabrir). */
public class TicketPage extends Page {
    private final String ticketId;
    private final boolean staff;
    private String title = "Ticket";
    private LinearLayout list, actions;
    private ScrollView scroll;
    private TextView statusPill;
    private int lastCount = -1;
    private boolean active;

    private final Runnable poll = new Runnable() {
        @Override public void run() { if (!active) return; load(); Async.later(this, 4000); }
    };

    public TicketPage(String ticketId, boolean staff) { this.ticketId = ticketId; this.staff = staff; }

    @Override public String title() { return title; }
    @Override public boolean scrollable() { return false; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        LinearLayout head = UI.hbox(host);
        head.setBackground(UI.glass(host, 16, false));
        head.setPadding(UI.dp(host, 14), UI.dp(host, 8), UI.dp(host, 8), UI.dp(host, 8));
        statusPill = UI.pill(host, "…", com.flowlabs.hub.admin.ui.Theme.textFaint);
        head.addView(statusPill);
        head.addView(UI.flex(host));
        actions = UI.hbox(host);
        head.addView(actions);
        root.addView(head);

        list = UI.vbox(host);
        list.setPadding(0, UI.dp(host, 10), 0, UI.dp(host, 6));
        scroll = UI.scroll(host, list);
        root.addView(scroll, UI.lp(UI.MATCH, 0, 1f));

        root.addView(Bubbles.inputBar(host, staff ? "Responder como equipe…" : "Escreva sua mensagem…", (text, field) -> {
            if (text.trim().isEmpty()) return;
            User u = Hub.user();
            Async.call(() -> { Hub.api().replyTicket(ticketId, u, text, staff); return true; },
                    ok -> { field.setText(""); load(); }, e -> UI.alert(host, "Ops", e.getMessage()));
        }));

        lastCount = -1;
        active = true;
        Async.cancel(poll);
        Async.later(poll, 0);
        return root;
    }

    private void load() {
        Async.call(() -> Hub.api().getTicket(ticketId), t -> {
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
        }, e -> { active = false; UI.toast(host, e.getMessage()); });
    }

    private void renderActions(Ticket t) {
        actions.removeAllViews();
        boolean closed = Ticket.CLOSED.equals(t.status);
        if (!staff && closed) return;
        String label = closed ? "Reabrir" : "Fechar";
        LinearLayout b = UI.button(host, label, closed ? "refresh" : "check", 1, v ->
                Async.call(() -> { Hub.api().setTicketStatus(ticketId, closed ? Ticket.OPEN : Ticket.CLOSED); return true; }, ok -> load()));
        b.setMinimumHeight(UI.dp(host, 36));
        b.setPadding(UI.dp(host, 12), UI.dp(host, 6), UI.dp(host, 12), UI.dp(host, 6));
        b.setLayoutParams(UI.lp(UI.WRAP, UI.WRAP));
        actions.addView(b);
    }

    @Override public void onHide() { active = false; Async.cancel(poll); }
}
