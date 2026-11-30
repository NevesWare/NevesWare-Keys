package com.flowlabs.hub.admin.panel;

import android.content.Intent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.flowlabs.hub.admin.SplashActivity;
import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.UI;

import java.io.File;

/** Manutenção, envio de atualização (novo APK), links e recursos do app. */
public class SystemPage extends Page {

    @Override public String title() { return "Sistema"; }

    @Override public View build() {
        LinearLayout root = UI.vbox(host);
        Async.call(() -> Hub.api().getConfig(), cfg -> fill(root, cfg));
        return root;
    }

    private void fill(LinearLayout root, AppConfig cfg) {
        // ---- manutenção
        root.addView(UI.section(host, "Manutenção"));
        LinearLayout m = UI.card(host);
        m.addView(UI.toggleRow(host, "power", "App em manutenção", "Clientes veem a tela de manutenção", cfg.maintenance, on -> cfg.maintenance = on));
        EditText msg = UI.area(host, "Mensagem de manutenção", 2);
        msg.setText(cfg.maintenanceMsg);
        m.addView(UI.labeled(host, "Mensagem exibida", msg));
        m.addView(UI.button(host, "Salvar manutenção", "check", 0, v -> {
            cfg.maintenanceMsg = msg.getText().toString().trim();
            save(cfg, cfg.maintenance ? "Manutenção ativada" : "Manutenção salva");
        }));
        root.addView(m);

        // ---- atualização
        root.addView(UI.section(host, "Enviar atualização"));
        LinearLayout u = UI.card(host);
        u.addView(UI.caption(host, "Gere o APK novo com versionCode maior, envie para um link (GitHub Releases, Drive, Supabase Storage…) e publique aqui."));
        u.addView(UI.space(host, 10));
        LinearLayout vr = UI.hbox(host);
        EditText code = UI.number(host, "Ex.: 2", false);
        code.setText(String.valueOf(cfg.latestVersionCode));
        View cl = UI.labeled(host, "versionCode", code);
        cl.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        EditText name = UI.input(host, "Ex.: 1.1", false);
        name.setText(cfg.latestVersionName);
        View nl = UI.labeled(host, "versionName", name);
        nl.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
        vr.addView(cl);
        vr.addView(nl);
        u.addView(vr);
        EditText apk = UI.input(host, "https://…/flowlabs-hub.apk", false);
        apk.setText(cfg.apkUrl);
        u.addView(UI.labeled(host, "Link do APK", apk));
        EditText log = UI.area(host, "• Novidade 1\n• Correção 2", 3);
        log.setText(cfg.changelog);
        u.addView(UI.labeled(host, "Novidades (changelog)", log));
        final boolean[] force = {cfg.forceUpdate};
        u.addView(UI.toggleRow(host, "lock", "Atualização obrigatória", "Bloqueia versões antigas até atualizar", cfg.forceUpdate, on -> force[0] = on));
        u.addView(UI.button(host, "Publicar atualização", "upload", 0, v -> {
            int c = (int) UI.parseLong(code.getText().toString(), -1);
            if (c < 1) { UI.toast(host, "versionCode inválido"); return; }
            String url = apk.getText().toString().trim();
            if (!url.isEmpty() && !url.startsWith("http")) { UI.toast(host, "O link precisa começar com http(s)://"); return; }
            UI.confirm(host, "Publicar atualização", "Clientes com versionCode menor que " + c + " vão ver o aviso" + (force[0] ? " e serão obrigados a atualizar." : "."), "Publicar", false, () -> {
                cfg.latestVersionCode = c;
                cfg.latestVersionName = name.getText().toString().trim();
                cfg.apkUrl = url;
                cfg.changelog = log.getText().toString().trim();
                cfg.forceUpdate = force[0];
                save(cfg, "Atualização publicada");
            });
        }));
        root.addView(u);

        // ---- links
        root.addView(UI.section(host, "Links"));
        LinearLayout l = UI.card(host);
        EditText site = UI.input(host, "https://flowlabs…", false);
        site.setText(cfg.siteUrl);
        EditText disc = UI.input(host, "https://discord.gg/…", false);
        disc.setText(cfg.discordUrl);
        l.addView(UI.labeled(host, "Site da Flowlabs (vazio = \"Em breve\")", site));
        l.addView(UI.labeled(host, "Discord da Flowlabs (vazio = \"Em breve\")", disc));
        l.addView(UI.button(host, "Salvar links", "check", 0, v -> {
            cfg.siteUrl = site.getText().toString().trim();
            cfg.discordUrl = disc.getText().toString().trim();
            save(cfg, "Links salvos");
        }));
        root.addView(l);

        // ---- recursos
        root.addView(UI.section(host, "Recursos do app"));
        LinearLayout r = UI.card(host);
        r.addView(UI.toggleRow(host, "chat", "Chat global ativo", "Desligado = só a equipe pode falar", cfg.chatEnabled, on -> cfg.chatEnabled = on));
        r.addView(UI.toggleRow(host, "user", "Criação de conta", "Libera o botão \"Criar conta\" no login", cfg.registerEnabled, on -> cfg.registerEnabled = on));
        r.addView(UI.toggleRow(host, "support", "Suporte online", null, cfg.supportOnline, on -> cfg.supportOnline = on));
        EditText start = UI.number(host, "500", false);
        start.setText(String.valueOf(cfg.startCoins));
        r.addView(UI.labeled(host, "Flow Coins grátis para contas novas", start));
        r.addView(UI.button(host, "Salvar recursos", "check", 0, v -> {
            cfg.startCoins = Math.max(0, UI.parseLong(start.getText().toString(), 500));
            save(cfg, "Recursos salvos");
        }));
        root.addView(r);

        // ---- dados locais (só enquanto não há Supabase)
        root.addView(UI.section(host, "Desenvolvimento"));
        LinearLayout dev = UI.card(host);
        dev.addView(UI.caption(host, "Enquanto o Supabase não está conectado, os dados ficam salvos neste aparelho."));
        dev.addView(UI.space(host, 10));
        dev.addView(UI.button(host, "Restaurar dados de exemplo", "refresh", 2, v ->
                UI.confirm(host, "Restaurar dados", "Apaga contas, itens, tickets e chat locais e recria os dados de exemplo.", "Restaurar", true, () -> {
                    //noinspection ResultOfMethodCallIgnored
                    new File(host.getFilesDir(), "flowlabs_db.json").delete();
                    Hub.logout();
                    Intent i = new Intent(host, SplashActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    host.startActivity(i);
                    Runtime.getRuntime().exit(0);
                })));
        root.addView(dev);
    }

    private void save(AppConfig cfg, String ok) {
        Async.call(() -> { Hub.api().saveConfig(cfg); return true; }, r -> { UI.toast(host, ok); host.reload(); },
                e -> UI.alert(host, "Ops", e.getMessage()));
    }
}
