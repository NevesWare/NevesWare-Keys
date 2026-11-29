package com.flowlabs.studio;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.InputStream;
import java.util.List;

/**
 * Lista de projetos. Se o APK tiver assets/app/ (app gerado pelo Studio),
 * abre direto o PlayerActivity.
 */
public class MainActivity extends Activity {

    static final int PEDIR_ZIP = 11, PERMISSAO = 12;

    LinearLayout lista;
    TextView vazio;
    Handler h = new Handler();
    long assinatura = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Arq.lerAsset(getAssets(), "app/flow.json") != null) {
            startActivity(new Intent(this, PlayerActivity.class));
            finish();
            overridePendingTransition(0, 0);
            return;
        }
        montar();
        pedirPermissao();
    }

    void montar() {
        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        LinearLayout topo = Ui.barraTopo(this, "FlowLabs", "Studio · apps e jogos", false);
        topo.addView(Ui.icone(this, "menu", 42, new View.OnClickListener() {
            public void onClick(View v) { menuGeral(); }
        }));
        col.addView(topo);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 120));
        sv.addView(lista);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));

        View fab = Ui.fab(this, "mais", new View.OnClickListener() {
            public void onClick(View v) { menuNovo(); }
        });
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 60), Gravity.BOTTOM | Gravity.END);
        fl.setMargins(0, 0, Ui.dp(this, 22), Ui.dp(this, 28));
        raiz.addView(fab, fl);
        setContentView(raiz);
    }

    void pedirPermissao() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISSAO);
        } else {
            Importador.limpar(this);
            carregar();
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] p, int[] r) {
        Arq.esquecerRaiz();
        if (r.length > 0 && r[0] != PackageManager.PERMISSION_GRANTED)
            Ui.aviso(this, "Sem permissao de arquivos: os projetos ficarao na pasta privada do app.");
        Importador.limpar(this);
        carregar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lista != null) carregar();
        h.postDelayed(vigia, 1500);
    }

    @Override
    protected void onPause() {
        h.removeCallbacks(vigia);
        super.onPause();
    }

    /** Atualiza a lista sozinho quando algo muda na pasta (ex.: zip extraido por fora). */
    final Runnable vigia = new Runnable() {
        public void run() {
            long s = assinaturaRasa();
            if (s != assinatura) carregar();
            h.postDelayed(this, 1500);
        }
    };

    long assinaturaRasa() {
        File[] fs = Arq.projetos(this).listFiles();
        long s = 7 + Recentes.lista(this).hashCode();
        if (fs != null) for (File f : fs) {
            s = s * 31 + f.getName().hashCode();
            File j = new File(f, "flow.json");
            s = s * 31 + j.lastModified();
            s = s * 31 + new File(f, "icon.png").lastModified();
        }
        return s;
    }

    void carregar() {
        assinatura = assinaturaRasa();
        lista.removeAllViews();
        List<Projeto> ps = Projeto.todos(this);
        int ordem = 0;
        List<File> rec = Recentes.lista(this);
        if (!rec.isEmpty()) {
            lista.addView(secao("PASTAS ABERTAS"));
            for (File f : rec) {
                Projeto p = Projeto.abrirQualquer(f);
                if (p == null) continue;
                View v = cartao(p);
                lista.addView(v);
                Ui.entrar(v, ordem++);
            }
        }
        TextView sec = Ui.texto(this, ps.isEmpty() ? "" : "PROJETOS", 11, Ui.TEXTO_3);
        sec.setLetterSpacing(0.15f);
        sec.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), 0, Ui.dp(this, 10));
        lista.addView(sec);
        if (ps.isEmpty()) {
            lista.addView(cartaoVazio());
            return;
        }
        for (Projeto p : ps) {
            View v = cartao(p);
            lista.addView(v);
            Ui.entrar(v, ordem++);
        }
    }

    TextView secao(String t) {
        TextView sec = Ui.texto(this, t, 11, Ui.TEXTO_3);
        sec.setLetterSpacing(0.15f);
        sec.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), 0, Ui.dp(this, 10));
        return sec;
    }

    View cartaoVazio() {
        LinearLayout c = Ui.painel(this, 24, 24);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone("cena", Ui.ROXO));
        c.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        Ui.espaco(c, 14);
        TextView t = Ui.titulo(this, "Nenhum projeto ainda", 18);
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        Ui.espaco(c, 6);
        TextView s = Ui.texto(this, "Crie um aplicativo ou um jogo, ou importe um zip com flow.json.", 13, Ui.TEXTO_2);
        s.setGravity(Gravity.CENTER);
        c.addView(s);
        Ui.espaco(c, 18);
        LinearLayout bts = new LinearLayout(this);
        bts.setGravity(Gravity.CENTER);
        bts.addView(Ui.botao(this, "Novo app", new View.OnClickListener() {
            public void onClick(View v) { novo("app"); }
        }));
        Ui.espaco(bts, 10);
        bts.addView(Ui.botaoVidro(this, "Novo jogo", new View.OnClickListener() {
            public void onClick(View v) { novo("jogo"); }
        }));
        c.addView(bts);
        Ui.espaco(c, 10);
        LinearLayout bts2 = new LinearLayout(this);
        bts2.setGravity(Gravity.CENTER);
        bts2.addView(Ui.botaoVidro(this, "Importar zip", new View.OnClickListener() {
            public void onClick(View v) { escolherZip(); }
        }));
        Ui.espaco(bts2, 10);
        bts2.addView(Ui.botaoVidro(this, "Abrir pasta", new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, PastaActivity.class)); }
        }));
        c.addView(bts2);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 30);
        c.setLayoutParams(lp);
        return c;
    }

    View cartao(final Projeto p) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14));
        c.setBackground(Ui.toque(this, Ui.vidro(this, 22), 22));
        c.setElevation(Ui.dp(this, 2));

        ImageView ic = new ImageView(this);
        ic.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ic.setClipToOutline(true);
        ic.setBackground(Ui.vidro(this, 14, 0x22FFFFFF, Ui.BORDA));
        Bitmap bm = null;
        File fi = p.icone();
        if (fi == null && p.pastaRes() != null) {
            String[] cands = {"mipmap-xxhdpi/ic_launcher.png", "mipmap-xhdpi/ic_launcher.png", "drawable-xhdpi/ic_launcher.png", "drawable/ic_launcher.png", "mipmap-hdpi/ic_launcher.png"};
            for (String cand : cands) { File k = new File(p.pastaRes(), cand); if (k.isFile()) { fi = k; break; } }
        }
        if (fi != null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            try { bm = BitmapFactory.decodeFile(fi.getAbsolutePath(), o); } catch (Throwable t) { }
        }
        if (bm != null) ic.setImageBitmap(bm);
        else {
            ic.setImageDrawable(new Ui.Icone(p.ehJogo() ? "jogo" : "app", Ui.TEXTO));
            int pd = Ui.dp(this, 12);
            ic.setPadding(pd, pd, pd, pd);
        }
        c.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        Ui.espaco(c, 14);

        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView n = Ui.titulo(this, p.nome, 16);
        n.setSingleLine(true);
        n.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(n);
        LinearLayout linha = new LinearLayout(this);
        linha.setGravity(Gravity.CENTER_VERTICAL);
        linha.setPadding(0, Ui.dp(this, 5), 0, 0);
        String chip = !p.flow ? (p.ehAndroid() ? "ANDROID" : "PASTA") : p.ehJogo() ? "JOGO" : "APP";
        int corChip = !p.flow ? (p.ehAndroid() ? Ui.VERDE : Ui.AMARELO) : p.ehJogo() ? Ui.ROSA : Ui.AZUL;
        linha.addView(Ui.chip(this, chip, corChip));
        Ui.espaco(linha, 8);
        TextView v = Ui.texto(this, p.flow ? "v" + p.versao + " · " + p.pacote : (p.pacote.length() > 0 ? p.pacote : p.pasta.getAbsolutePath()), 12, Ui.TEXTO_2);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        linha.addView(v);
        tx.addView(linha);
        c.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));

        ImageView mais = Ui.icone(this, "menu", 36, new View.OnClickListener() {
            public void onClick(View x) { opcoes(p); }
        });
        mais.setBackground(null);
        c.addView(mais);

        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { abrir(p); }
        });
        c.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View x) { opcoes(p); return true; }
        });
        Ui.pressionar(c);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 12);
        c.setLayoutParams(lp);
        return c;
    }

    void abrir(Projeto p) {
        Intent i = new Intent(this, ProjectActivity.class);
        i.putExtra("pasta", p.pasta.getAbsolutePath());
        startActivity(i);
    }

    void menuNovo() {
        new Ui.Folha(this, "Criar")
                .item("app", "Novo aplicativo", "Telas em XML (Design | Codigo) + JS", new Runnable() {
                    public void run() { novo("app"); }
                })
                .item("jogo", "Novo jogo 2D", "Cena, componentes, fisica e scripts JS", new Runnable() {
                    public void run() { novo("jogo"); }
                })
                .separador()
                .item("pasta", "Abrir pasta do celular", "Projeto do AIDE (AppProjects) ou qualquer pasta", new Runnable() {
                    public void run() { startActivity(new Intent(MainActivity.this, PastaActivity.class)); }
                })
                .item("importar", "Importar zip", "Precisa ter flow.json", new Runnable() {
                    public void run() { escolherZip(); }
                })
                .item("zip", "Importar de /FlowLabs/zips", null, new Runnable() {
                    public void run() { zipsDaPasta(); }
                })
                .mostrar();
    }

    void menuGeral() {
        new Ui.Folha(this, "FlowLabs Studio")
                .item("pasta", "Pasta dos projetos", Arq.projetos(this).getAbsolutePath(), null)
                .item("apk", "APKs gerados", Arq.apks(this).getAbsolutePath(), null)
                .item("recarregar", "Recarregar lista", new Runnable() {
                    public void run() { carregar(); }
                })
                .item("info", "Sobre", "Versao 2.1 · glass · Designer XML · motor Flow", null)
                .mostrar();
    }

    void novo(final String tipo) {
        Ui.pedirTexto(this, "jogo".equals(tipo) ? "Nome do jogo" : "Nome do aplicativo", "Ex.: Meu Projeto", "", new Ui.Texto() {
            public void ok(String nome) {
                try {
                    Projeto p = Projeto.criar(MainActivity.this, nome, tipo);
                    carregar();
                    abrir(p);
                } catch (Throwable t) {
                    Ui.aviso(MainActivity.this, "Erro ao criar: " + t.getMessage());
                }
            }
        });
    }

    void opcoes(final Projeto p) {
        if (!p.flow) {
            new Ui.Folha(this, p.nome)
                    .item("pasta", "Abrir", p.pasta.getAbsolutePath(), new Runnable() {
                        public void run() { abrir(p); }
                    })
                    .item("exportar", "Exportar zip", new Runnable() {
                        public void run() { ProjectActivity.exportar(MainActivity.this, p, false); }
                    })
                    .item("compartilhar", "Compartilhar zip", new Runnable() {
                        public void run() { ProjectActivity.exportar(MainActivity.this, p, true); }
                    })
                    .item("fechar", "Tirar da lista", "A pasta continua no celular", new Runnable() {
                        public void run() { Recentes.remover(MainActivity.this, p.pasta); carregar(); }
                    })
                    .mostrar();
            return;
        }
        new Ui.Folha(this, p.nome)
                .item("pasta", "Abrir", new Runnable() {
                    public void run() { abrir(p); }
                })
                .item("play", "Preview", new Runnable() {
                    public void run() {
                        Intent i = new Intent(MainActivity.this, PreviewActivity.class);
                        i.putExtra("pasta", p.pasta.getAbsolutePath());
                        startActivity(i);
                    }
                })
                .item("copiar", "Duplicar", new Runnable() {
                    public void run() { duplicar(p); }
                })
                .item("exportar", "Exportar zip", new Runnable() {
                    public void run() { ProjectActivity.exportar(MainActivity.this, p, false); }
                })
                .item("compartilhar", "Compartilhar zip", new Runnable() {
                    public void run() { ProjectActivity.exportar(MainActivity.this, p, true); }
                })
                .separador()
                .item("lixeira", "Apagar", new Runnable() {
                    public void run() {
                        Ui.confirmar(MainActivity.this, "Apagar \"" + p.nome + "\"?", "A pasta inteira do projeto sera apagada.", "Apagar", new Runnable() {
                            public void run() {
                                Arq.apagar(p.pasta);
                                carregar();
                            }
                        });
                    }
                })
                .mostrar();
    }

    void duplicar(final Projeto p) {
        Ui.pedirTexto(this, "Nome da copia", null, p.nome + " copia", new Ui.Texto() {
            public void ok(String nome) {
                try {
                    File d = Arq.livre(Arq.projetos(MainActivity.this), Arq.nomeSeguro(nome));
                    Arq.copiarTudo(p.pasta, d);
                    Projeto np = Projeto.abrir(d);
                    np.nome = nome;
                    np.pacote = Projeto.pacoteDe(nome);
                    np.salvar();
                    carregar();
                } catch (Throwable t) {
                    Ui.aviso(MainActivity.this, "Erro: " + t.getMessage());
                }
            }
        });
    }

    void escolherZip() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/zip", "application/x-zip-compressed", "application/octet-stream"});
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, "Escolha o zip do projeto"), PEDIR_ZIP);
        } catch (Throwable t) {
            zipsDaPasta();
        }
    }

    void zipsDaPasta() {
        final File[] fs = Arq.zips(this).listFiles();
        Ui.Folha f = new Ui.Folha(this, "/FlowLabs/zips");
        int n = 0;
        if (fs != null) for (final File z : fs) {
            if (!z.getName().toLowerCase().endsWith(".zip")) continue;
            n++;
            f.item("zip", z.getName(), Arq.tamanho(z.length()), new Runnable() {
                public void run() { importarArquivo(z); }
            });
        }
        if (n == 0) f.item("info", "Nenhum zip aqui", "Coloque arquivos .zip em " + Arq.zips(this).getAbsolutePath(), null);
        f.mostrar();
    }

    void importarArquivo(File z) {
        try {
            importar(new java.io.FileInputStream(z), z.getName().replaceAll("(?i)\\.zip$", ""));
        } catch (Throwable t) {
            Ui.aviso(this, t.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == PEDIR_ZIP && res == RESULT_OK && data != null && data.getData() != null) {
            Uri u = data.getData();
            try {
                importar(getContentResolver().openInputStream(u), Importador.nomeDoUri(this, u));
            } catch (Throwable t) {
                Ui.aviso(this, "Erro: " + t.getMessage());
            }
        }
    }

    void importar(InputStream in, String nomeZip) {
        final File extraido;
        try {
            extraido = Importador.extrair(this, in);
        } catch (Throwable t) {
            Ui.confirmar(this, "Zip recusado", t.getMessage(), "OK", new Runnable() { public void run() { } });
            return;
        }
        final File destino = Importador.destinoPara(this, extraido, nomeZip);
        Runnable fazer = new Runnable() {
            public void run() {
                try {
                    Projeto p = Importador.substituir(MainActivity.this, extraido, destino);
                    Ui.aviso(MainActivity.this, "Importado: " + p.nome);
                    carregar();
                    abrir(p);
                } catch (Throwable t) {
                    Ui.aviso(MainActivity.this, "Erro: " + t.getMessage());
                }
            }
        };
        if (destino.exists()) {
            Ui.confirmar(this, "Substituir \"" + destino.getName() + "\"?",
                    "Ja existe um projeto com este nome. A pasta inteira sera substituida pelo conteudo do zip.", "Substituir", fazer);
        } else fazer.run();
    }
}
