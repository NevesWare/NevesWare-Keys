package com.flowlabs.hub.admin.pages;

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
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.List;

/** Chat global com atualização automática. No app admin, segure uma mensagem para apagar. */
public class ChatPage extends Page {

    private LinearLayout list;
    private ScrollView scroll;
    private TextView status;
    private String lastKey = "";
    private boolean active;

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (!active) return;
            load();
            Async.later(this, 3000);
        }
    };

    @Override public String title() { return Flavor.ADMIN ? "Chat global (moderação)" : "Chat global"; }
    @Override public boolean scrollable() { return false; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);

        LinearLayout head = UI.hbox(host);
        head.setBackground(UI.glass(host, 16, false));
        head.setPadding(UI.dp(host, 14), UI.dp(host, 10), UI.dp(host, 14), UI.dp(host, 10));
        head.addView(UI.icon(host, "dot", Theme.success, 14));
        status = UI.text(host, "Conectado", 13.5f, Theme.text, true);
        status.setPadding(UI.dp(host, 6), 0, 0, 0);
        status.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        head.addView(status);
        head.addView(UI.caption(host, Flavor.ADMIN ? "Segure para apagar" : "Seja respeitoso"));
        root.addView(head);

        list = UI.vbox(host);
        list.setPadding(0, UI.dp(host, 10), 0, UI.dp(host, 6));
        scroll = UI.scroll(host, list);
        root.addView(scroll, UI.lp(UI.MATCH, 0, 1f));

        root.addView(Bubbles.inputBar(host, "Mensagem…", new Bubbles.OnSend() {
            @Override public void send(final String text, final EditText field) {
                if (text.trim().isEmpty()) return;
                final User u = Hub.user();
                Async.run(new Async.Job<Boolean>() {
                    @Override public Boolean run() throws Exception { Hub.api().sendChat(u, text); return true; }
                    @Override public void ok(Boolean v) { field.setText(""); load(); }
                });
            }
        }));

        lastKey = "";
        active = true;
        Async.cancel(poll);
        Async.later(poll, 0);
        return root;
    }

    private void load() {
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception { return new Object[]{Hub.api().chat(150), Hub.api().getConfig()}; }
            @SuppressWarnings("unchecked")
            @Override public void ok(Object[] r) {
                List<ChatMsg> msgs = (List<ChatMsg>) r[0];
                AppConfig cfg = (AppConfig) r[1];
                status.setText(cfg.chatEnabled ? "Conectado" : "Chat desativado pela equipe");
                String key = msgs.size() + ":" + (msgs.isEmpty() ? "" : msgs.get(msgs.size() - 1).id);
                if (key.equals(lastKey)) return;
                lastKey = key;
                render(msgs);
            }
            @Override public void err(Exception e) { status.setText("Sem conexão…"); }
        });
    }

    private void render(List<ChatMsg> msgs) {
        list.removeAllViews();
        if (msgs.isEmpty()) list.addView(UI.empty(host, "chat", "Nenhuma mensagem", "Seja o primeiro a falar!"));
        String me = Hub.user().id;
        for (final ChatMsg m : msgs) {
            LinearLayout b = Bubbles.bubble(host, m.nick, m.role, m.text, m.at, m.userId.equals(me));
            if (Flavor.ADMIN) {
                b.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override public boolean onLongClick(View v) {
                        UI.confirm(host, "Apagar mensagem", "Apagar a mensagem de " + m.nick + "?", "Apagar", true, new Runnable() {
                            @Override public void run() {
                                Async.run(new Async.Job<Boolean>() {
                                    @Override public Boolean run() throws Exception { Hub.api().deleteChat(m.id); return true; }
                                    @Override public void ok(Boolean v) { load(); }
                                });
                            }
                        });
                        return true;
                    }
                });
            }
            list.addView(b);
        }
        Bubbles.scrollToBottom(scroll);
    }

    @Override public void onHide() {
        active = false;
        Async.cancel(poll);
    }
}
