package com.flowlabs.hub.admin.pages;

import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.Ticket;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.List;

/** Suporte: status online, tickets do usuário e perguntas frequentes. */
public class SupportPage extends Page {

    @Override public String title() { return "Suporte"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);

        LinearLayout statusCard = UI.card(host);
        LinearLayout sr = UI.hbox(host);
        sr.addView(UI.iconTile(host, "support", Theme.accent, 48));
        LinearLayout st = UI.vbox(host);
        st.setPadding(UI.dp(host, 14), 0, 0, 0);
        st.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        TextView stTitle = UI.h3(host, "Suporte Flowlabs");
        TextView stSub = UI.caption(host, "Verificando…");
        st.addView(stTitle);
        st.addView(stSub);
        sr.addView(st);
        statusCard.addView(sr);
        statusCard.addView(UI.space(host, 14));
        statusCard.addView(UI.button(host, "Abrir novo ticket", "plus", 0, v -> newTicket()));
        root.addView(statusCard);
        UI.animateIn(statusCard, 0);

        root.addView(UI.section(host, "Meus tickets"));
        LinearLayout list = UI.vbox(host);
        root.addView(list);

        root.addView(UI.section(host, "Perguntas frequentes"));
        LinearLayout faq = UI.card(host);
        faq.addView(UI.row(host, "store", "Como compro um item?", "Loja → escolha o item → Comprar", v ->
                UI.alert(host, "Como compro um item?", "Abra a Loja, toque no item e em Comprar. O valor em Flow Coins é descontado do seu saldo e o item vai para a sua Biblioteca.")));
        faq.addView(UI.row(host, "code", "Como uso um script no Roblox Studio?", "Command Bar do Studio", v ->
                UI.alert(host, "Usando scripts", "No Roblox Studio, abra o seu jogo, vá em View → Command Bar, cole o script copiado da Biblioteca e aperte Enter. Ele instala o sistema no seu mapa.")));
        faq.addView(UI.row(host, "coin", "Como consigo mais Flow Coins?", "Pacotes em breve", v ->
                UI.alert(host, "Flow Coins", "Toda conta nova ganha moedas de boas-vindas. A compra de pacotes de moedas chega em breve.")));
        root.addView(faq);

        final String uid = Hub.user().id;
        Async.call(() -> new Object[]{Hub.api().getConfig(), Hub.api().tickets(uid)}, r -> {
            AppConfig cfg = (AppConfig) r[0];
            @SuppressWarnings("unchecked") List<Ticket> ts = (List<Ticket>) r[1];
            stSub.setText(cfg.supportOnline ? "● Online agora — respondemos rapidinho" : "● Offline — responderemos assim que possível");
            stSub.setTextColor(cfg.supportOnline ? Theme.success : Theme.textFaint);
            if (ts.isEmpty()) {
                list.addView(UI.empty(host, "support", "Nenhum ticket", "Precisa de ajuda? Abra um ticket."));
                return;
            }
            int i = 0;
            for (Ticket t : ts) {
                View c = ticketCard(t, false);
                list.addView(c);
                UI.animateIn(c, i++);
            }
        });
        return root;
    }

    private void newTicket() {
        UI.prompt(host, "Novo ticket", new String[]{"Assunto", "Descreva o problema"}, null, new boolean[]{false, true}, "Enviar", v -> {
            User u = Hub.user();
            Async.call(() -> Hub.api().createTicket(u, v[0], v[1]), t -> host.push(new TicketPage(t.id, false)),
                    e -> UI.alert(host, "Ops", e.getMessage()));
        });
    }

    /** Cartão de ticket (usado também no admin). */
    public static View ticketCard(com.flowlabs.hub.admin.MainActivity host, Ticket t, boolean staff) {
        LinearLayout card = UI.card(host);
        card.setBackground(UI.ripple(host, UI.glass(host, 22, false), 22));
        LinearLayout h = UI.hbox(host);
        TextView s = UI.h3(host, t.subject);
        s.setSingleLine(true);
        s.setEllipsize(TextUtils.TruncateAt.END);
        s.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        h.addView(s);
        h.addView(UI.pill(host, t.status.toUpperCase(), statusColor(t.status)));
        card.addView(h);
        String last = t.messages.isEmpty() ? "" : t.messages.get(t.messages.size() - 1).text;
        TextView l = UI.body(host, last);
        l.setMaxLines(2);
        l.setEllipsize(TextUtils.TruncateAt.END);
        l.setPadding(0, UI.dp(host, 6), 0, UI.dp(host, 6));
        card.addView(l);
        card.addView(UI.caption(host, (staff ? t.userNick + " • " : "") + "#" + t.id.substring(Math.max(0, t.id.length() - 6)) + " • " + UI.ago(t.updatedAt)));
        card.setOnClickListener(v -> host.push(new TicketPage(t.id, staff)));
        return card;
    }

    private View ticketCard(Ticket t, boolean staff) { return ticketCard(host, t, staff); }

    public static int statusColor(String s) {
        if (Ticket.CLOSED.equals(s)) return Theme.textFaint;
        if (Ticket.ANSWERED.equals(s)) return Theme.success;
        return Theme.warn;
    }
}
