package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;

/**
 * Importa QUALQUER zip como projeto: FlowLabs (flow.json), Android/AIDE ou pasta comum.
 * Chega de outros apps ("Abrir com" / "Compartilhar" do Claude, Downloads...) ou do proprio Studio.
 * O compilador remove esta activity dos apps gerados.
 */
public class ImportarActivity extends Activity {

    File extraido;
    String nomeZip, tipo;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout raiz = Ui.janela(this);
        LinearLayout c = Ui.painel(this, 24, 22);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(new Logo(this, Ui.TEXTO), new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        Ui.espaco(c, 12);
        c.addView(Ui.titulo(this, "Lendo o zip...", 17));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        fl.setMargins(Ui.dp(this, 24), 0, Ui.dp(this, 24), 0);
        raiz.addView(c, fl);
        setContentView(raiz);

        try {
            InputStream in;
            String arq = getIntent().getStringExtra("arquivo");
            if (arq != null) {
                File z = new File(arq);
                nomeZip = z.getName().replaceAll("(?i)\\.zip$", "");
                in = new FileInputStream(z);
            } else {
                Uri u = getIntent().getData();
                if (u == null && Intent.ACTION_SEND.equals(getIntent().getAction())) u = (Uri) getIntent().getParcelableExtra(Intent.EXTRA_STREAM);
                if (u == null) { Ui.aviso(this, "Nenhum arquivo recebido"); finish(); return; }
                nomeZip = Importador.nomeDoUri(this, u);
                in = getContentResolver().openInputStream(u);
            }
            extraido = Importador.extrair(this, in, false);
            tipo = Importador.tipo(extraido);
        } catch (Throwable t) {
            recusar(t.getMessage() == null ? t.toString() : t.getMessage());
            return;
        }
        decidir();
    }

    void recusar(String msg) {
        Ui.Folha f = new Ui.Folha(this, "Nao consegui abrir o zip");
        TextView t = Ui.texto(this, msg + "\n\nO arquivo pode estar corrompido ou nao ser um zip.", 14, Ui.TEXTO_2);
        t.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 14));
        f.view(t);
        f.dialogo.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface d) { finish(); }
        });
        f.mostrar();
    }

    String nomeSugerido() {
        if ("flow".equals(tipo)) { Projeto p = Projeto.abrir(extraido); if (p != null) return p.nome; }
        if (!extraido.getName().startsWith(".importando")) return extraido.getName();
        return nomeZip;
    }

    void decidir() {
        String rot = "flow".equals(tipo) ? "Projeto FlowLabs" : "android".equals(tipo) ? "Projeto Android (AIDE)" : "Pasta / projeto comum";
        final Ui.Folha f = new Ui.Folha(this, rot + ": " + nomeSugerido());
        final String nome = nomeSugerido();
        final File emProjetos = new File(Arq.projetos(this), Arq.nomeSeguro(nome));
        final File aide = new File(Environment.getExternalStorageDirectory(), "AppProjects");
        final File emAide = new File(aide, Arq.nomeSeguro(nome));
        // atualizar uma pasta que ja existe com o mesmo nome
        if (emProjetos.exists()) f.item("recarregar", "Atualizar \"" + emProjetos.getName() + "\"", "Substitui a pasta em FlowLabs (com backup)", new Runnable() {
            public void run() { aplicar(emProjetos); }
        });
        if (emAide.exists() && !emAide.equals(emProjetos)) f.item("recarregar", "Atualizar \"" + emAide.getName() + "\" no AppProjects", "Substitui a pasta do AIDE (com backup)", new Runnable() {
            public void run() { aplicar(emAide); }
        });
        List<File> rec = Recentes.lista(this);
        for (final File r : rec) {
            if (r.equals(emProjetos) || r.equals(emAide)) continue;
            if (!r.getName().equalsIgnoreCase(nome) && !r.getName().equalsIgnoreCase(nomeZip)) continue;
            f.item("recarregar", "Atualizar " + r.getName(), r.getAbsolutePath() + " (com backup)", new Runnable() {
                public void run() { aplicar(r); }
            });
        }
        f.item("mais", "Novo projeto no FlowLabs", "Escolher o nome", new Runnable() {
            public void run() { pedirNome(Arq.projetos(ImportarActivity.this), nome); }
        });
        f.item("apk", "Novo projeto no AppProjects (AIDE)", "Para abrir tambem no AIDE", new Runnable() {
            public void run() { aide.mkdirs(); pedirNome(aide, nome); }
        });
        f.item("pasta", "Substituir outra pasta...", "Escolher entre projetos e pastas abertas", new Runnable() {
            public void run() { escolherOutra(); }
        });
        f.dialogo.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
            public void onCancel(android.content.DialogInterface d) { Importador.limpar(ImportarActivity.this); finish(); }
        });
        f.mostrar();
    }

    void pedirNome(final File base, String sugerido) {
        Ui.pedirTexto(this, "Nome do projeto", "Nome", sugerido, new Ui.Texto() {
            public void ok(String s) {
                File d = new File(base, Arq.nomeSeguro(s));
                if (d.exists()) d = Arq.livre(base, Arq.nomeSeguro(s));
                aplicar(d);
            }
        });
    }

    void escolherOutra() {
        Ui.Folha f = new Ui.Folha(this, "Substituir qual pasta?");
        for (final File r : Recentes.lista(this)) f.item("pasta", r.getName(), r.getAbsolutePath(), new Runnable() {
            public void run() { aplicar(r); }
        });
        for (final Projeto p : Projeto.todos(this)) f.item("app", p.nome, p.pasta.getAbsolutePath(), new Runnable() {
            public void run() { aplicar(p.pasta); }
        });
        f.dialogo.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
            public void onCancel(android.content.DialogInterface d) { decidir(); }
        });
        f.mostrar();
    }

    void aplicar(final File destino) {
        Runnable fazer = new Runnable() {
            public void run() {
                try {
                    Projeto p = Importador.substituir(ImportarActivity.this, extraido, destino);
                    if (p.flow && !Arq.dentro(Arq.projetos(ImportarActivity.this), destino)) Recentes.adicionar(ImportarActivity.this, destino);
                    if (!p.flow) Recentes.adicionar(ImportarActivity.this, destino);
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
