package com.flowlabs.studio;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Compilar APK no celular, depois Instalar (PackageInstaller) ou Compartilhar. */
public class BuildActivity extends Activity {

    static final String ACAO_INSTALAR = "com.flowlabs.studio.INSTALAR_RESULTADO";

    Projeto p;
    TextView log, estado;
    ProgressBar progresso;
    LinearLayout botoes;
    ScrollView rolagem;
    File apk;
    Handler h = new Handler();
    boolean rodando;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (ACAO_INSTALAR.equals(getIntent().getAction())) { resultadoInstalacao(getIntent()); finish(); return; }
        p = Projeto.abrir(new File(getIntent().getStringExtra("pasta")));
        if (p == null) { finish(); return; }
        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Ui.barraTopo(this, "Compilar APK", p.nome + " · " + p.pacote, true));

        LinearLayout card = Ui.painel(this, 24, 18);
        LinearLayout.LayoutParams lc = new LinearLayout.LayoutParams(-1, 0, 1);
        lc.setMargins(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 12));
        estado = Ui.titulo(this, "Preparando...", 18);
        card.addView(estado);
        Ui.espaco(card, 10);
        progresso = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progresso.setIndeterminate(true);
        card.addView(progresso, new LinearLayout.LayoutParams(-1, Ui.dp(this, 6)));
        Ui.espaco(card, 12);
        rolagem = new ScrollView(this);
        log = Ui.texto(this, "", 12, Ui.TEXTO_2);
        log.setTypeface(android.graphics.Typeface.MONOSPACE);
        log.setTextIsSelectable(true);
        rolagem.addView(log);
        card.addView(rolagem, new LinearLayout.LayoutParams(-1, 0, 1));
        col.addView(card, lc);

        botoes = new LinearLayout(this);
        botoes.setOrientation(LinearLayout.VERTICAL);
        botoes.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 22));
        col.addView(botoes);
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);
        compilar();
    }

    void escrever(final String s) {
        h.post(new Runnable() {
            public void run() {
                log.append(s + "\n");
                rolagem.post(new Runnable() {
                    public void run() { rolagem.fullScroll(View.FOCUS_DOWN); }
                });
            }
        });
    }

    void compilar() {
        if (rodando) return;
        rodando = true;
        botoes.removeAllViews();
        log.setText("");
        estado.setText("Compilando...");
        progresso.setVisibility(View.VISIBLE);
        final File casca = new File(getApplicationInfo().sourceDir);
        apk = new File(Arq.apks(this), Arq.nomeSeguro(p.nome).replace(' ', '_') + "-" + p.versao + ".apk");
        new Thread(new Runnable() {
            public void run() {
                long t0 = System.currentTimeMillis();
                String erro = null;
                try {
                    Projeto atual = Projeto.abrir(p.pasta);
                    if (atual != null) p = atual;
                    Reempacotador.gerar(casca, p.pasta, p, apk, Arq.assinatura(BuildActivity.this), new Reempacotador.Log() {
                        public void log(String s) { escrever("• " + s); }
                    });
                } catch (Throwable t) {
                    erro = t.getMessage() == null ? t.toString() : t.getMessage();
                    escrever("ERRO: " + erro);
                }
                final String e = erro;
                final long ms = System.currentTimeMillis() - t0;
                h.post(new Runnable() {
                    public void run() { terminou(e, ms); }
                });
            }
        }).start();
    }

    boolean visivel = true;

    @Override
    protected void onResume() { super.onResume(); visivel = true; }

    @Override
    protected void onPause() { visivel = false; super.onPause(); }

    void terminou(String erro, long ms) {
        rodando = false;
        progresso.setVisibility(View.GONE);
        botoes.removeAllViews();
        if (!visivel && erro != null && Notificacoes.ligado(this, "notifErro"))
            Notificacoes.mostrar(this, 2, "Erro ao compilar", erro, new Intent(getIntent()).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
        if (!visivel && erro == null && Notificacoes.ligado(this, "notifApk"))
            Notificacoes.mostrar(this, 1, "APK pronto", (apk != null ? apk.getName() : "app") + " · toque para instalar", new Intent(getIntent()).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
        if (erro != null) {
            estado.setText("Falhou");
            estado.setTextColor(Ui.VERMELHO);
            botoes.addView(Ui.botao(this, "Tentar de novo", new View.OnClickListener() {
                public void onClick(View v) { estado.setTextColor(Ui.TEXTO); compilar(); }
            }));
            return;
        }
        estado.setText("Pronto em " + (ms / 100) / 10f + " s");
        estado.setTextColor(Ui.VERDE);
        escrever("\nSalvo em " + apk.getAbsolutePath());
        botoes.addView(Ui.botao(this, "Instalar", new View.OnClickListener() {
            public void onClick(View v) { instalar(); }
        }));
        Ui.espaco(botoes, 10);
        LinearLayout l = new LinearLayout(this);
        l.addView(Ui.botaoVidro(this, "Compartilhar", new View.OnClickListener() {
            public void onClick(View v) { ProjectActivity.compartilharArquivo(BuildActivity.this, apk); }
        }), new LinearLayout.LayoutParams(0, -2, 1));
        Ui.espaco(l, 10);
        l.addView(Ui.botaoVidro(this, "Compilar de novo", new View.OnClickListener() {
            public void onClick(View v) { compilar(); }
        }), new LinearLayout.LayoutParams(0, -2, 1));
        botoes.addView(l);
        Ui.entrar(botoes, 0);
    }

    void instalar() {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            Ui.aviso(this, "Permita que o FlowLabs Studio instale apps e volte aqui.");
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            } catch (Throwable t) { }
            return;
        }
        escrever("Instalando...");
        try {
            PackageInstaller pi = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            sp.setSize(apk.length());
            int id = pi.createSession(sp);
            PackageInstaller.Session s = pi.openSession(id);
            OutputStream out = s.openWrite("app.apk", 0, apk.length());
            InputStream in = new FileInputStream(apk);
            Arq.copiar(in, out);
            s.fsync(out);
            in.close();
            out.close();
            Intent i = new Intent(this, BuildActivity.class);
            i.setAction(ACAO_INSTALAR);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 31) flags |= 0x02000000; // FLAG_MUTABLE
            PendingIntent pend = PendingIntent.getActivity(this, id, i, flags);
            s.commit(pend.getIntentSender());
            s.close();
        } catch (Throwable t) {
            escrever("Erro ao instalar: " + t.getMessage());
            Ui.aviso(this, "Erro: " + t.getMessage());
        }
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (ACAO_INSTALAR.equals(i.getAction())) resultadoInstalacao(i);
    }

    void resultadoInstalacao(Intent i) {
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999);
        String msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent conf = (Intent) i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (conf != null) {
                conf.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { startActivity(conf); } catch (Throwable t) { Ui.aviso(this, "Erro: " + t.getMessage()); }
            }
        } else if (st == PackageInstaller.STATUS_SUCCESS) {
            Ui.aviso(this, "Instalado!");
            if (log != null) escrever("Instalado com sucesso.");
        } else {
            String dica = "";
            if (st == PackageInstaller.STATUS_FAILURE_CONFLICT || st == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE)
                dica = " — ja existe um app com este pacote assinado com outra chave (desinstale o antigo) ou o codigo da versao e menor.";
            String t = "Instalacao falhou (" + st + "): " + msg + dica;
            Ui.aviso(this, t);
            if (log != null) escrever(t);
        }
    }

    @Override
    public void onBackPressed() {
        if (rodando) { Ui.aviso(this, "Aguarde terminar..."); return; }
        super.onBackPressed();
    }
}
