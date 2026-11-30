package com.flowlabs.hub.admin.pages;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.Order;
import com.flowlabs.hub.admin.core.Models.Ticket;
import com.flowlabs.hub.admin.core.Models.TicketMsg;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.ui.Icon;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/**
 * Conversa de suporte estilo WhatsApp, atualizando sozinha a cada 2 s.
 * staff = true no app admin (responde como equipe e pode fechar/reabrir).
 */
public class TicketPage extends Page {
    private final String ticketId;
    private final boolean staff;
    private LinearLayout list, orderBox;
    private String orderKey = "";
    private AppConfig cfg = new AppConfig();
    private ScrollView scroll;
    private TextView status, titleView;
    private FrameLayout action;
    private String lastKey = "";
    private boolean active;
    private boolean online = true;

    private final Runnable poll = new Runnable() {
        @Override public void run() { if (!active) return; load(); Async.later(this, 2000); }
    };

    public TicketPage(String ticketId, boolean staff) { this.ticketId = ticketId; this.staff = staff; }

    @Override public String title() { return "Suporte"; }
    @Override public boolean scrollable() { return false; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        status = UI.ellipsize(UI.caption(host, "carregando…"), 1);
        action = UI.iconButton(host, "check", 42, null);
        titleView = UI.ellipsize(UI.text(host, "Ticket", 16, Theme.text, true), 1);
        root.addView(Bubbles.header(host, "support", null, titleView, status, action));

        orderBox = UI.vbox(host);
        root.addView(orderBox);
        list = UI.vbox(host);
        list.setPadding(0, UI.dp(host, 6), 0, UI.dp(host, 6));
        scroll = UI.scroll(host, list);
        root.addView(scroll, UI.lp(UI.MATCH, 0, 1f));

        root.addView(Bubbles.inputBar(host, staff ? "Responder como equipe" : "Mensagem", new Bubbles.OnSend() {
            @Override public void send(final String text, final EditText field) {
                if (text.trim().isEmpty()) return;
                field.setText("");
                reply(text, "", field);
            }
        }, new View.OnClickListener() {
            @Override public void onClick(View v) { com.flowlabs.hub.admin.ui.Files.pickImage(host, com.flowlabs.hub.admin.ui.Files.PICK_IMAGE); }
        }));

        lastKey = "";
        orderKey = "";
        active = true;
        Async.cancel(poll);
        Async.later(poll, 0);
        return root;
    }

    private void reply(final String text, final String imageUrl, final EditText field) {
        final User u = Hub.user();
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().replyTicket(ticketId, u, text, imageUrl, staff); return true; }
            @Override public void ok(Boolean v) { load(); }
            @Override public void err(Exception e) { if (field != null) field.setText(text); UI.alert(host, "Ops", Async.msg(e)); }
        });
    }

    @Override public void onResult(int req, int res, Intent data) {
        if (req != com.flowlabs.hub.admin.ui.Files.PICK_IMAGE || res != Activity.RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        UI.toast(host, "Enviando imagem…");
        Async.run(new Async.Job<String>() {
            @Override public String run() throws Exception {
                com.flowlabs.hub.admin.ui.Files.Picked p = com.flowlabs.hub.admin.ui.Files.compressImage(host, uri, 1600);
                return Hub.api().uploadFile(p.path, p.name, "suporte");
            }
            @Override public void ok(String url) { reply("", url, null); }
            @Override public void err(Exception e) { UI.toast(host, Async.msg(e)); }
        });
    }

    private void load() {
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception {
                Ticket t = Hub.api().getTicket(ticketId);
                Order o = t.orderId.isEmpty() ? null : Hub.api().getOrder(t.orderId);
                return new Object[]{t, Hub.api().getConfig(), o};
            }
            @Override public void ok(Object[] r) {
                cfg = (AppConfig) r[1];
                online = cfg.supportOnline;
                if (r[2] != null) showOrder((Order) r[2]);
                show((Ticket) r[0]);
            }
            @Override public void err(Exception e) { active = false; UI.toast(host, Async.msg(e)); }
        });
    }

    private void show(final Ticket t) {
        titleView.setText(staff ? t.userNick + " · " + t.subject : t.subject);
        String st = Ticket.CLOSED.equals(t.status) ? "ticket fechado"
                : staff ? "ticket " + t.status : (online ? "suporte online" : "suporte offline · responderemos em breve");
        status.setText(st);
        status.setTextColor(!Ticket.CLOSED.equals(t.status) && (staff || online) ? Theme.success : Theme.textFaint);
        final boolean closed = Ticket.CLOSED.equals(t.status);
        ((Icon) action.getChildAt(0)).set(closed ? "refresh" : "check", Theme.text);
        action.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                UI.confirm(host, closed ? "Reabrir ticket" : "Fechar ticket", closed ? "Reabrir esta conversa?" : "Marcar como resolvido e fechar?",
                        closed ? "Reabrir" : "Fechar", false, new Runnable() {
                            @Override public void run() {
                                Async.run(new Async.Job<Boolean>() {
                                    @Override public Boolean run() throws Exception {
                                        Hub.api().setTicketStatus(ticketId, closed ? Ticket.OPEN : Ticket.CLOSED);
                                        return true;
                                    }
                                    @Override public void ok(Boolean x) { lastKey = ""; load(); }
                                });
                            }
                        });
            }
        });

        String key = t.messages.size() + ":" + t.status;
        if (key.equals(lastKey)) return;
        lastKey = key;
        list.removeAllViews();
        // último índice em que o "outro lado" falou: tudo antes disso conta como visto
        int lastOther = -1;
        for (int i = 0; i < t.messages.size(); i++) {
            TicketMsg m = t.messages.get(i);
            if (staff ? !m.staff : m.staff) lastOther = i;
        }
        long prev = 0;
        for (int i = 0; i < t.messages.size(); i++) {
            TicketMsg m = t.messages.get(i);
            if (prev == 0 || !Bubbles.sameDay(prev, m.at)) list.addView(Bubbles.dateChip(host, m.at));
            prev = m.at;
            boolean mine = staff ? m.staff : !m.staff;
            int tick = mine ? (i < lastOther ? Bubbles.TICK_SEEN : Bubbles.TICK_SENT) : Bubbles.TICK_NONE;
            String who = m.staff ? m.authorNick + " (equipe)" : m.authorNick;
            list.addView(Bubbles.bubble(host, who, m.staff ? "staff" : "user", m.text, m.imageUrl, m.at, mine, true, tick));
        }
        if (Ticket.CLOSED.equals(t.status)) {
            TextView end = UI.centered(UI.caption(host, "Conversa encerrada. Toque em ↻ para reabrir."));
            end.setPadding(0, UI.dp(host, 10), 0, 0);
            list.addView(end);
        }
        Bubbles.scrollToBottom(scroll);
    }

    /** Cartão do pedido no topo da conversa: valor, Pix, comprovante e código (cliente) ou aprovar/recusar (equipe). */
    private void showOrder(final Order o) {
        String key = o.status + ":" + o.redeemCode;
        if (key.equals(orderKey)) return;
        orderKey = key;
        orderBox.removeAllViews();
        LinearLayout c = UI.card(host);
        c.setLayoutParams(UI.margins(UI.lp(UI.MATCH, UI.WRAP), host, 0, 8, 0, 0));
        c.setPadding(UI.dp(host, 14), UI.dp(host, 12), UI.dp(host, 14), UI.dp(host, 12));
        LinearLayout h = UI.hbox(host);
        h.addView(UI.icon(host, "coin", Theme.warn, 22));
        LinearLayout t = UI.vbox(host);
        t.setPadding(UI.dp(host, 10), 0, 0, 0);
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        t.addView(UI.ellipsize(UI.text(host, o.packName + " · " + UI.coins(o.coins) + " FC", 15, Theme.text, true), 1));
        t.addView(UI.ellipsize(UI.caption(host, "Pedido #" + o.id.substring(Math.max(0, o.id.length() - 6)).toUpperCase()
                + " · " + Models.brl(o.totalCents) + (o.promoCode.isEmpty() ? "" : " (" + o.promoCode + ")")), 1));
        h.addView(t);
        h.addView(UI.pill(host, o.statusLabel().toUpperCase(), OrdersPage.statusColor(o.status)));
        c.addView(h);
        LinearLayout btns = UI.hbox(host);
        btns.setPadding(0, UI.dp(host, 10), 0, 0);
        if (staff) {
            if (o.open()) {
                btns.addView(small("Aprovar", "check", 0, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        UI.confirm(host, "Aprovar pedido", "Confirma que recebeu " + Models.brl(o.totalCents) + " de " + o.userNick
                                + "? Um código de " + UI.coins(o.coins) + " FC será enviado na conversa.", "Aprovar", false, new Runnable() {
                            @Override public void run() {
                                Async.run(new Async.Job<Order>() {
                                    @Override public Order run() throws Exception { return Hub.api().approveOrder(o.id, Hub.user()); }
                                    @Override public void ok(Order x) { lastKey = ""; load(); com.flowlabs.hub.admin.ui.Fx.success(host, "Pedido aprovado", "Código " + x.redeemCode + " enviado para " + x.userNick + "."); }
                                    @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                                });
                            }
                        });
                    }
                }));
                btns.addView(small("Recusar", "close", 2, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        UI.prompt(host, "Recusar pedido", new String[]{"Motivo (aparece para o cliente)"}, null, null, "Recusar", new UI.OnTexts() {
                            @Override public void on(final String[] r) {
                                Async.run(new Async.Job<Boolean>() {
                                    @Override public Boolean run() throws Exception { Hub.api().rejectOrder(o.id, Hub.user(), r[0]); return true; }
                                    @Override public void ok(Boolean x) { lastKey = ""; load(); }
                                    @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                                });
                            }
                        });
                    }
                }));
            } else if (!o.redeemCode.isEmpty()) {
                btns.addView(small("Copiar código " + o.redeemCode, "copy", 1, copier("Código", o.redeemCode)));
            }
        } else if (o.open()) {
            final String pix = com.flowlabs.hub.admin.core.Pix.payload(cfg.pixKey, cfg.pixKeyType, cfg.pixName, cfg.pixCity, o.totalCents, o.id, "FlowLabs " + o.packName);
            btns.addView(small("Pix Copia e Cola", "copy", 0, copier("Pix Copia e Cola", pix)));
            btns.addView(small("Chave", "key", 1, copier("Chave Pix", cfg.pixKey)));
            btns.addView(small("Comprovante", "image", 1, new View.OnClickListener() {
                @Override public void onClick(View v) { com.flowlabs.hub.admin.ui.Files.pickImage(host, com.flowlabs.hub.admin.ui.Files.PICK_IMAGE); }
            }));
        } else if (Order.APPROVED.equals(o.status)) {
            TextView code = UI.mono(host, o.redeemCode);
            code.setTextSize(16);
            code.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            btns.addView(code);
            btns.addView(small("Resgatar", "key", 0, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    final String uid = Hub.user().id;
                    Async.run(new Async.Job<String>() {
                        @Override public String run() throws Exception { return Hub.api().redeemCode(uid, Hub.deviceId(), o.redeemCode); }
                        @Override public void ok(String msg) { com.flowlabs.hub.admin.ui.Fx.success(host, "Saldo liberado!", msg); host.refreshUser(null); }
                        @Override public void err(Exception e) { UI.alert(host, "Resgate", Async.msg(e)); }
                    });
                }
            }));
        }
        if (btns.getChildCount() > 0) c.addView(btns);
        if (!staff && o.open()) {
            TextView cancel = UI.link(host, "Cancelar pedido", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    UI.confirm(host, "Cancelar pedido", "Cancelar este pedido? Não faça o Pix depois de cancelar.", "Cancelar pedido", true, new Runnable() {
                        @Override public void run() {
                            final String uid = Hub.user().id;
                            Async.run(new Async.Job<Boolean>() {
                                @Override public Boolean run() throws Exception { Hub.api().cancelOrder(o.id, uid); return true; }
                                @Override public void ok(Boolean x) { lastKey = ""; load(); }
                            });
                        }
                    });
                }
            });
            cancel.setTextSize(13);
            cancel.setTextColor(Theme.textFaint);
            c.addView(cancel);
        }
        orderBox.addView(c);
    }

    private LinearLayout small(String label, String icon, int style, View.OnClickListener click) {
        LinearLayout b = UI.button(host, label, icon, style, click);
        b.setMinimumHeight(UI.dp(host, 40));
        b.setPadding(UI.dp(host, 12), UI.dp(host, 6), UI.dp(host, 12), UI.dp(host, 6));
        ((android.widget.TextView) b.getChildAt(b.getChildCount() - 1)).setTextSize(13);
        LinearLayout.LayoutParams lp = UI.lp(0, UI.WRAP, 1f);
        lp.rightMargin = UI.dp(host, 6);
        b.setLayoutParams(lp);
        return b;
    }

    private View.OnClickListener copier(final String label, final String text) {
        return new View.OnClickListener() { @Override public void onClick(View v) { UI.copy(host, label, text); } };
    }

    @Override public void onHide() { active = false; Async.cancel(poll); }
}
