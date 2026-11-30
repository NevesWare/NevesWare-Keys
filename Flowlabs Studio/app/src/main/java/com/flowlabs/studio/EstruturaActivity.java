package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;

/**
 * Mapa do projeto (como a visao "Android" do Android Studio): todas as telas,
 * com o layout XML e o codigo Java de cada uma, para onde cada tela vai,
 * os outros layouts, as classes, os recursos e os arquivos de configuracao.
 */
public class EstruturaActivity extends Activity {

    Projeto p;
    JSONObject e;
    LinearLayout lista;
    String busca = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = Projeto.abrirQualquer(new File(getIntent().getStringExtra("pasta")));
        if (p == null) { finish(); return; }
        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout topo = Ui.barraTopo(this, "Mapa do projeto", p.nome, true);
        topo.addView(Ui.icone(this, "recarregar", 42, new View.OnClickListener() {
            public void onClick(View v) { carregar(); Ui.aviso(EstruturaActivity.this, "Mapa atualizado"); }
        }));
        col.addView(topo);
        LinearLayout lb = new LinearLayout(this);
        lb.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 6));
        EditText campo = Ui.campo(this, "Buscar tela, layout ou classe...", "");
        campo.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable x) { busca = x.toString().trim().toLowerCase(); desenhar(); }
        });
        lb.addView(campo, new LinearLayout.LayoutParams(-1, -2));
        col.addView(lb);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 60));
        sv.addView(lista);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);
        carregar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (e != null) carregar();
    }

    void carregar() {
        e = Estrutura.analisar(p);
        desenhar();
    }

    boolean passa(String... textos) {
        if (busca.length() == 0) return true;
        for (String t : textos) if (t != null && t.toLowerCase().contains(busca)) return true;
        return false;
    }

    void desenhar() {
        lista.removeAllViews();
        String tipo = e.optString("tipo");
        if (tipo.equals("android")) android();
        else if (tipo.equals("app") || tipo.equals("jogo")) flow();
        else if (tipo.equals("erro")) lista.addView(Ui.texto(this, "Nao consegui ler o projeto: " + e.optString("erro"), 13, Ui.VERMELHO));
        else pasta();
    }

    // ---------- Android ----------

    void android() {
        JSONArray telas = e.optJSONArray("telas");
        resumo(new String[]{"" + telas.length(), "telas"}, new String[]{"" + e.optJSONArray("layouts").length(), "layouts"}, new String[]{"" + e.optJSONArray("classes").length(), "classes"});
        secao("TELAS (ACTIVITIES)");
        if (telas.length() == 0) vazio("Nenhuma <activity> no AndroidManifest.xml");
        for (int i = 0; i < telas.length(); i++) {
            final JSONObject t = telas.optJSONObject(i);
            final JSONArray ls = t.optJSONArray("layouts"), abre = t.optJSONArray("abre");
            if (!passa(t.optString("nome"), t.optString("rotulo"), juntar(ls), juntar(abre))) continue;
            String det = (ls.length() > 0 ? "layout: " + nomes(ls) : "sem layout XML encontrado") + (t.optString("arquivo").length() > 0 ? " · " + new File(t.optString("arquivo")).getName() : " · classe nao encontrada");
            String linha2 = abre.length() > 0 ? "abre → " + juntar(abre) : null;
            cartao(t.optBoolean("inicial") ? "play" : "tela", t.optString("nome") + (t.has("rotulo") ? "  ·  " + t.optString("rotulo") : ""), det, linha2,
                    t.optBoolean("inicial") ? "INICIAL" : null, new Runnable() {
                        public void run() { menuTela(t); }
                    });
        }
        JSONArray layouts = e.optJSONArray("layouts");
        secao("TODOS OS LAYOUTS (res/layout)");
        for (int i = 0; i < layouts.length(); i++) {
            final JSONObject l = layouts.optJSONObject(i);
            JSONArray u = l.optJSONArray("usadoPor");
            if (!passa(l.optString("nome"), juntar(u))) continue;
            int nv = l.optJSONArray("variantes").length();
            cartao("designer", l.optString("nome") + ".xml", u.length() > 0 ? "usado por " + juntar(u) : "nao usado no codigo", nv > 1 ? nv + " versoes (layout-land, etc.)" : null, null, new Runnable() {
                public void run() { menuLayout(l); }
            });
        }
        JSONArray classes = e.optJSONArray("classes");
        secao("CLASSES JAVA / KOTLIN");
        for (int i = 0; i < classes.length(); i++) {
            final JSONObject c = classes.optJSONObject(i);
            if (!passa(c.optString("nome"), c.optString("tipo"), c.optString("estende"))) continue;
            String tp = c.optString("tipo");
            cartao("codigo", c.optString("nome"), (c.has("estende") ? "estende " + c.optString("estende") : "classe") + (c.optJSONArray("layouts").length() > 0 ? " · layout " + nomes(c.optJSONArray("layouts")) : ""), null,
                    tp.equals("classe") ? null : tp.toUpperCase(), new Runnable() {
                        public void run() { editar(c.optString("arquivo"), 0); }
                    });
        }
        JSONObject rec = e.optJSONObject("recursos");
        secao("RECURSOS (res)");
        JSONArray val = rec.optJSONArray("valores");
        for (int i = 0; i < val.length(); i++) {
            final JSONObject v = val.optJSONObject(i);
            if (!passa(v.optString("arquivo"))) continue;
            StringBuilder s = new StringBuilder();
            if (v.optInt("strings") > 0) s.append(v.optInt("strings")).append(" textos  ");
            if (v.optInt("cores") > 0) s.append(v.optInt("cores")).append(" cores  ");
            if (v.optInt("estilos") > 0) s.append(v.optInt("estilos")).append(" estilos  ");
            if (v.optInt("dimensoes") > 0) s.append(v.optInt("dimensoes")).append(" medidas");
            cartao("json", rel(v.optString("arquivo")), s.toString().trim(), null, null, new Runnable() {
                public void run() { editar(v.optString("arquivo"), 0); }
            });
        }
        JSONArray menus = rec.optJSONArray("menus");
        for (int i = 0; i < menus.length(); i++) {
            final String m = menus.optString(i);
            if (!passa(m)) continue;
            cartao("menu", rel(m), "menu", null, null, new Runnable() {
                public void run() { editar(m, 0); }
            });
        }
        cartao("imagem", "Imagens", rec.optInt("drawables") + " em drawable · " + rec.optInt("mipmaps") + " em mipmap (icones)", null, null, new Runnable() {
            public void run() { abrirPasta(rec_pasta()); }
        });
        secao("CONFIGURACAO");
        JSONArray conf = e.optJSONArray("config");
        for (int i = 0; i < conf.length(); i++) {
            final String c = conf.optString(i);
            cartao("config", new File(c).getName(), c, null, null, new Runnable() {
                public void run() { editar(c, 0); }
            });
        }
    }

    String rec_pasta() { return e.optJSONObject("recursos").optString("pasta"); }

    void menuTela(final JSONObject t) {
        Ui.Folha f = new Ui.Folha(this, t.optString("nome"));
        final JSONArray ls = t.optJSONArray("layouts");
        for (int i = 0; i < ls.length(); i++) {
            final String l = ls.optString(i);
            f.item("designer", "Abrir a tela (" + new File(l).getName() + ")", "Design | Dividir | Codigo", new Runnable() {
                public void run() { visual("designer", l); }
            });
        }
        if (t.optString("arquivo").length() > 0) f.item("codigo", "Abrir o codigo (" + new File(t.optString("arquivo")).getName() + ")", t.optString("classe"), new Runnable() {
            public void run() { editar(t.optString("arquivo"), linhaDe(t.optString("arquivo"), "setContentView")); }
        });
        final JSONArray abre = t.optJSONArray("abre");
        for (int i = 0; i < abre.length(); i++) {
            final String destino = abre.optString(i);
            f.item("frente", "Ir para " + destino, "esta tela abre " + destino, new Runnable() {
                public void run() { JSONObject d = acharTela(destino); if (d != null) menuTela(d); }
            });
        }
        f.item("config", "Ver no AndroidManifest.xml", new Runnable() {
            public void run() { editar(e.optString("manifesto"), linhaDe(e.optString("manifesto"), t.optString("nome"))); }
        });
        f.mostrar();
    }

    JSONObject acharTela(String nome) {
        JSONArray t = e.optJSONArray("telas");
        for (int i = 0; i < t.length(); i++) if (t.optJSONObject(i).optString("nome").equals(nome)) return t.optJSONObject(i);
        return null;
    }

    void menuLayout(final JSONObject l) {
        Ui.Folha f = new Ui.Folha(this, l.optString("nome") + ".xml");
        JSONArray v = l.optJSONArray("variantes");
        for (int i = 0; i < v.length(); i++) {
            final String a = v.optString(i);
            f.item("designer", "Abrir no Designer", new File(a).getParentFile().getName() + "/" + new File(a).getName(), new Runnable() {
                public void run() { visual("designer", a); }
            });
        }
        f.item("codigo", "Abrir como XML", new Runnable() {
            public void run() { editar(l.optString("arquivo"), 0); }
        });
        JSONArray u = l.optJSONArray("usadoPor");
        JSONArray cl = e.optJSONArray("classes");
        for (int i = 0; i < u.length(); i++) {
            String n = u.optString(i);
            for (int k = 0; k < cl.length(); k++) {
                final JSONObject c = cl.optJSONObject(k);
                if (!c.optString("nome").equals(n)) continue;
                f.item("codigo", "Codigo que usa: " + n, c.optString("arquivo"), new Runnable() {
                    public void run() { editar(c.optString("arquivo"), linhaDe(c.optString("arquivo"), l.optString("nome"))); }
                });
            }
        }
        f.mostrar();
    }

    // ---------- FlowLabs ----------

    void flow() {
        JSONArray telas = e.optJSONArray("telas"), cenas = e.optJSONArray("cenas");
        resumo(new String[]{"" + telas.length(), "telas"}, new String[]{"" + cenas.length(), "cenas"}, new String[]{"" + e.optJSONArray("scripts").length(), "scripts"});
        secao("TELAS (telas/*.xml)");
        if (telas.length() == 0) vazio("Nenhuma tela no flow.json (\"telas\")");
        for (int i = 0; i < telas.length(); i++) {
            final JSONObject t = telas.optJSONObject(i);
            JSONArray ev = t.optJSONArray("eventos"), vai = t.optJSONArray("vaiPara");
            if (!passa(t.optString("nome"), t.optString("arquivo"), juntar(ev), juntar(t.optJSONArray("ids")))) continue;
            String det = !t.optBoolean("existe") ? "ARQUIVO NAO EXISTE: " + t.optString("arquivo") : t.optInt("componentes") + " componentes · " + (ev == null ? 0 : ev.length()) + " com codigo no js/app.js";
            String l2 = vai != null && vai.length() > 0 ? "vai para → " + juntar(vai) : null;
            cartao(t.optBoolean("inicial") ? "play" : "tela", t.optString("nome"), det, l2, t.optBoolean("inicial") ? "INICIAL" : null, new Runnable() {
                public void run() { menuTelaFlow(t); }
            });
        }
        if (cenas.length() > 0) secao("CENAS DO JOGO");
        for (int i = 0; i < cenas.length(); i++) {
            final JSONObject c = cenas.optJSONObject(i);
            if (!passa(c.optString("arquivo"), c.optString("nome"))) continue;
            cartao(c.optString("dimensao").equals("3d") ? "cubo" : "cena", c.optString("nome", c.optString("arquivo")), c.optInt("objetos") + " objetos · " + c.optString("dimensao").toUpperCase()
                    + (c.optJSONArray("scripts") != null && c.optJSONArray("scripts").length() > 0 ? " · scripts: " + nomes(c.optJSONArray("scripts")) : ""), null, c.optBoolean("inicial") ? "INICIAL" : null, new Runnable() {
                public void run() { visual("cena", c.optString("arquivo")); }
            });
        }
        listaArquivos("SCRIPTS (scripts/*.js)", e.optJSONArray("scripts"), "codigo");
        listaArquivos("CODIGO E CONFIGURACAO", e.optJSONArray("codigo"), "arquivo");
        JSONObject as = e.optJSONObject("assets");
        secao("ASSETS");
        cartao("imagem", "Imagens e sons", as.optInt("imagens") + " imagens · " + as.optInt("sons") + " sons", null, null, null);
        JSONArray mod = as.optJSONArray("modelos");
        for (int i = 0; i < mod.length(); i++) cartao("cubo", new File(mod.optString(i)).getName(), mod.optString(i), null, "3D", null);
    }

    void menuTelaFlow(final JSONObject t) {
        Ui.Folha f = new Ui.Folha(this, "Tela " + t.optString("nome"));
        f.item("designer", "Abrir no Designer", t.optString("arquivo"), new Runnable() {
            public void run() { visual("designer", t.optString("arquivo")); }
        });
        f.item("codigo", "Abrir o XML", new Runnable() {
            public void run() { editar(t.optString("arquivo"), 0); }
        });
        JSONArray ev = t.optJSONArray("eventos");
        if (ev != null) for (int i = 0; i < ev.length(); i++) {
            final String id = ev.optString(i).replaceAll(" \\(.*$", "");
            f.item("codigo", "Codigo de " + ev.optString(i), "js/app.js", new Runnable() {
                public void run() { editar("js/app.js", linhaDe("js/app.js", ":" + id)); }
            });
        }
        JSONArray vai = t.optJSONArray("vaiPara");
        if (vai != null) for (int i = 0; i < vai.length(); i++) {
            final String d = vai.optString(i);
            f.item("frente", "Ir para a tela " + d, new Runnable() {
                public void run() {
                    JSONArray ts = e.optJSONArray("telas");
                    for (int k = 0; k < ts.length(); k++) if (ts.optJSONObject(k).optString("nome").equals(d)) menuTelaFlow(ts.optJSONObject(k));
                }
            });
        }
        f.mostrar();
    }

    // ---------- pasta comum ----------

    void pasta() {
        JSONArray g = e.optJSONArray("grupos");
        if (g == null || g.length() == 0) vazio("Nenhum arquivo de codigo nesta pasta.");
        if (g != null) for (int i = 0; i < g.length(); i++) listaArquivos(g.optJSONObject(i).optString("nome").toUpperCase(), g.optJSONObject(i).optJSONArray("arquivos"), "codigo");
    }

    // ---------- pecas visuais ----------

    void listaArquivos(String titulo, JSONArray a, String ic) {
        if (a == null || a.length() == 0) return;
        boolean algum = false;
        for (int i = 0; i < a.length(); i++) {
            final String r = a.optString(i);
            if (!passa(r)) continue;
            if (!algum) { secao(titulo); algum = true; }
            cartao(r.endsWith(".xml") && (r.startsWith("telas/") || r.contains("/res/layout")) ? "designer" : ic, new File(r).getName(), r, null, null, new Runnable() {
                public void run() { abrir(r); }
            });
        }
    }

    void resumo(String[]... itens) {
        LinearLayout l = new LinearLayout(this);
        for (int i = 0; i < itens.length; i++) {
            LinearLayout c = Ui.painel(this, 20, 12);
            c.setGravity(Gravity.CENTER);
            c.setElevation(0);
            c.addView(Ui.titulo(this, itens[i][0], 22));
            c.addView(Ui.texto(this, itens[i][1], 11, Ui.TEXTO_2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) lp.leftMargin = Ui.dp(this, 10);
            l.addView(c, lp);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 6);
        lista.addView(l, lp);
        if (e.optString("pacote").length() > 0) {
            TextView pk = Ui.texto(this, "Pacote: " + e.optString("pacote"), 12, Ui.TEXTO_3);
            pk.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), 0, 0);
            lista.addView(pk);
        }
    }

    void secao(String t) {
        TextView s = Ui.texto(this, t, 11, Ui.TEXTO_3);
        s.setLetterSpacing(0.15f);
        s.setPadding(Ui.dp(this, 4), Ui.dp(this, 18), 0, Ui.dp(this, 8));
        lista.addView(s);
    }

    void vazio(String t) {
        TextView v = Ui.texto(this, t, 13, Ui.TEXTO_3);
        v.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 8));
        lista.addView(v);
    }

    void cartao(String ic, String titulo, String det, String det2, String chip, final Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        c.setBackground(Ui.toque(this, Ui.vidro(this, 18), 18));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(ic, Ui.TEXTO));
        c.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        Ui.espaco(c, 14);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.titulo(this, titulo, 15);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(t);
        if (det != null && det.length() > 0) tx.addView(Ui.texto(this, det, 12, Ui.TEXTO_2));
        if (det2 != null) tx.addView(Ui.texto(this, det2, 12, Ui.TEXTO));
        c.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        if (chip != null) c.addView(Ui.chip(this, chip, Ui.TEXTO));
        if (r != null) {
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { r.run(); }
            });
            Ui.pressionar(c);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 8);
        lista.addView(c, lp);
    }

    // ---------- acoes ----------

    String rel(String r) {
        String[] p = r.split("/");
        return p.length >= 2 ? p[p.length - 2] + "/" + p[p.length - 1] : r;
    }

    static String juntar(JSONArray a) {
        if (a == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length(); i++) { if (b.length() > 0) b.append(", "); b.append(a.optString(i)); }
        return b.toString();
    }

    static String nomes(JSONArray a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length(); i++) { if (b.length() > 0) b.append(", "); b.append(new File(a.optString(i)).getName()); }
        return b.toString();
    }

    /** Linha (1...) onde o texto aparece no arquivo, para abrir o editor no lugar certo. */
    int linhaDe(String rel, String procura) {
        String t = Arq.lerTextoOu(new File(p.pasta, rel), "");
        int i = t.indexOf(procura);
        if (i < 0) return 0;
        int n = 1;
        for (int k = 0; k < i; k++) if (t.charAt(k) == '\n') n++;
        return n;
    }

    void abrir(String r) {
        if (r.endsWith(".xml") && (r.startsWith("telas/") || r.contains("res/layout"))) visual("designer", r);
        else if (r.startsWith("cenas/") && r.endsWith(".json")) visual("cena", r);
        else editar(r, 0);
    }

    void editar(String rel, int linha) {
        File f = new File(p.pasta, rel);
        if (!f.isFile()) { Ui.aviso(this, "Nao existe: " + rel); return; }
        Intent i = new Intent(this, EditorActivity.class);
        i.putExtra("arquivo", f.getAbsolutePath());
        i.putExtra("projeto", p.pasta.getAbsolutePath());
        i.putExtra("linha", linha);
        startActivity(i);
    }

    void visual(String ed, String arquivo) {
        Intent i = new Intent(this, VisualActivity.class);
        i.putExtra("pasta", p.pasta.getAbsolutePath());
        i.putExtra("editor", ed);
        i.putExtra("arquivo", arquivo);
        startActivity(i);
    }

    void abrirPasta(String rel) {
        Intent i = new Intent(this, ProjectActivity.class);
        i.putExtra("pasta", p.pasta.getAbsolutePath());
        startActivity(i);
        Ui.aviso(this, "Pasta: " + rel);
    }
}
