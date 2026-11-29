package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.InputStream;
import java.util.List;

/**
 * Recebe um zip de outro app ("Abrir com" / "Compartilhar" do Claude, Downloads, WhatsApp...).
 * Projeto FlowLabs: substitui o projeto de mesmo nome (ou cria). Projeto Android: escolhe a pasta.
 * O compilador remove esta activity dos apps gerados.
 */
public class ImportarActivity extends Activity {

    File extraido;
    String nomeZip;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout raiz = Ui.janela(this);
        LinearLayout c = Ui.painel(this, 24, 22);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(Ui.titulo(this, "Importando zip...", 18));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        fl.setMargins(Ui.dp(this, 24), 0, Ui.dp(this, 24), 0);
        raiz.addView(c, fl);
        setContentView(raiz);

        Uri u = getIntent().getData();
        if (u == null && Intent.ACTION_SEND.equals(getIntent().getAction())) u = (Uri) getIntent().getParcelableExtra(Intent.EXTRA_STREAM);
        if (u == null) { Ui.aviso(this, "Nenhum arquivo recebido"); finish(); return; }
        try {
            nomeZip = Importador.nomeDoUri(this, u);
            InputStream in = getContentResolver().openInputStream(u);
            extraido = Importador.extrair(this, in, false);
        } catch (Throwable t) {
            recusar(t.getMessage());
            return;
        }
        decidir();
    }

    void recusar(String msg) {
        Ui.Folha f = new Ui.Folha(this, "Zip recusado");
        TextView t = Ui.texto(this, msg, 14, Ui.TEXTO_2);
        t.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 14));
        f.view(t);
        f.dialogo.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface d) { finish(); }
        });
        f.mostrar();
    }

    void decidir() {
        final boolean flow = new File(extraido, "flow.json").isFile();
        final Ui.Folha f = new Ui.Folha(this, flow ? "Projeto FlowLabs recebido" : "Projeto recebido");
        final File novo = Importador.destinoPara(this, extraido, nomeZip);
        String nomeProj = flow ? Projeto.abrir(extraido).nome : extraido.getName().startsWith(".importando") ? nomeZip : extraido.getName();
        // pastas com o mesmo nome (projetos do Studio ou pastas abertas, ex.: AIDE)
        List<File> rec = Recentes.lista(this);
        boolean algum = false;
        if (novo.exists()) {
            algum = true;
            f.item("recarregar", "Atualizar \"" + novo.getName() + "\"", "Substitui a pasta inteira (backup em /FlowLabs/zips/backup)", new Runnable() {
                public void run() { aplicar(novo); }
            });
        }
        for (final File r : rec) {
            if (!r.getName().equalsIgnoreCase(nomeProj) && !r.getName().equalsIgnoreCase(nomeZip) && !r.getName().equalsIgnoreCase(novo.getName())) continue;
            algum = true;
            f.item("recarregar", "Atualizar " + r.getName(), r.getAbsolutePath() + " (com backup)", new Runnable() {
                public void run() { aplicar(r); }
            });
        }
        final File livre = novo.exists() ? Arq.livre(Arq.projetos(this), novo.getName()) : novo;
        f.item("mais", "Importar como projeto novo", livre.getAbsolutePath(), new Runnable() {
            public void run() { aplicar(livre); }
        });
        f.item("pasta", "Escolher outra pasta para substituir", "Pastas abertas recentemente", new Runnable() {
            public void run() { escolherRecente(); }
        });
        if (!algum) f.separador();
        f.dialogo.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
            public void onCancel(android.content.DialogInterface d) { Importador.limpar(ImportarActivity.this); finish(); }
        });
        f.mostrar();
    }

    void escolherRecente() {
        Ui.Folha f = new Ui.Folha(this, "Substituir qual pasta?");
        for (final File r : Recentes.lista(this)) f.item("pasta", r.getName(), r.getAbsolutePath(), new Runnable() {
            public void run() { aplicar(r); }
        });
        for (final Projeto p : Projeto.todos(this)) f.item("app", p.nome, p.pasta.getAbsolutePath(), new Runnable() {
            public void run() { aplicar(p.pasta); }
        });
        f.mostrar();
    }

    void aplicar(final File destino) {
        Runnable fazer = new Runnable() {
            public void run() {
                try {
                    Projeto p = Importador.substituir(ImportarActivity.this, extraido, destino);
                    Recentes.adicionar(ImportarActivity.this, destino);
                    Ui.aviso(ImportarActivity.this, "Importado: " + p.nome);
                    Intent i = new Intent(ImportarActivity.this, ProjectActivity.class);
                    i.putExtra("pasta", destino.getAbsolutePath());
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Throwable t) {
                    Ui.aviso(ImportarActivity.this, "Erro: " + t.getMessage());
                }
                finish();
            }
        };
        if (destino.exists()) Ui.confirmar(this, "Substituir " + destino.getName() + "?", "A pasta inteira sera trocada pelo conteudo do zip. Um backup vai para /FlowLabs/zips/backup.", "Substituir", fazer);
        else fazer.run();
    }
}
