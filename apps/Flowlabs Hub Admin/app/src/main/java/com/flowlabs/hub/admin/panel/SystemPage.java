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
    private int tab;
    private EditText fCode, fName, fApk;
    private long apkSize = -1;

    @Override public String title() { return "Sistema"; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        Async.run(new Async.Job<AppConfig>() {
            @Override public AppConfig run() throws Exception { return Hub.api().getConfig(); }
            @Override public void ok(AppConfig cfg) { fill(root, cfg); }
        });
        return root;
    }

    private void fill(LinearLayout root, final AppConfig cfg) {
        root.addView(UI.segmented(host, new String[]{"Status", "Versão", "Pix", "Links", "Mais", "Dev"}, tab, new UI.OnIndex() {
            @Override public void on(int i) { tab = i; host.reload(); }
        }));
        root.addView(UI.space(host, 10));
        if (tab == 0) {
        LinearLayout m = UI.card(host);
        m.addView(UI.toggleRow(host, "power", "App em manutenção", "Clientes veem a tela de manutenção", cfg.maintenance, new UI.OnBool() {
            @Override public void on(boolean on) { cfg.maintenance = on; }
        }));
        final EditText msg = UI.area(host, "Mensagem de manutenção", 2);
        msg.setText(cfg.maintenanceMsg);
        m.addView(UI.labeled(host, "Mensagem exibida", msg));
        m.addView(UI.button(host, "Salvar manutenção", "check", 0, new View.OnClickListener() {
            @Override public void onClick(View v) {
                cfg.maintenanceMsg = msg.getText().toString().trim();
                save(cfg, cfg.maintenance ? "Manutenção ativada" : "Manutenção salva");
            }
        }));
        root.addView(m);
        } else if (tab == 1) {
        LinearLayout u = UI.card(host);
        u.addView(UI.caption(host, "APK novo com versionCode maior → envie para um link → publique aqui."));
        u.addView(UI.space(host, 8));
        LinearLayout vr = UI.hbox(host);
        final EditText code = UI.number(host, "Ex.: 2", false);
        fCode = code;
        code.setText(String.valueOf(cfg.latestVersionCode));
        View cl = UI.labeled(host, "versionCode", code);
        cl.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        final EditText name = UI.input(host, "Ex.: 1.1", false);
        fName = name;
        name.setText(cfg.latestVersionName);
        View nl = UI.labeled(host, "versionName", name);
        nl.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
        vr.addView(cl);
        vr.addView(nl);
        u.addView(vr);
        final EditText apk = UI.input(host, "https://…/flowlabs-hub.apk", false);
        fApk = apk;
        apk.setText(cfg.apkUrl);
        u.addView(UI.button(host, "Enviar APK do celular", "upload", 1, new View.OnClickListener() {
            @Override public void onClick(View v) { com.flowlabs.hub.admin.ui.Files.pickApk(host, com.flowlabs.hub.admin.ui.Files.PICK_APK); }
        }));
        u.addView(UI.space(host, 8));
        u.addView(UI.labeled(host, "Link do APK (preenchido ao enviar)", apk));
        final EditText log = UI.area(host, "• Novidade 1\n• Correção 2", 2);
        log.setText(cfg.changelog);
        u.addView(UI.labeled(host, "Novidades (changelog)", log));
        final boolean[] force = {cfg.forceUpdate};
        u.addView(UI.toggleRow(host, "lock", "Atualização obrigatória", "Bloqueia versões antigas até atualizar", cfg.forceUpdate, new UI.OnBool() {
            @Override public void on(boolean on) { force[0] = on; }
        }));
        u.addView(UI.button(host, "Publicar atualização", "upload", 0, new View.OnClickListener() {
            @Override public void onClick(View v) {
                final int c = (int) UI.parseLong(code.getText().toString(), -1);
                if (c < 1) { UI.toast(host, "versionCode inválido"); return; }
                final String url = apk.getText().toString().trim();
                if (!url.isEmpty() && !url.startsWith("http")) { UI.toast(host, "O link precisa começar com http(s)://"); return; }
                UI.confirm(host, "Publicar atualização", "Clientes com versionCode menor que " + c + " vão ver o aviso"
                        + (force[0] ? " e serão obrigados a atualizar." : "."), "Publicar", false, new Runnable() {
                    @Override public void run() {
                        cfg.latestVersionCode = c;
                        cfg.latestVersionName = name.getText().toString().trim();
                        cfg.apkUrl = url;
                        if (apkSize >= 0) cfg.apkSize = apkSize;
                        cfg.changelog = log.getText().toString().trim();
                        cfg.forceUpdate = force[0];
                        save(cfg, "Atualização publicada");
                    }
                });
            }
        }));
        root.addView(u);
        } else if (tab == 2) {
            pix(root, cfg);
        } else if (tab == 3) {
        LinearLayout l = UI.card(host);
        final EditText site = UI.input(host, "https://flowlabs…", false);
        site.setText(cfg.siteUrl);
        final EditText disc = UI.input(host, "https://discord.gg/…", false);
        disc.setText(cfg.discordUrl);
        l.addView(UI.labeled(host, "Site da Flowlabs (vazio = \"Em breve\")", site));
        l.addView(UI.labeled(host, "Discord da Flowlabs (vazio = \"Em breve\")", disc));
        l.addView(UI.button(host, "Salvar links", "check", 0, new View.OnClickListener() {
            @Override public void onClick(View v) {
                cfg.siteUrl = site.getText().toString().trim();
                cfg.discordUrl = disc.getText().toString().trim();
                save(cfg, "Links salvos");
            }
        }));
        root.addView(l);
        } else if (tab == 4) {
        LinearLayout r = UI.card(host);
        r.addView(UI.toggleRow(host, "chat", "Chat global ativo", "Desligado = só a equipe pode falar", cfg.chatEnabled, new UI.OnBool() {
            @Override public void on(boolean on) { cfg.chatEnabled = on; }
        }));
        r.addView(UI.toggleRow(host, "user", "Criação de conta", "Libera o botão \"Criar conta\" no login", cfg.registerEnabled, new UI.OnBool() {
            @Override public void on(boolean on) { cfg.registerEnabled = on; }
        }));
        r.addView(UI.toggleRow(host, "support", "Suporte online", null, cfg.supportOnline, new UI.OnBool() {
            @Override public void on(boolean on) { cfg.supportOnline = on; }
        }));
        LinearLayout cr = UI.hbox(host);
        final EditText start = UI.number(host, "500", false);
        start.setText(String.valueOf(cfg.startCoins));
        View sl = UI.labeled(host, "FC para contas novas", start);
        sl.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        final EditText daily = UI.number(host, "50", false);
        daily.setText(String.valueOf(cfg.dailyReward));
        View dl = UI.labeled(host, "Recompensa diária (0 = off)", daily);
        dl.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
        cr.addView(sl);
        cr.addView(dl);
        r.addView(cr);
        r.addView(UI.button(host, "Salvar recursos", "check", 0, new View.OnClickListener() {
            @Override public void onClick(View v) {
                cfg.startCoins = Math.max(0, UI.parseLong(start.getText().toString(), 500));
                cfg.dailyReward = Math.max(0, UI.parseLong(daily.getText().toString(), 50));
                save(cfg, "Recursos salvos");
            }
        }));
        root.addView(r);
        } else {
        LinearLayout dev = UI.card(host);
        dev.addView(UI.caption(host, "Enquanto o Supabase não está conectado, os dados ficam salvos neste aparelho."));
        dev.addView(UI.space(host, 10));
        dev.addView(UI.button(host, "Restaurar dados de exemplo", "refresh", 2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                UI.confirm(host, "Restaurar dados", "Apaga contas, itens, códigos, tickets e chat locais e recria os dados de exemplo.", "Restaurar", true, new Runnable() {
                    @Override public void run() {
                        //noinspection ResultOfMethodCallIgnored
                        new File(host.getFilesDir(), "flowlabs_db.json").delete();
                        Hub.logout();
                        Intent i = new Intent(host, SplashActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        host.startActivity(i);
                        Runtime.getRuntime().exit(0);
                    }
                });
            }
        }));
        root.addView(dev);
        }
    }

    /** Pagamento por Pix da loja de saldo. */
    private void pix(LinearLayout root, final AppConfig cfg) {
        LinearLayout c = UI.card(host);
        final String[] types = {"aleatoria", "cpf", "cnpj", "email", "telefone"};
        int sel = 0;
        for (int i = 0; i < types.length; i++) if (types[i].equals(cfg.pixKeyType)) sel = i;
        final int[] t = {sel};
        final LinearLayout seg = UI.vbox(host);
        final Runnable[] paint = new Runnable[1];
        paint[0] = new Runnable() {
            @Override public void run() {
                seg.removeAllViews();
                seg.addView(UI.segmented(host, new String[]{"Aleatória", "CPF", "CNPJ", "E-mail", "Celular"}, t[0], new UI.OnIndex() {
                    @Override public void on(int i) { t[0] = i; paint[0].run(); }
                }));
            }
        };
        paint[0].run();
        c.addView(UI.labeled(host, "Tipo da chave", seg));
        c.addView(UI.space(host, 8));
        final EditText key = UI.input(host, "Sua chave Pix", false);
        key.setText(cfg.pixKey);
        c.addView(UI.labeled(host, "Chave Pix", key));
        LinearLayout r = UI.hbox(host);
        final EditText name = UI.input(host, "Nome do recebedor", false);
        name.setText(cfg.pixName);
        View nl = UI.labeled(host, "Nome (como no banco)", name);
        nl.setLayoutParams(UI.lp(0, UI.WRAP, 1.3f));
        final EditText city = UI.input(host, "Cidade", false);
        city.setText(cfg.pixCity);
        View cl = UI.labeled(host, "Cidade", city);
        cl.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
        r.addView(nl); r.addView(cl);
        c.addView(r);
        final EditText ins = UI.area(host, "Ex.: envie o comprovante com o nome do pagador. Liberação em até 30 min.", 2);
        ins.setText(cfg.pixInstructions);
        c.addView(UI.labeled(host, "Instruções extras (aparecem no pedido)", ins));
        c.addView(UI.toggleRow(host, "coin", "Loja de saldo aberta", "Desligado = ninguém consegue criar pedidos", cfg.coinShopEnabled, new UI.OnBool() {
            @Override public void on(boolean on) { cfg.coinShopEnabled = on; }
        }));
        root.addView(c);
        LinearLayout btns = UI.hbox(host);
        LinearLayout save = UI.button(host, "Salvar Pix", "check", 0, new View.OnClickListener() {
            @Override public void onClick(View v) {
                cfg.pixKeyType = types[t[0]];
                cfg.pixKey = com.flowlabs.hub.admin.core.Pix.normalizeKey(key.getText().toString(), cfg.pixKeyType);
                cfg.pixName = name.getText().toString().trim();
                cfg.pixCity = city.getText().toString().trim();
                cfg.pixInstructions = ins.getText().toString().trim();
                save(cfg, "Pix salvo");
            }
        });
        save.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout test = UI.button(host, "Testar", "copy", 1, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String code = com.flowlabs.hub.admin.core.Pix.payload(key.getText().toString(), types[t[0]], name.getText().toString(),
                        city.getText().toString(), 100, "TESTE", "Teste FlowLabs");
                UI.copy(host, "Pix Copia e Cola", code);
                UI.alert(host, "Pix de teste (R$ 1,00)", "Copiado! Cole no app do seu banco para conferir se a chave e o nome aparecem certos.\n\n" + code);
            }
        });
        test.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 0.6f), host, 10, 0, 0, 0));
        btns.addView(save); btns.addView(test);
        root.addView(btns);
    }

    /** APK escolhido: lê versionCode/versionName de dentro do arquivo e envia para o servidor. */
    @Override public void onResult(int req, int res, Intent data) {
        if (req != com.flowlabs.hub.admin.ui.Files.PICK_APK || res != android.app.Activity.RESULT_OK || data == null || data.getData() == null) return;
        final android.net.Uri uri = data.getData();
        UI.toast(host, "Enviando APK…");
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception {
                com.flowlabs.hub.admin.ui.Files.Picked p = com.flowlabs.hub.admin.ui.Files.copyToCache(host, uri);
                android.content.pm.PackageInfo pi = host.getPackageManager().getPackageArchiveInfo(p.path, 0);
                if (pi == null) throw new Exception("Esse arquivo não parece ser um APK válido");
                String link = Hub.api().uploadFile(p.path, "flowlabs-hub-" + pi.versionName + ".apk", "apk");
                return new Object[]{pi, link, p.size};
            }
            @Override public void ok(Object[] r) {
                android.content.pm.PackageInfo pi = (android.content.pm.PackageInfo) r[0];
                if (fCode != null) fCode.setText(String.valueOf(pi.versionCode));
                if (fName != null) fName.setText(pi.versionName);
                if (fApk != null) fApk.setText((String) r[1]);
                apkSize = (Long) r[2];
                com.flowlabs.hub.admin.ui.Fx.success(host, "APK enviado", pi.packageName + " · versão " + pi.versionName + " (" + pi.versionCode
                        + "). Confira as novidades e toque em Publicar atualização.");
            }
            @Override public void err(Exception e) { UI.alert(host, "Falha no envio", Async.msg(e)); }
        });
    }

    private void save(final AppConfig cfg, final String ok) {
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().saveConfig(cfg); return true; }
            @Override public void ok(Boolean r) { UI.toast(host, ok); host.reload(); }
            @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
        });
    }
}
