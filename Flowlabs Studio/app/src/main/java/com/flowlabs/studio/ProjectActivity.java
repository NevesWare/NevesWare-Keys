package com.flowlabs.studio;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * Tela do projeto (estilo IDE): explorador de arquivos no centro, atalhos para o
 * editor visual e o codigo, barra inferior com Codigo / Zip / Claude / APK / Ajustes.
 * Funciona com projetos FlowLabs (flow.json), projetos Android do AIDE e pastas comuns.
 */
public class ProjectActivity extends Activity {

    static final int PEDIR_ZIP = 21, PEDIR_MIDIA = 22;

    Projeto p;
    File atual;
    LinearLayout lista, trilha;
    TextView titulo, sub;
    Handler h = new Handler();
    long assinatura;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        File pasta = new File(getIntent().getStringExtra("pasta"));
        p = Projeto.abrirQualquer(pasta);
        if (p == null) { Ui.aviso(this, "Pasta nao encontrada"); finish(); return; }
        if (!p.flow) Recentes.adicionar(this, pasta);
        atual = pasta;
        if (b != null && b.getString("atual") != null) {
            File f = new File(b.getString("atual"));
            if (f.isDirectory() && Arq.dentro(pasta, f)) atual = f;
        }
        montar();
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        if (atual != null) b.putString("atual", atual.getAbsolutePath());
    }

    void montar() {
        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        LinearLayout topo = Ui.barraTopo(this, p.nome, p.descricao(), true);
        titulo = (TextView) topo.findViewWithTag("titulo");
        sub = (TextView) topo.findViewWithTag("sub");
        if (p.flow || new File(p.pasta, "index.html").isFile()) {
            ImageView play = Ui.icone(this, "play", 42, new View.OnClickListener() {
                public void onClick(View v) { preview(null); }
            });
            play.setBackground(Ui.toque(this, Ui.gradiente(this, 21, Ui.DESTAQUE, Ui.DESTAQUE_2), 21));
            play.setImageDrawable(new Ui.Icone("play", Ui.TEXTO_BOTAO));
            topo.addView(play);
            Ui.espaco(topo, 8);
        }
        ImageView mapaB = Ui.icone(this, "mapa", 42, new View.OnClickListener() {
            public void onClick(View v) { mapa(); }
        });
        mapaB.setContentDescription("Mapa do projeto");
        topo.addView(mapaB);
        Ui.espaco(topo, 8);
        topo.addView(Ui.icone(this, "menu", 42, new View.OnClickListener() {
            public void onClick(View v) { menu(); }
        }));
        col.addView(topo);

        // atalhos grandes
        LinearLayout atalhos = new LinearLayout(this);
        atalhos.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 6));
        if (p.flow && p.ehJogo()) {
            atalhos.addView(atalho("cena", "Cena", "Objetos e componentes", Ui.ROSA, new Runnable() {
                public void run() { visual("cena", null); }
            }));
            Ui.espaco(atalhos, 12);
            atalhos.addView(atalho("codigo", "Scripts", "scripts/*.js", Ui.AZUL, new Runnable() {
                public void run() { abrirPasta("scripts"); }
            }));
        } else if (p.flow) {
            atalhos.addView(atalho("designer", "Designer", "Design · Dividir · Codigo", Ui.AZUL, new Runnable() {
                public void run() { visual("designer", null); }
            }));
            Ui.espaco(atalhos, 12);
            atalhos.addView(atalho("codigo", "Codigo", "js/app.js", Ui.AMARELO, new Runnable() {
                public void run() { editar(new File(p.pasta, "js/app.js"), 0); }
            }));
        } else if (p.ehAndroid()) {
            atalhos.addView(atalho("designer", "Telas", "Activities, layouts e Java", Ui.VERDE, new Runnable() {
                public void run() { mapa(); }
            }));
            Ui.espaco(atalhos, 12);
            atalhos.addView(atalho("codigo", "Java", "Activities e classes", Ui.AMARELO, new Runnable() {
                public void run() { abrirJava(); }
            }));
        }
        if (atalhos.getChildCount() > 0) col.addView(atalhos);

        LinearLayout linhaTrilha = new LinearLayout(this);
        linhaTrilha.setGravity(Gravity.CENTER_VERTICAL);
        linhaTrilha.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 4));
        trilha = new LinearLayout(this);
        trilha.setGravity(Gravity.CENTER_VERTICAL);
        linhaTrilha.addView(Ui.rolagemH(this, trilha), new LinearLayout.LayoutParams(0, -2, 1));
        linhaTrilha.addView(Ui.icone(this, "mais", 36, new View.OnClickListener() {
            public void onClick(View v) { novoItem(); }
        }));
        col.addView(linhaTrilha);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 110));
        sv.addView(lista);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout barra = Ui.barraInferior(this);
        barra.addView(Ui.ferramenta(this, "codigo", "Codigo", new View.OnClickListener() {
            public void onClick(View v) { abrirCodigoPrincipal(); }
        }));
        barra.addView(Ui.ferramenta(this, "zip", "Zip", new View.OnClickListener() {
            public void onClick(View v) { menuZip(); }
        }));
        barra.addView(Ui.ferramenta(this, "ia", "Claude", new View.OnClickListener() {
            public void onClick(View v) { pedirAoClaude(); }
        }));
        barra.addView(Ui.ferramenta(this, "android", "APK", new View.OnClickListener() {
            public void onClick(View v) { compilar(); }
        }));
        if (p.flow) barra.addView(Ui.ferramenta(this, "ajustes", "Ajustes", new View.OnClickListener() {
            public void onClick(View v) { config(); }
        }));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        fl.setMargins(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 16));
        raiz.addView(barra, fl);
        setContentView(raiz);
    }

    View atalho(String icone, String t, String s, int cor, final Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        c.setBackground(Ui.toque(this, Ui.vidro(this, 22, Ui.alfa(cor, 0x24), Ui.alfa(cor, 0x50)), 22));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(icone, cor));
        c.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26)));
        Ui.espaco(c, 10);
        c.addView(Ui.titulo(this, t, 15));
        TextView st = Ui.texto(this, s, 11, Ui.TEXTO_2);
        st.setSingleLine(true);
        st.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(st);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { r.run(); }
        });
        Ui.pressionar(c);
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        return c;
    }

    void recarregarProjeto() {
        Projeto np = Projeto.abrirQualquer(p.pasta);
        if (np == null) return;
        p = np;
        titulo.setText(p.nome);
        sub.setText(p.descricao());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!p.pasta.isDirectory()) { Ui.aviso(this, "A pasta foi removida."); finish(); return; }
        recarregarProjeto();
        if (!atual.isDirectory()) atual = p.pasta;
        carregar();
        h.postDelayed(vigia, 1500);
    }

    @Override
    protected void onPause() {
        h.removeCallbacks(vigia);
        super.onPause();
    }

    /** Atualiza sozinho quando algo muda (zip extraido por fora, IA, outro app). */
    final Runnable vigia = new Runnable() {
        public void run() {
            if (!p.pasta.isDirectory()) { finish(); return; }
            if (Arq.assinaturaPasta(atual) != assinatura) {
                recarregarProjeto();
                if (!atual.isDirectory()) atual = p.pasta;
                carregar();
            }
            h.postDelayed(this, 1500);
        }
    };

    void carregar() {
        assinatura = Arq.assinaturaPasta(atual);
        trilha.removeAllViews();
        File f = atual;
        ArrayList<File> cam = new ArrayList<File>();
        while (f != null && Arq.dentro(p.pasta, f)) {
            cam.add(0, f);
            if (f.equals(p.pasta)) break;
            f = f.getParentFile();
        }
        for (int i = 0; i < cam.size(); i++) {
            final File x = cam.get(i);
            TextView t = Ui.texto(this, i == 0 ? "raiz" : x.getName(), 13, i == cam.size() - 1 ? Ui.TEXTO : Ui.TEXTO_2);
            t.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
            if (i == cam.size() - 1) t.setBackground(Ui.vidro(this, 16));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { atual = x; carregar(); }
            });
            trilha.addView(t);
            if (i < cam.size() - 1) {
                TextView s = Ui.texto(this, "›", 14, Ui.TEXTO_3);
                s.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
                trilha.addView(s);
            }
        }
        lista.removeAllViews();
        File[] fs = Arq.listar(atual);
        if (fs.length == 0) {
            TextView t = Ui.texto(this, "Pasta vazia", 13, Ui.TEXTO_3);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 30), 0, 0);
            lista.addView(t);
            return;
        }
        LinearLayout grupo = Ui.painel(this, 22, 4);
        grupo.setElevation(0);
        int i = 0;
        for (File x : fs) {
            if (x.getName().equals("build") && x.isDirectory() && !p.flow) continue; // saida de compilacao do AIDE
            if (i > 0) {
                View sep = new View(this);
                sep.setBackgroundColor(Ui.alfa(Ui.TEXTO, 0x10));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1)));
                lp.setMargins(Ui.dp(this, 56), 0, Ui.dp(this, 12), 0);
                grupo.addView(sep, lp);
            }
            grupo.addView(linhaArquivo(x));
            i++;
        }
        lista.addView(grupo);
        Ui.entrar(grupo, 0);
    }

    static final SimpleDateFormat DATA = new SimpleDateFormat("dd/MM HH:mm", Locale.ROOT);

    View linhaArquivo(final File f) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(this, 12), Ui.dp(this, 11), Ui.dp(this, 8), Ui.dp(this, 11));
        l.setBackground(Ui.toque(this, new android.graphics.drawable.ColorDrawable(0), 18));
        ImageView iv = new ImageView(this);
        String ic = Arq.icone(f);
        int cor = f.isDirectory() ? Ui.AMARELO : ic.equals("imagem") ? Ui.VERDE : ic.equals("codigo") ? Ui.AZUL : ic.equals("json") ? Ui.ROSA : Ui.TEXTO_2;
        if (ehLayout(f)) { ic = "designer"; cor = Ui.VERDE; }
        iv.setImageDrawable(new Ui.Icone(ic, cor));
        l.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        Ui.espaco(l, 18);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView n = Ui.texto(this, f.getName(), 15, Ui.TEXTO);
        n.setSingleLine(true);
        n.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        tx.addView(n);
        String det;
        if (f.isDirectory()) {
            String[] k = f.list();
            det = (k == null ? 0 : k.length) + " itens";
        } else det = Arq.tamanho(f.length()) + " · " + DATA.format(new Date(f.lastModified())) + (ehLayout(f) ? " · layout" : "");
        tx.addView(Ui.texto(this, det, 11, Ui.TEXTO_3));
        l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        l.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { abrirArquivo(f); }
        });
        l.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) { opcoesArquivo(f); return true; }
        });
        return l;
    }

    String rel(File f) { return Arq.relativo(p.pasta, f); }

    /** Layout que abre no editor visual: telas/*.xml (FlowLabs) ou res/layout/*.xml (Android). */
    boolean ehLayout(File f) {
        if (!f.isFile() || !f.getName().endsWith(".xml")) return false;
        String r = rel(f);
        return r.startsWith("telas/") || r.matches("(.*/)?res/layout[^/]*/[^/]+\\.xml");
    }

    void abrirArquivo(File f) {
        if (f.isDirectory()) { atual = f; carregar(); return; }
        String n = f.getName();
        String r = rel(f);
        if (Arq.ehImagem(n)) {
            Intent i = new Intent(this, ImagemActivity.class);
            i.putExtra("arquivo", f.getAbsolutePath());
            i.putExtra("pasta", p.pasta.getAbsolutePath());
            startActivity(i);
        } else if (n.toLowerCase().endsWith(".zip")) {
            Ui.aviso(this, "Use Zip > Importar para substituir o projeto.");
        } else if (ehLayout(f)) {
            visual("designer", r);
        } else if (p.flow && r.startsWith("cenas/") && n.endsWith(".json")) {
            visual("cena", r);
        } else if (Arq.ehSom(n)) {
            try {
                android.media.MediaPlayer mp = new android.media.MediaPlayer();
                mp.setDataSource(f.getAbsolutePath());
                mp.prepare();
                mp.start();
                Ui.aviso(this, "Tocando " + n);
            } catch (Throwable t) { Ui.aviso(this, "Nao consegui tocar"); }
        } else if (n.endsWith(".apk") || n.endsWith(".jar") || n.endsWith(".dex") || n.endsWith(".so") || n.endsWith(".class")) {
            Ui.aviso(this, "Arquivo binario: " + n);
        } else {
            editar(f, 0);
        }
    }

    void editar(File f, int linha) {
        if (!f.isFile()) { Ui.aviso(this, "Nao existe: " + rel(f)); return; }
        Intent i = new Intent(this, EditorActivity.class);
        i.putExtra("arquivo", f.getAbsolutePath());
        i.putExtra("projeto", p.pasta.getAbsolutePath());
        i.putExtra("linha", linha);
        startActivity(i);
    }

    void abrirPasta(String rel) {
        File d = new File(p.pasta, rel);
        d.mkdirs();
        atual = d;
        carregar();
    }

    void opcoesArquivo(final File f) {
        Ui.Folha fo = new Ui.Folha(this, f.getName());
        final String r = rel(f);
        fo.item(f.isDirectory() ? "pasta" : "arquivo", "Abrir", new Runnable() {
            public void run() { abrirArquivo(f); }
        });
        if (ehLayout(f) || (r.startsWith("cenas/") && f.getName().endsWith(".json"))) {
            fo.item("codigo", "Abrir no editor de codigo", new Runnable() {
                public void run() { editar(f, 0); }
            });
        }
        fo.item("renomear", "Renomear", new Runnable() {
            public void run() {
                if (r.equals("flow.json") || r.equals("js/flow.js")) {
                    Ui.aviso(ProjectActivity.this, "flow.json e js/flow.js nao podem ser renomeados.");
                    return;
                }
                Ui.pedirTexto(ProjectActivity.this, "Renomear", null, f.getName(), new Ui.Texto() {
                    public void ok(String s) {
                        File d = new File(f.getParentFile(), Arq.nomeSeguro(s));
                        if (d.exists()) Ui.aviso(ProjectActivity.this, "Ja existe " + d.getName());
                        else if (!f.renameTo(d)) Ui.aviso(ProjectActivity.this, "Nao consegui renomear");
                        carregar();
                    }
                });
            }
        });
        fo.item("copiar", "Duplicar", new Runnable() {
            public void run() {
                try { Arq.copiarTudo(f, Arq.livre(f.getParentFile(), f.getName())); }
                catch (Throwable t) { Ui.aviso(ProjectActivity.this, "Erro: " + t.getMessage()); }
                carregar();
            }
        });
        if (f.isFile()) fo.item("compartilhar", "Compartilhar", new Runnable() {
            public void run() { compartilharArquivo(ProjectActivity.this, f); }
        });
        fo.separador();
        fo.item("lixeira", "Apagar", new Runnable() {
            public void run() {
                if (p.flow && (r.equals("flow.json") || r.equals("js/flow.js") || r.equals("js"))) {
                    Ui.aviso(ProjectActivity.this, "flow.json e o motor (js/flow.js) nao podem ser apagados.");
                    return;
                }
                Ui.confirmar(ProjectActivity.this, "Apagar " + f.getName() + "?", null, "Apagar", new Runnable() {
                    public void run() { Arq.apagar(f); carregar(); }
                });
            }
        });
        fo.mostrar();
    }

    void novoItem() {
        new Ui.Folha(this, "Criar em /" + rel(atual))
                .item("arquivo", "Novo arquivo", "ex.: Tela.java, estilo.css, dados.json", new Runnable() {
                    public void run() {
                        Ui.pedirTexto(ProjectActivity.this, "Nome do arquivo", "ex.: script.js", "", new Ui.Texto() {
                            public void ok(String s) {
                                File f = new File(atual, Arq.nomeSeguro(s));
                                if (f.exists()) { Ui.aviso(ProjectActivity.this, "Ja existe"); return; }
                                try { Arq.escreverTexto(f, modeloArquivo(f)); } catch (Throwable t) { Ui.aviso(ProjectActivity.this, t.getMessage()); }
                                carregar();
                                abrirArquivo(f);
                            }
                        });
                    }
                })
                .item("pasta", "Nova pasta", new Runnable() {
                    public void run() {
                        Ui.pedirTexto(ProjectActivity.this, "Nome da pasta", "ex.: img", "", new Ui.Texto() {
                            public void ok(String s) {
                                new File(atual, Arq.nomeSeguro(s)).mkdirs();
                                carregar();
                            }
                        });
                    }
                })
                .item("imagem", "Adicionar imagem/som da galeria", new Runnable() {
                    public void run() { escolherMidia(); }
                })
                .item("cubo", "Importar modelo 3D", "glb, gltf, obj, fbx -> pasta modelos/", new Runnable() {
                    public void run() { escolherModelo(); }
                })
                .mostrar();
    }

    boolean importandoModelo = false;

    void escolherModelo() {
        importandoModelo = true;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(Intent.createChooser(i, "Modelo 3D"), PEDIR_MIDIA); } catch (Throwable t) { }
    }

    void escolherMidia() {
        importandoModelo = false;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "audio/*"});
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(Intent.createChooser(i, "Escolha"), PEDIR_MIDIA); } catch (Throwable t) { }
    }

    String modeloArquivo(File f) {
        String n = f.getName(), e = Arq.extensao(n), base = n.contains(".") ? n.substring(0, n.lastIndexOf('.')) : n;
        if (e.equals("js")) return "// " + n + "\n";
        if (e.equals("css")) return "/* " + n + " */\n";
        if (e.equals("json")) return "{\n}\n";
        if (e.equals("java")) {
            String pk = "";
            String caminho = f.getParentFile().getAbsolutePath().replace('\\', '/');
            int i = caminho.indexOf("/java/");
            if (i >= 0) pk = caminho.substring(i + 6).replace('/', '.');
            return (pk.length() > 0 ? "package " + pk + ";\n\n" : "") + "public class " + base + " {\n\n}\n";
        }
        if (e.equals("xml") && rel(f).startsWith("telas/")) return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<Tela nome=\"" + base + "\">\n  <Coluna preenchimento=\"16\" espaco=\"12\">\n    <Texto texto=\"" + base + "\"/>\n  </Coluna>\n</Tela>\n";
        if (e.equals("xml") && rel(f).matches("(.*/)?res/layout[^/]*")) return "";
        if (e.equals("xml") && f.getParentFile().getName().startsWith("layout")) return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<LinearLayout\n    xmlns:android=\"http://schemas.android.com/apk/res/android\"\n    android:layout_width=\"match_parent\"\n    android:layout_height=\"match_parent\"\n    android:orientation=\"vertical\">\n\n</LinearLayout>\n";
        if (e.equals("html")) return "<!doctype html>\n<html>\n<head>\n  <meta charset=\"utf-8\">\n  <meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">\n</head>\n<body>\n\n</body>\n</html>\n";
        return "";
    }

    // ---------- acoes ----------

    void visual(String editor, String arquivo) {
        Intent i = new Intent(this, VisualActivity.class);
        i.putExtra("pasta", p.pasta.getAbsolutePath());
        i.putExtra("editor", editor);
        if (arquivo != null) i.putExtra("arquivo", arquivo);
        startActivity(i);
    }

    void mapa() {
        Intent i = new Intent(this, EstruturaActivity.class);
        i.putExtra("pasta", p.pasta.getAbsolutePath());
        startActivity(i);
    }

    void preview(String cena) {
        Intent i = new Intent(this, PreviewActivity.class);
        i.putExtra("pasta", p.pasta.getAbsolutePath());
        if (cena != null) i.putExtra("cena", cena);
        startActivity(i);
    }

    /** Lista os layouts res/layout*.xml do projeto Android. */
    void abrirLayouts() {
        final ArrayList<File> ls = new ArrayList<File>();
        File res = p.pastaRes();
        if (res != null) {
            File[] ds = res.listFiles();
            if (ds != null) for (File d : ds) if (d.isDirectory() && d.getName().startsWith("layout")) {
                File[] xs = d.listFiles();
                if (xs != null) for (File x : xs) if (x.getName().endsWith(".xml")) ls.add(x);
            }
        }
        if (ls.isEmpty()) { Ui.aviso(this, "Nenhum layout em res/layout"); if (res != null) { atual = res; carregar(); } return; }
        if (ls.size() == 1) { visual("designer", rel(ls.get(0))); return; }
        Ui.Folha f = new Ui.Folha(this, "Layouts");
        for (final File x : ls) f.item("designer", x.getName(), x.getParentFile().getName(), new Runnable() {
            public void run() { visual("designer", rel(x)); }
        });
        f.mostrar();
    }

    /** Lista os arquivos .java/.kt do modulo. */
    void abrirJava() {
        final ArrayList<File> ls = new ArrayList<File>();
        File base = p.manifesto != null ? p.manifesto.getParentFile() : p.pasta;
        buscar(base, ls, 0, ".java", ".kt");
        if (ls.isEmpty()) { Ui.aviso(this, "Nenhum arquivo Java"); return; }
        Ui.Folha f = new Ui.Folha(this, "Codigo Java");
        for (final File x : ls) f.item("codigo", x.getName(), rel(x.getParentFile()), new Runnable() {
            public void run() { editar(x, 0); }
        });
        f.mostrar();
    }

    static void buscar(File d, ArrayList<File> r, int nivel, String... ext) {
        if (nivel > 12 || r.size() > 200) return;
        File[] fs = d.listFiles();
        if (fs == null) return;
        java.util.Arrays.sort(fs, Arq.POR_NOME);
        for (File f : fs) {
            if (f.getName().startsWith(".") || f.getName().equals("build")) continue;
            if (f.isDirectory()) buscar(f, r, nivel + 1, ext);
            else for (String e : ext) if (f.getName().endsWith(e)) { r.add(f); break; }
        }
    }

    void abrirCodigoPrincipal() {
        final ArrayList<File> ex = new ArrayList<File>();
        if (p.flow) {
            String[] op = {"js/app.js", "index.html", "css/estilo.css", "flow.json", "LEIA-ME.md"};
            for (String s : op) { File f = new File(p.pasta, s); if (f.isFile()) ex.add(f); }
            ArrayList<File> extra = new ArrayList<File>();
            buscar(new File(p.pasta, "telas"), extra, 0, ".xml");
            buscar(new File(p.pasta, "scripts"), extra, 0, ".js");
            buscar(new File(p.pasta, "cenas"), extra, 0, ".json");
            ex.addAll(extra);
        } else if (p.ehAndroid()) {
            ex.add(p.manifesto);
            File g = new File(p.manifesto.getParentFile().getParentFile().getParentFile(), "build.gradle");
            if (g.isFile()) ex.add(g);
            buscar(p.manifesto.getParentFile(), ex, 0, ".java", ".kt");
            File res = p.pastaRes();
            if (res != null) buscar(new File(res, "values"), ex, 0, ".xml");
        } else {
            buscar(p.pasta, ex, 0, ".html", ".js", ".css", ".json", ".java", ".xml", ".md", ".txt", ".py");
        }
        Ui.Folha f = new Ui.Folha(this, "Codigo");
        for (final File x : ex) f.item(ehLayout(x) ? "designer" : "codigo", x.getName(), rel(x), new Runnable() {
            public void run() { if (ehLayout(x)) visual("designer", rel(x)); else editar(x, 0); }
        });
        f.mostrar();
    }

    void compilar() {
        if (!p.flow) {
            Ui.confirmar(this, "Compilar projeto Android", "O FlowLabs Studio compila projetos FlowLabs (HTML/JS). Projetos Java do AIDE precisam do compilador Java do AIDE: edite aqui e compile no AIDE (a pasta e a mesma).", "OK", new Runnable() { public void run() { } });
            return;
        }
        Intent i = new Intent(this, BuildActivity.class);
        i.putExtra("pasta", p.pasta.getAbsolutePath());
        startActivity(i);
    }

    void config() {
        Intent i = new Intent(this, ConfigActivity.class);
        i.putExtra("pasta", p.pasta.getAbsolutePath());
        startActivity(i);
    }

    void menu() {
        Ui.Folha f = new Ui.Folha(this, p.nome);
        if (p.flow || new File(p.pasta, "index.html").isFile()) f.item("play", "Preview", "Roda com as funcoes nativas", new Runnable() {
            public void run() { preview(null); }
        });
        f.item("mapa", "Mapa do projeto", "Todas as telas, layouts XML e codigo", new Runnable() {
            public void run() { mapa(); }
        });
        f.item("ia", "Pedir uma mudanca ao Claude", "Exporta o zip e copia o pedido pronto", new Runnable() {
            public void run() { pedirAoClaude(); }
        });
        f.item("zip", "Zip (exportar / importar)", new Runnable() {
            public void run() { menuZip(); }
        });
        if (p.flow) {
            f.item("compilar", "Compilar APK", new Runnable() {
                public void run() { compilar(); }
            });
            f.item("ajustes", "Configuracoes", "Nome, pacote, versao, icone, orientacao", new Runnable() {
                public void run() { config(); }
            });
            f.item("recarregar", "Atualizar motor (js/flow.js)", "Copia o motor desta versao do Studio", new Runnable() {
                public void run() {
                    Ui.confirmar(ProjectActivity.this, "Atualizar o motor?", "O js/flow.js do projeto sera trocado pela versao do Studio.", "Atualizar", new Runnable() {
                        public void run() {
                            try { p.atualizarMotor(ProjectActivity.this); Ui.aviso(ProjectActivity.this, "Motor atualizado"); }
                            catch (Throwable t) { Ui.aviso(ProjectActivity.this, t.getMessage()); }
                            carregar();
                        }
                    });
                }
            });
        }
        f.item("pasta", "Caminho da pasta", p.pasta.getAbsolutePath(), new Runnable() {
            public void run() { copiar(p.pasta.getAbsolutePath()); Ui.aviso(ProjectActivity.this, "Caminho copiado"); }
        });
        if (!p.flow) f.item("fechar", "Tirar da lista de recentes", new Runnable() {
            public void run() { Recentes.remover(ProjectActivity.this, p.pasta); finish(); }
        });
        f.mostrar();
    }

    void menuZip() {
        new Ui.Folha(this, "Zip do projeto")
                .item("compartilhar", "Exportar e compartilhar", "Mande para o Claude dizendo o que quer mudar", new Runnable() {
                    public void run() { exportar(ProjectActivity.this, p, true); }
                })
                .item("exportar", "So exportar", "Salva em /FlowLabs/zips", new Runnable() {
                    public void run() { exportar(ProjectActivity.this, p, false); }
                })
                .item("importar", "Importar zip (substitui tudo)", p.flow ? "Volta do Claude: aceita qualquer zip" : "Volta do Claude: projeto completo", new Runnable() {
                    public void run() { escolherZip(); }
                })
                .mostrar();
    }

    /** Fluxo com o Claude sem API: escreve o pedido, exporta o zip e copia o texto pronto. */
    void pedirAoClaude() {
        final Ui.Folha f = new Ui.Folha(this, "Pedir ao Claude");
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        TextView exp = Ui.texto(this, "Escreva o que voce quer. O Studio gera o zip do projeto e copia um pedido pronto com as regras. Cole no Claude junto com o zip. Quando ele devolver o zip, toque nele e escolha \"Abrir com FlowLabs\" (ou Zip > Importar).", 12, Ui.TEXTO_2);
        l.addView(exp);
        Ui.espaco(l, 10);
        final EditText e = Ui.campo(this, "Ex.: adicione uma tela de login com e-mail e senha", "");
        e.setSingleLine(false);
        e.setMinLines(3);
        e.setGravity(Gravity.TOP | Gravity.START);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        l.addView(e);
        Ui.espaco(l, 14);
        l.addView(Ui.botao(this, "Gerar zip e copiar pedido", new View.OnClickListener() {
            public void onClick(View v) {
                String pedido = e.getText().toString().trim();
                Ui.esconderTeclado(e);
                f.fechar();
                String texto = textoParaClaude(pedido);
                copiar(texto);
                File z = exportarArquivo(ProjectActivity.this, p);
                if (z == null) return;
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("application/zip");
                    i.putExtra(Intent.EXTRA_STREAM, ArquivoProvider.uri(ProjectActivity.this, z));
                    i.putExtra(Intent.EXTRA_TEXT, texto);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(i, "Enviar para o Claude"));
                    Ui.aviso(ProjectActivity.this, "Pedido copiado. Cole no Claude junto com o zip.");
                } catch (Throwable t) { Ui.aviso(ProjectActivity.this, "Erro: " + t.getMessage()); }
            }
        }));
        f.view(l);
        f.mostrar();
    }

    String textoParaClaude(String pedido) {
        StringBuilder s = new StringBuilder();
        if (p.flow) {
            s.append("Projeto do FlowLabs Studio (motor Flow, HTML/CSS/JS, ").append(p.ehJogo() ? "jogo" : "aplicativo").append("): ").append(p.nome).append(".\n\n");
            s.append("O que eu quero: ").append(pedido.length() > 0 ? pedido : "(descreva aqui)").append("\n\n");
            s.append("Regras:\n- Devolva o PROJETO COMPLETO em um zip, com o flow.json na raiz.\n- Nao renomeie nem remova js/flow.js (o motor).\n");
            s.append("- So caminhos relativos, sem npm e sem passo de build.\n- Telas ficam em telas/*.xml (listadas no flow.json); codigo em js/app.js");
            if (p.ehJogo()) s.append(", cenas em cenas/*.json e scripts em scripts/*.js");
            s.append(".\n- Se for lancar atualizacao, aumente versaoCodigo no flow.json.\n- Leia o LEIA-ME.md do projeto.\n");
        } else if (p.ehAndroid()) {
            s.append("Projeto Android do AIDE (Java): ").append(p.nome).append(p.pacote.length() > 0 ? " (" + p.pacote + ")" : "").append(".\n\n");
            s.append("O que eu quero: ").append(pedido.length() > 0 ? pedido : "(descreva aqui)").append("\n\n");
            s.append("Regras:\n- Devolva o PROJETO COMPLETO em um zip, com a mesma estrutura de pastas.\n");
            s.append("- Precisa compilar no AIDE: Java puro (sem lambdas), sem dependencias novas, sem passos extras de build.\n");
            s.append("- Layouts em res/layout/*.xml.\n");
        } else {
            s.append("Pasta de projeto: ").append(p.nome).append(".\n\nO que eu quero: ").append(pedido).append("\n\nDevolva a pasta COMPLETA em um zip, com a mesma estrutura.\n");
        }
        return s.toString();
    }

    void copiar(String t) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("FlowLabs", t));
        } catch (Throwable e) { }
    }

    static File exportarArquivo(Activity a, Projeto p) {
        try {
            String nome = Arq.nomeSeguro(p.nome) + (p.versao.length() > 0 ? "_v" + p.versao : "") + ".zip";
            File z = new File(Arq.zips(a), nome);
            Arq.zipar(p.pasta, z);
            return z;
        } catch (Throwable t) {
            Ui.aviso(a, "Erro ao exportar: " + t.getMessage());
            return null;
        }
    }

    public static void exportar(Activity a, Projeto p, boolean compartilhar) {
        File z = exportarArquivo(a, p);
        if (z == null) return;
        Ui.aviso(a, "Zip salvo: " + z.getAbsolutePath());
        if (compartilhar) compartilharArquivo(a, z);
    }

    public static void compartilharArquivo(Activity a, File f) {
        try {
            Uri u = ArquivoProvider.uri(a, f);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(ArquivoProvider.tipo(f.getName()));
            i.putExtra(Intent.EXTRA_STREAM, u);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, "Compartilhar " + f.getName()));
        } catch (Throwable t) {
            Ui.aviso(a, "Erro: " + t.getMessage());
        }
    }

    void escolherZip() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(Intent.createChooser(i, "Zip do projeto"), PEDIR_ZIP); }
        catch (Throwable t) { Ui.aviso(this, "Nenhum seletor de arquivos"); }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri u = data.getData();
        if (req == PEDIR_ZIP) {
            try {
                InputStream in = getContentResolver().openInputStream(u);
                final File ext = Importador.extrair(this, in, false);
                String aviso = p.flow && !"flow".equals(Importador.tipo(ext)) ? " Atencao: o zip nao tem flow.json, entao o projeto vai virar uma pasta comum (sem Designer/APK)." : "";
                Ui.confirmar(this, "Substituir o projeto?", "A pasta inteira de \"" + p.nome + "\" sera trocada pelo conteudo do zip. Backup em /FlowLabs/zips/backup." + aviso, "Substituir", new Runnable() {
                    public void run() {
                        try {
                            p = Importador.substituir(ProjectActivity.this, ext, p.pasta);
                            atual = p.pasta;
                            recarregarProjeto();
                            carregar();
                            Ui.aviso(ProjectActivity.this, "Projeto atualizado pelo zip");
                        } catch (Throwable t) { Ui.aviso(ProjectActivity.this, "Erro: " + t.getMessage()); }
                    }
                });
            } catch (Throwable t) {
                Ui.confirmar(this, "Zip recusado", t.getMessage(), "OK", new Runnable() { public void run() { } });
            }
        } else if (req == PEDIR_MIDIA) {
            try {
                String nome = Importador.nomeDoUri(this, u);
                String tipo = getContentResolver().getType(u);
                if (Arq.extensao(nome).length() == 0) {
                    if (tipo != null && tipo.startsWith("image/")) nome += "." + tipo.substring(6).replace("jpeg", "jpg");
                    else if (tipo != null && tipo.startsWith("audio/")) nome += tipo.contains("ogg") ? ".ogg" : ".mp3";
                }
                File destDir = atual;
                if (importandoModelo && Arq.extensao(nome).length() == 0) nome += ".glb";
                if (importandoModelo || Arq.ehModelo(nome)) {
                    destDir = new File(p.pasta, "modelos");
                    destDir.mkdirs();
                    if (p.flow) Projeto.prepararTres(this, p.pasta);
                } else if (atual.equals(p.pasta) && p.flow) {
                    destDir = new File(p.pasta, Arq.ehSom(nome) ? "sons" : "img");
                    destDir.mkdirs();
                }
                File d = Arq.livre(destDir, Arq.nomeSeguro(nome));
                InputStream in = getContentResolver().openInputStream(u);
                try { Arq.escrever(d, Arq.ler(in)); } finally { in.close(); }
                Ui.aviso(this, "Adicionado: " + rel(d));
                carregar();
            } catch (Throwable t) { Ui.aviso(this, "Erro: " + t.getMessage()); }
        }
    }

    @Override
    public void onBackPressed() {
        if (!atual.equals(p.pasta)) {
            atual = atual.getParentFile();
            carregar();
        } else super.onBackPressed();
    }
}
