package com.flowlabs.hub.admin;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.ui.Files;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.io.File;

/**
 * Tela de atualização: baixa o APK com barra de progresso e abre o instalador do Android.
 * Na atualização obrigatória não existe "Depois": o app fica parado aqui até atualizar.
 * (O Android sempre pede a confirmação "Instalar" — apps comuns não instalam sem o toque do usuário.)
 */
public final class UpdateScreen {
    private UpdateScreen() {}

    public interface Later { void later(); }

    public static View build(final BaseActivity a, final AppConfig cfg, final Later later) {
        LinearLayout box = UI.vbox(a);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = UI.dp(a, 24);
        box.setPadding(p, p, p, p);
        box.addView(UI.vflex(a));
        View logo = Brand.logo(a, 84);
        box.addView(logo);
        UI.popIn(logo);
        TextView t = UI.centered(UI.text(a, cfg.forceUpdate ? "Atualização obrigatória" : "Nova versão disponível", 26, Theme.text, true));
        t.setPadding(0, UI.dp(a, 20), 0, UI.dp(a, 4));
        box.addView(t);
        box.addView(UI.centered(UI.body(a, "Versão " + cfg.latestVersionName + (cfg.apkSize > 0 ? " · " + Models.size(cfg.apkSize) : "")
                + " — você está na " + Hub.versionName())));
        if (cfg.changelog != null && !cfg.changelog.isEmpty()) {
            LinearLayout log = UI.card(a);
            log.setLayoutParams(UI.margins(UI.lp(UI.MATCH, UI.WRAP), a, 0, 18, 0, 0));
            log.addView(UI.text(a, "Novidades", 15, Theme.text, true));
            log.addView(UI.ellipsize(UI.body(a, cfg.changelog), 6));
            box.addView(log);
        }
        box.addView(UI.space(a, 18));
        final ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Theme.highlight()));
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Theme.stroke));
        bar.setVisibility(View.INVISIBLE);
        box.addView(bar, UI.lp(UI.MATCH, UI.dp(a, 8)));
        final TextView status = UI.centered(UI.caption(a, cfg.forceUpdate ? "Atualize para continuar usando o app." : ""));
        status.setPadding(0, UI.dp(a, 8), 0, UI.dp(a, 10));
        box.addView(status);
        final LinearLayout btn = UI.button(a, "Atualizar agora", "download", 0, null);
        final TextView btnLabel = (TextView) btn.getChildAt(1);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { start(a, cfg, bar, status, btn, btnLabel); }
        });
        box.addView(btn);
        if (!cfg.forceUpdate && later != null) {
            box.addView(UI.space(a, 8));
            box.addView(UI.button(a, "Depois", null, 3, new View.OnClickListener() {
                @Override public void onClick(View v) { later.later(); }
            }));
        }
        box.addView(UI.vflex(a));
        return UI.scroll(a, box);
    }

    private static void start(final BaseActivity a, AppConfig cfg, final ProgressBar bar, final TextView status,
                              final LinearLayout btn, final TextView btnLabel) {
        if (cfg.apkUrl == null || cfg.apkUrl.trim().isEmpty()) { status.setText("A equipe ainda não enviou o arquivo da atualização."); return; }
        btn.setEnabled(false);
        btn.setAlpha(0.6f);
        btnLabel.setText("Baixando…");
        bar.setVisibility(View.VISIBLE);
        bar.setProgress(0);
        final File dir = new File(a.getCacheDir(), "updates");
        final File apk = new File(dir, "flowlabs-" + cfg.latestVersionCode + ".apk");
        final String url = cfg.apkUrl;
        Async.run(new Async.Job<File>() {
            @Override public File run() throws Exception {
                if (!dir.exists() && !dir.mkdirs()) throw new Exception("Sem espaço no aparelho");
                File[] old = dir.listFiles();
                if (old != null) for (File f : old) if (!f.equals(apk)) //noinspection ResultOfMethodCallIgnored
                    f.delete();
                Files.fetch(url, apk, new Files.Progress() {
                    @Override public void on(final long done, final long total) {
                        Async.main(new Runnable() {
                            @Override public void run() {
                                if (total > 0) {
                                    bar.setProgress((int) (done * 1000 / total));
                                    status.setText(Models.size(done) + " de " + Models.size(total));
                                } else status.setText(Models.size(done) + " baixados");
                            }
                        });
                    }
                });
                return apk;
            }
            @Override public void ok(File f) {
                bar.setProgress(1000);
                status.setText("Download concluído. Toque em \"Instalar\" na próxima tela.");
                btn.setEnabled(true);
                btn.setAlpha(1f);
                btnLabel.setText("Instalar atualização");
                btn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { install(a, apk, status); }
                });
                install(a, f, status);
            }
            @Override public void err(Exception e) {
                btn.setEnabled(true);
                btn.setAlpha(1f);
                btnLabel.setText("Tentar de novo");
                status.setText(Async.msg(e));
            }
        });
    }

    /** Abre o instalador. No Android 8+ pede a permissão de "instalar apps desconhecidos" se faltar. */
    public static void install(BaseActivity a, File apk, TextView status) {
        if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
            status.setText("Permita instalar atualizações da FlowLabs e volte para o app.");
            try {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName())));
            } catch (Exception e) { UI.toast(a, "Abra as configurações e permita instalar apps desconhecidos"); }
            return;
        }
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(ApkProvider.uriFor(a, apk), "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        try { a.startActivity(i); }
        catch (Exception e) { status.setText("Não foi possível abrir o instalador: " + Async.msg(e)); }
    }
}
