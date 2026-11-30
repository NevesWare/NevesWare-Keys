package com.flowlabs.hub.admin.pages;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.flowlabs.hub.admin.Flavor;
import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.ChatMsg;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.ui.Files;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.List;

/**
 * Chat global estilo WhatsApp: texto e imagens, mensagem fixada, denúncia.
 * No admin, segurar uma mensagem abre a moderação (apagar, fixar, silenciar, banir, advertir).
 */
public class ChatPage extends Page {

    private LinearLayout list, pinBox;
    private ScrollView scroll;
    private TextView status;
    private String lastKey = "";
    private boolean active;
    private AppConfig cfg = new AppConfig();

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (!active) return;
            load();
            Async.later(this, 2000);
        }
    };

    @Override public String title() { return "Chat global"; }
    @Override public boolean scrollable() { return false; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        status = UI.ellipsize(UI.caption(host, "conectando…"), 1);
        status.setTextColor(Theme.success);
        TextView title = UI.text(host, "Chat global", 16, Theme.text, true);
        View right = null;
        final Page mod = Flavor.moderationPage();
        if (mod != null) right = UI.iconButton(host, "shield", 42, new View.OnClickListener() {
            @Override public void onClick(View v) { host.push(Flavor.moderationPage()); }
        });
        root.addView(Bubbles.header(host, "chat", null, title, status, right));

        pinBox = UI.vbox(host);
        root.addView(pinBox);

        list = UI.vbox(host);
        list.setPadding(0, UI.dp(host, 6), 0, UI.dp(host, 6));
        scroll = UI.scroll(host, list);
        root.addView(scroll, UI.lp(UI.MATCH, 0, 1f));

        root.addView(Bubbles.inputBar(host, "Mensagem", new Bubbles.OnSend() {
            @Override public void send(final String text, final EditText field) {
                if (text.trim().isEmpty()) return;
                field.setText("");
                sendMsg(text, "", field);
            }
        }, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!cfg.chatImages && !Hub.user().isStaff()) { UI.toast(host, "Envio de imagens desativado no chat"); return; }
                Files.pickImage(host, Files.PICK_IMAGE);
            }
        }));

        lastKey = "";
        active = true;
        Async.cancel(poll);
        Async.later(poll, 0);
        return root;
    }

    private void sendMsg(final String text, final String imageUrl, final EditText field) {
        final User u = Hub.user();
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().sendChat(u, text, imageUrl); return true; }
            @Override public void ok(Boolean v) { load(); }
            @Override public void err(Exception e) { if (field != null) field.setText(text); UI.toast(host, Async.msg(e)); }
        });
    }

    @Override public void onResult(int req, int res, Intent data) {
        if (req != Files.PICK_IMAGE || res != Activity.RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        UI.toast(host, "Enviando imagem…");
        Async.run(new Async.Job<String>() {
            @Override public String run() throws Exception {
                Files.Picked p = Files.compressImage(host, uri, 1280);
                return Hub.api().uploadFile(p.path, p.name, "chat");
            }
            @Override public void ok(String url) { sendMsg("", url, null); }
            @Override public void err(Exception e) { UI.toast(host, Async.msg(e)); }
        });
    }

    private void load() {
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception { return new Object[]{Hub.api().chat(150), Hub.api().getConfig()}; }
            @SuppressWarnings("unchecked")
            @Override public void ok(Object[] r) {
                List<ChatMsg> msgs = (List<ChatMsg>) r[0];
                cfg = (AppConfig) r[1];
                String st = cfg.chatEnabled ? "online · " + msgs.size() + " mensagens" : "chat desativado pela equipe";
                if (cfg.slowModeSec > 0) st += " · modo lento " + cfg.slowModeSec + "s";
                status.setText(st);
                status.setTextColor(cfg.chatEnabled ? Theme.success : Theme.textFaint);
                StringBuilder key = new StringBuilder().append(msgs.size()).append(':');
                if (!msgs.isEmpty()) key.append(msgs.get(msgs.size() - 1).id);
                for (ChatMsg m : msgs) if (m.pinned) key.append(":p").append(m.id);
                if (key.toString().equals(lastKey)) return;
                lastKey = key.toString();
                render(msgs);
            }
            @Override public void err(Exception e) { status.setText("sem conexão…"); status.setTextColor(Theme.textFaint); }
        });
    }

    private void render(List<ChatMsg> msgs) {
        pinBox.removeAllViews();
        for (final ChatMsg m : msgs) if (m.pinned) {
            LinearLayout pin = UI.hbox(host);
            pin.setBackground(UI.glass(host, 18, false));
            pin.setPadding(UI.dp(host, 12), UI.dp(host, 8), UI.dp(host, 12), UI.dp(host, 8));
            pin.addView(UI.icon(host, "star", Theme.warn, 16));
            TextView pt = UI.ellipsize(UI.text(host, m.nick + ": " + (m.text.isEmpty() ? "[imagem]" : m.text), 13.5f, Theme.text, false), 2);
            pt.setPadding(UI.dp(host, 8), 0, 0, 0);
            pin.addView(pt);
            pin.setLayoutParams(UI.margins(UI.lp(UI.MATCH, UI.WRAP), host, 0, 8, 0, 0));
            pinBox.addView(pin);
        }
        list.removeAllViews();
        if (msgs.isEmpty()) list.addView(UI.empty(host, "chat", "Nenhuma mensagem", "Seja o primeiro a falar!"));
        String me = Hub.user().id;
        long prev = 0;
        String prevUser = "";
        for (final ChatMsg m : msgs) {
            if (prev == 0 || !Bubbles.sameDay(prev, m.at)) { list.addView(Bubbles.dateChip(host, m.at)); prevUser = ""; }
            boolean showNick = !m.userId.equals(prevUser);
            prev = m.at;
            prevUser = m.userId;
            final boolean mine = m.userId.equals(me);
            LinearLayout b = Bubbles.bubble(host, m.nick, m.role, m.text, m.imageUrl, m.at, mine, showNick, Bubbles.TICK_NONE);
            b.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) { actions(m, mine); return true; }
            });
            list.addView(b);
        }
        Bubbles.scrollToBottom(scroll);
    }

    /** Menu ao segurar uma mensagem. */
    private void actions(final ChatMsg m, boolean mine) {
        final boolean staff = Flavor.ADMIN && Hub.user().isStaff();
        final String[] opts = staff
                ? new String[]{"Copiar texto", m.pinned ? "Desafixar" : "Fixar no topo", "Apagar mensagem", "Silenciar autor 10 min",
                "Silenciar autor 1 hora", "Silenciar autor 1 dia", "Advertir autor", "Banir autor do chat"}
                : mine ? new String[]{"Copiar texto"} : new String[]{"Copiar texto", "Denunciar"};
        UI.choose(host, m.nick, opts, new UI.OnIndex() {
            @Override public void on(int i) {
                String o = opts[i];
                if (o.startsWith("Copiar")) { UI.copy(host, "Mensagem", m.text); return; }
                if (o.equals("Denunciar")) { report(m); return; }
                if (!staff) return;
                if (o.startsWith("Fixar") || o.startsWith("Desafixar")) run(new Action() { public void go() throws Exception { Hub.api().pinChat(m.id, !m.pinned); } }, "Pronto");
                else if (o.startsWith("Apagar")) run(new Action() { public void go() throws Exception { Hub.api().deleteChat(m.id); } }, "Mensagem apagada");
                else if (o.endsWith("10 min")) run(new Action() { public void go() throws Exception { Hub.api().muteUser(m.userId, 10); } }, m.nick + " silenciado por 10 min");
                else if (o.endsWith("1 hora")) run(new Action() { public void go() throws Exception { Hub.api().muteUser(m.userId, 60); } }, m.nick + " silenciado por 1 hora");
                else if (o.endsWith("1 dia")) run(new Action() { public void go() throws Exception { Hub.api().muteUser(m.userId, 1440); } }, m.nick + " silenciado por 1 dia");
                else if (o.startsWith("Advertir")) run(new Action() { public void go() throws Exception { Hub.api().warnUser(m.userId); } }, m.nick + " advertido");
                else if (o.startsWith("Banir")) run(new Action() { public void go() throws Exception { Hub.api().setChatBan(m.userId, true); } }, m.nick + " banido do chat");
            }
        });
    }

    private void report(final ChatMsg m) {
        UI.prompt(host, "Denunciar mensagem", new String[]{"Motivo (spam, ofensa, golpe…)"}, null, null, "Denunciar", new UI.OnTexts() {
            @Override public void on(final String[] v) {
                run(new Action() { public void go() throws Exception { Hub.api().reportChat(Hub.user(), m.id, v[0]); } },
                        "Denúncia enviada para a equipe");
            }
        });
    }

    interface Action { void go() throws Exception; }

    private void run(final Action a, final String ok) {
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { a.go(); return true; }
            @Override public void ok(Boolean v) { UI.toast(host, ok); lastKey = ""; load(); }
            @Override public void err(Exception e) { UI.toast(host, Async.msg(e)); }
        });
    }

    @Override public void onHide() {
        active = false;
        Async.cancel(poll);
    }
}
