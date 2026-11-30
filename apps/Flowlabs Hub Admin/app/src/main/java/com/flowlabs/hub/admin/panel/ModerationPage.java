package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.Report;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.Paged;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/** Moderação do chat: denúncias, punidos (silenciados/banidos) e regras (modo lento, palavras, imagens). */
public class ModerationPage extends Page {
    private int tab;

    @Override public String title() { return "Moderação do chat"; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        root.addView(UI.segmented(host, new String[]{"Denúncias", "Punidos", "Regras"}, tab, new UI.OnIndex() {
            @Override public void on(int i) { tab = i; host.reload(); }
        }));
        root.addView(UI.space(host, 10));
        final LinearLayout body = UI.vbox(host);
        root.addView(body);
        if (tab == 0) reports(body);
        else if (tab == 1) punished(body);
        else rules(body);
        return root;
    }

    interface Action { void go() throws Exception; }

    private void act(final Action a, final String ok) {
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { a.go(); return true; }
            @Override public void ok(Boolean v) { UI.toast(host, ok); host.reload(); }
            @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
        });
    }

    // ---------------------------------------------------------------- denúncias

    private void reports(final LinearLayout body) {
        Async.run(new Async.Job<List<Report>>() {
            @Override public List<Report> run() throws Exception { return Hub.api().reports(); }
            @Override public void ok(List<Report> all) {
                List<View> rows = new ArrayList<View>();
                for (final Report r : all) {
                    if (r.resolved) continue;
                    LinearLayout card = UI.vbox(host);
                    card.setPadding(UI.dp(host, 8), UI.dp(host, 8), UI.dp(host, 8), UI.dp(host, 8));
                    LinearLayout h = UI.hbox(host);
                    TextView who = UI.ellipsize(UI.text(host, r.msgNick + " · denunciado por " + r.reporterNick, 14.5f, Theme.text, true), 1);
                    who.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
                    h.addView(who);
                    h.addView(UI.caption(host, UI.ago(r.at)));
                    card.addView(h);
                    card.addView(UI.ellipsize(UI.body(host, "“" + r.msgText + "”"), 2));
                    card.addView(UI.ellipsize(UI.caption(host, "Motivo: " + r.reason), 1));
                    LinearLayout acts = UI.hbox(host);
                    acts.setPadding(0, UI.dp(host, 6), 0, 0);
                    LinearLayout ign = UI.button(host, "Ignorar", null, 1, new View.OnClickListener() {
                        @Override public void onClick(View v) { act(new Action() { public void go() throws Exception { Hub.api().resolveReport(r.id, false); } }, "Denúncia arquivada"); }
                    });
                    ign.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
                    LinearLayout del = UI.button(host, "Apagar msg", "trash", 2, new View.OnClickListener() {
                        @Override public void onClick(View v) { act(new Action() { public void go() throws Exception { Hub.api().resolveReport(r.id, true); } }, "Mensagem apagada"); }
                    });
                    del.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
                    LinearLayout mute = UI.button(host, "1 h", "clock", 1, new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            act(new Action() { public void go() throws Exception {
                                Hub.api().muteUser(r.msgUserId, 60);
                                Hub.api().resolveReport(r.id, true);
                            } }, r.msgNick + " silenciado por 1 hora");
                        }
                    });
                    mute.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 0.8f), host, 8, 0, 0, 0));
                    acts.addView(ign); acts.addView(del); acts.addView(mute);
                    card.addView(acts);
                    rows.add(card);
                }
                if (rows.isEmpty()) { body.addView(UI.empty(host, "shield", "Nenhuma denúncia", "Quando alguém denunciar uma mensagem, ela aparece aqui.")); return; }
                LinearLayout card = UI.card(host);
                card.setPadding(UI.dp(host, 6), UI.dp(host, 4), UI.dp(host, 6), UI.dp(host, 4));
                card.addView(new Paged(host, rows, 1, host.rowsFit(150, 60 + 52), 0));
                body.addView(card);
            }
        });
    }

    // ---------------------------------------------------------------- punidos

    private void punished(final LinearLayout body) {
        Async.run(new Async.Job<List<User>>() {
            @Override public List<User> run() throws Exception { return Hub.api().listUsers(); }
            @Override public void ok(List<User> users) {
                List<View> rows = new ArrayList<View>();
                for (final User u : users) {
                    if (!u.muted() && !u.chatBanned && u.warnings == 0) continue;
                    String st = u.chatBanned ? "banido do chat" : u.muted() ? "silenciado até " + UI.time(u.chatMutedUntil) : "";
                    if (u.warnings > 0) st += (st.isEmpty() ? "" : " · ") + u.warnings + (u.warnings == 1 ? " advertência" : " advertências");
                    LinearLayout r = UI.row(host, u.chatBanned ? "lock" : "clock", u.nick, st, null);
                    if (u.muted() || u.chatBanned) {
                        View free = UI.button(host, "Liberar", "check", 1, new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                act(new Action() { public void go() throws Exception {
                                    Hub.api().muteUser(u.id, 0);
                                    Hub.api().setChatBan(u.id, false);
                                } }, u.nick + " liberado no chat");
                            }
                        });
                        free.setLayoutParams(UI.lp(UI.WRAP, UI.WRAP));
                        r.addView(free);
                    }
                    rows.add(r);
                }
                if (rows.isEmpty()) { body.addView(UI.empty(host, "check", "Ninguém punido", "Use segurar numa mensagem do chat para silenciar, advertir ou banir.")); return; }
                LinearLayout card = UI.card(host);
                card.setPadding(UI.dp(host, 6), UI.dp(host, 4), UI.dp(host, 6), UI.dp(host, 4));
                card.addView(new Paged(host, rows, 1, host.rowsFit(66, 60 + 52), 0));
                body.addView(card);
            }
        });
    }

    // ---------------------------------------------------------------- regras

    private void rules(final LinearLayout body) {
        Async.run(new Async.Job<AppConfig>() {
            @Override public AppConfig run() throws Exception { return Hub.api().getConfig(); }
            @Override public void ok(final AppConfig cfg) {
                LinearLayout c = UI.card(host);
                c.addView(UI.toggleRow(host, "chat", "Chat ativo", "Desligado = só a equipe fala", cfg.chatEnabled, new UI.OnBool() {
                    @Override public void on(boolean on) { cfg.chatEnabled = on; }
                }));
                c.addView(UI.toggleRow(host, "image", "Permitir imagens", "Membros podem enviar fotos no chat", cfg.chatImages, new UI.OnBool() {
                    @Override public void on(boolean on) { cfg.chatImages = on; }
                }));
                final EditText slow = UI.number(host, "0", false);
                slow.setText(String.valueOf(cfg.slowModeSec));
                c.addView(UI.labeled(host, "Modo lento (segundos entre mensagens, 0 = livre)", slow));
                final EditText words = UI.area(host, "palavra1, palavra2, link-de-golpe", 2);
                words.setText(cfg.bannedWords);
                c.addView(UI.labeled(host, "Palavras bloqueadas (viram ***)", words));
                body.addView(c);
                LinearLayout btns = UI.hbox(host);
                LinearLayout save = UI.button(host, "Salvar regras", "check", 0, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        cfg.slowModeSec = (int) Math.max(0, Math.min(3600, UI.parseLong(slow.getText().toString(), 0)));
                        cfg.bannedWords = words.getText().toString().trim();
                        act(new Action() { public void go() throws Exception { Hub.api().saveConfig(cfg); } }, "Regras do chat salvas");
                    }
                });
                save.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
                LinearLayout clear = UI.button(host, "Limpar chat", "trash", 2, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        UI.confirm(host, "Limpar chat", "Apagar TODAS as mensagens do chat global?", "Apagar tudo", true, new Runnable() {
                            @Override public void run() { act(new Action() { public void go() throws Exception { Hub.api().clearChat(); } }, "Chat limpo"); }
                        });
                    }
                });
                clear.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
                btns.addView(save);
                btns.addView(clear);
                body.addView(btns);
            }
        });
    }
}
