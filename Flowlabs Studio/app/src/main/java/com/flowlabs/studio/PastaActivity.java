package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/** Escolher uma pasta do celular para abrir como projeto (igual ao AIDE). */
public class PastaActivity extends Activity {

    File atual;
    LinearLayout lista, atalhos;
    TextView caminho;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        File ini = Environment.getExternalStorageDirectory();
        File aide = new File(ini, "AppProjects");
        atual = aide.isDirectory() ? aide : ini;
        if (b != null && b.getString("atual") != null) atual = new File(b.getString("atual"));

        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout topo = Ui.barraTopo(this, "Abrir pasta", "Projeto do AIDE, FlowLabs ou qualquer pasta", true);
        col.addView(topo);

        atalhos = new LinearLayout(this);
        atalhos.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 8));
        atalho("Armazenamento", ini);
        atalho("AppProjects (AIDE)", aide);
        atalho("Download", new File(ini, "Download"));
        atalho("Documents", new File(ini, "Documents"));
        atalho("FlowLabs", Arq.raiz(this));
        col.addView(Ui.rolagemH(this, atalhos));

        caminho = Ui.texto(this, "", 12, Ui.TEXTO_2);
        caminho.setPadding(Ui.dp(this, 18), Ui.dp(this, 4), Ui.dp(this, 18), Ui.dp(this, 8));
        caminho.setSingleLine(true);
        caminho.setEllipsize(TextUtils.TruncateAt.START);
        col.addView(caminho);

        ScrollView sv = new ScrollView(this);
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 120));
        sv.addView(lista);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));

        TextView abrir = Ui.botao(this, "Abrir esta pasta", new View.OnClickListener() {
            public void onClick(View v) { escolher(atual); }
        });
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        fl.setMargins(Ui.dp(this, 18), 0, Ui.dp(this, 18), Ui.dp(this, 22));
        raiz.addView(abrir, fl);
        setContentView(raiz);
        carregar();
    }

    void atalho(String nome, final File f) {
        if (!f.isDirectory()) return;
        TextView t = Ui.chip(this, nome.toUpperCase(), Ui.ROXO);
        t.setTextSize(11);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { atual = f; carregar(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = Ui.dp(this, 8);
        atalhos.addView(t, lp);
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putString("atual", atual.getAbsolutePath());
    }

    static String tipo(File d) {
        if (new File(d, "flow.json").isFile()) return "FLOWLABS";
        if (Projeto.acharManifesto(d) != null) return "ANDROID";
        return null;
    }

    void carregar() {
        caminho.setText(atual.getAbsolutePath());
        lista.removeAllViews();
        LinearLayout g = Ui.painel(this, 22, 4);
        g.setElevation(0);
        if (atual.getParentFile() != null && atual.getParentFile().canRead()) {
            g.addView(linha("voltar", "..", "pasta de cima", null, atual.getParentFile(), false));
        }
        File[] fs = atual.listFiles();
        int n = 0;
        if (fs != null) {
            java.util.Arrays.sort(fs, Arq.POR_NOME);
            for (File f : fs) {
                if (!f.isDirectory() || f.getName().startsWith(".")) continue;
                String t = tipo(f);
                String[] k = f.list();
                g.addView(linha(t != null ? (t.equals("ANDROID") ? "apk" : "app") : "pasta", f.getName(), (k == null ? 0 : k.length) + " itens", t, f, t != null));
                n++;
            }
        }
        lista.addView(g);
        if (n == 0) {
            TextView v = Ui.texto(this, fs == null ? "Sem acesso a esta pasta (permita o armazenamento)." : "Sem subpastas aqui.", 13, Ui.TEXTO_3);
            v.setPadding(Ui.dp(this, 8), Ui.dp(this, 16), 0, 0);
            lista.addView(v);
        }
        String t = tipo(atual);
        if (t != null) Ui.aviso(this, "Esta pasta e um projeto " + t + ": toque em Abrir esta pasta");
    }

    View linha(String ic, String nome, String det, String chip, final File f, final boolean projeto) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12));
        l.setBackground(Ui.toque(this, new android.graphics.drawable.ColorDrawable(0), 18));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(ic, chip == null ? Ui.AMARELO : chip.equals("ANDROID") ? Ui.VERDE : Ui.ROXO));
        l.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        Ui.espaco(l, 16);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView tn = Ui.texto(this, nome, 15, Ui.TEXTO);
        tn.setSingleLine(true);
        tn.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        tx.addView(tn);
        tx.addView(Ui.texto(this, det, 11, Ui.TEXTO_3));
        l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        if (chip != null) l.addView(Ui.chip(this, chip, chip.equals("ANDROID") ? Ui.VERDE : Ui.ROXO));
        l.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (projeto) escolher(f);
                else { atual = f; carregar(); }
            }
        });
        l.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) { atual = f; carregar(); return true; }
        });
        return l;
    }

    void escolher(File f) {
        Recentes.adicionar(this, f);
        Intent i = new Intent(this, ProjectActivity.class);
        i.putExtra("pasta", f.getAbsolutePath());
        startActivity(i);
        finish();
    }

    @Override
    public void onBackPressed() {
        File p = atual.getParentFile();
        if (p != null && p.canRead() && !atual.equals(Environment.getExternalStorageDirectory())) { atual = p; carregar(); }
        else super.onBackPressed();
    }
}
