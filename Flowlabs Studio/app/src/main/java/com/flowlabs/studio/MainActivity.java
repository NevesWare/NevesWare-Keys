package com.flowlabs.studio;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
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

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Tela inicial do Studio, com abas: Inicio, Projetos, Comunidade e Conta.
 * Se o APK tiver assets/app/ (app gerado pelo Studio), abre direto o PlayerActivity.
 */
public class MainActivity extends Activity {

    static final int PEDIR_ZIP = 11, PERMISSAO = 12;

    FrameLayout conteudo;
    LinearLayout barra;
    String aba = "inicio";
    String filtro = "todos", busca = "";
    boolean porNome = false;
    String temaAtual;
    Handler h = new Handler();
    long assinatura = 0;
    LinearLayout listaProjetos;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Arq.lerAsset(getAssets(), "app/flow.json") != null) {
            startActivity(new Intent(this, PlayerActivity.class));
            finish();
            overridePendingTransition(0, 0);
            return;
        }
        if (!Ui.prefs(this).getBoolean("logado", false)) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        if (b != null && b.getString("aba") != null) aba = b.getString("aba");
        montar();
        pedirPermissao();
        Notificacoes.lembreteBackup(this);
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putString("aba", aba);
    }

    void montar() {
        FrameLayout raiz = Ui.janela(this);
        temaAtual = Ui.TEMA;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        LinearLayout topo = new LinearLayout(this);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        topo.setPadding(Ui.dp(this, 18), Ui.alturaStatus(this) + Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        topo.addView(new Logo(this, Ui.TEXTO), new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));
        Ui.espaco(topo, 12);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.titulo(this, "FlowLabs Studio", 19));
        tx.addView(Ui.texto(this, "Ola, " + LoginActivity.nome(this), 12, Ui.TEXTO_2));
        topo.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView aj = Ui.icone(this, "ajustes", 42, new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, AjustesActivity.class)); }
        });
        aj.setContentDescription("Configuracoes");
        topo.addView(aj);
        col.addView(topo);

        conteudo = new FrameLayout(this);
        col.addView(conteudo, new LinearLayout.LayoutParams(-1, 0, 1));
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));

        // barra de navegacao: pilula fina; so a aba atual mostra o nome
        barra = Ui.barraInferior(this);
        barra.setPadding(Ui.dp(this, 6), Ui.dp(this, 5), Ui.dp(this, 6), Ui.dp(this, 5));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        fl.setMargins(Ui.dp(this, 18), 0, Ui.dp(this, 18), Ui.dp(this, 14));
        raiz.addView(barra, fl);
        setContentView(raiz);
        mostrar(aba);
    }

    void desenharBarra() {
        barra.removeAllViews();
        String[][] abas = {{"inicio", "casa", "Inicio"}, {"projetos", "pasta", "Projetos"}, {"comunidade", "pessoas", "Comunidade"}, {"conta", "usuario", "Conta"}};
        for (final String[] a : abas) {
            barra.addView(Ui.itemNav(this, a[1], a[2], a[0].equals(aba), new View.OnClickListener() {
                public void onClick(View v) { if (!a[0].equals(aba)) mostrar(a[0]); }
            }));
        }
    }

    void mostrar(String a) {
        aba = a;
        desenharBarra();
        conteudo.removeAllViews();
        listaProjetos = null;
        View v;
        if (a.equals("projetos")) v = abaProjetos();
        else if (a.equals("comunidade")) v = abaComunidade();
        else if (a.equals("conta")) v = abaConta();
        else v = abaInicio();
        conteudo.addView(v, new FrameLayout.LayoutParams(-1, -1));
        Ui.entrar(v, 0);
    }

    ScrollView rolagem(LinearLayout dentro) {
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        dentro.setOrientation(LinearLayout.VERTICAL);
        dentro.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 96));
        sv.addView(dentro);
        return sv;
    }

    TextView secao(String t) {
        TextView sec = Ui.texto(this, t, 11, Ui.TEXTO_3);
        sec.setLetterSpacing(0.15f);
        sec.setPadding(Ui.dp(this, 4), Ui.dp(this, 14), 0, Ui.dp(this, 10));
        return sec;
    }

    // =================================================================== Inicio

    View abaInicio() {
        LinearLayout c = new LinearLayout(this);
        ScrollView sv = rolagem(c);
        // criar: 4 quadrados numa linha so
        c.addView(secao("CRIAR"));
        LinearLayout l1 = new LinearLayout(this);
        l1.addView(tile("app", "App", "app"));
        Ui.espaco(l1, 8);
        l1.addView(tile("jogo", "Jogo 2D", "jogo"));
        Ui.espaco(l1, 8);
        l1.addView(tile("jogo3d", "Jogo 3D", "cubo"));
        Ui.espaco(l1, 8);
        l1.addView(tile("web", "Site", "web"));
        c.addView(l1);
        // abrir: 3 atalhos numa linha
        c.addView(secao("ABRIR"));
        LinearLayout l2 = new LinearLayout(this);
        l2.addView(atalho("pasta", "Pasta", new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, PastaActivity.class)); }
        }));
        Ui.espaco(l2, 8);
        l2.addView(atalho("importar", "Importar zip", new Runnable() {
            public void run() { escolherZip(); }
        }));
        Ui.espaco(l2, 8);
        l2.addView(atalho("zip", "Zips", new Runnable() {
            public void run() { zipsDaPasta(); }
        }));
        c.addView(l2);

        List<Projeto> rec = todos();
        LinearLayout cab = new LinearLayout(this);
        cab.setGravity(Gravity.CENTER_VERTICAL);
        cab.addView(secao("CONTINUAR"), new LinearLayout.LayoutParams(0, -2, 1));
        if (rec.size() > 3) {
            TextView ver = Ui.texto(this, "Ver todos (" + rec.size() + ")", 12, Ui.TEXTO_2);
            ver.setPadding(Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 10));
            ver.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { mostrar("projetos"); }
            });
            cab.addView(ver);
        }
        c.addView(cab);
        if (rec.isEmpty()) c.addView(Ui.vazio(this, "Nenhum projeto ainda.\nCrie um acima ou importe um zip."));
        for (int i = 0; i < rec.size() && i < 3; i++) c.addView(cartao(rec.get(i)));
        return sv;
    }

    /** Quadrado de criar (icone + nome), 4 por linha. */
    View tile(final String modelo, String t, String ic) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setPadding(Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 12));
        c.setBackground(Ui.toque(this, Ui.vidro(this, 20), 20));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(ic, Ui.TEXTO));
        c.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26)));
        Ui.espaco(c, 8);
        TextView tt = Ui.centro(Ui.texto(this, t, 12, Ui.TEXTO));
        tt.setSingleLine(true);
        c.addView(tt);
        c.setContentDescription("Criar " + t);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { novo(modelo); }
        });
        Ui.pressionar(c);
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        return c;
    }

    /** Atalho horizontal (icone + texto). */
    View atalho(String ic, String t, final Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setGravity(Gravity.CENTER);
        c.setPadding(Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12));
        c.setBackground(Ui.toque(this, Ui.vidro(this, 18), 18));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(ic, Ui.TEXTO));
        c.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 19), Ui.dp(this, 19)));
        TextView tt = Ui.texto(this, t, 12, Ui.TEXTO);
        tt.setSingleLine(true);
        tt.setEllipsize(TextUtils.TruncateAt.END);
        tt.setPadding(Ui.dp(this, 7), 0, 0, 0);
        c.addView(tt);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { r.run(); }
        });
        Ui.pressionar(c);
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        return c;
    }

    View cartaoCriar(final String modelo, String t, String s, String ic) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 14));
        c.setBackground(Ui.toque(this, Ui.vidro(this, 22), 22));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(ic, Ui.TEXTO));
        c.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26)));
        Ui.espaco(c, 12);
        c.addView(Ui.titulo(this, t, 15));
        TextView st = Ui.texto(this, s, 11, Ui.TEXTO_2);
        st.setSingleLine(true);
        st.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(st);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { novo(modelo); }
        });
        Ui.pressionar(c);
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        return c;
    }

    View linha(String ic, String t, String s, final Runnable r) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 12), Ui.dp(this, 13));
        l.setBackground(Ui.toque(this, new android.graphics.drawable.ColorDrawable(0), 18));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(ic, Ui.TEXTO));
        l.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        Ui.espaco(l, 16);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.texto(this, t, 15, Ui.TEXTO));
        if (s != null) tx.addView(Ui.texto(this, s, 12, Ui.TEXTO_2));
        l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView seta = new ImageView(this);
        seta.setImageDrawable(new Ui.Icone("frente", Ui.TEXTO_3));
        l.addView(seta, new LinearLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, 16)));
        l.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { r.run(); }
        });
        return l;
    }

    // =================================================================== Projetos

    List<Projeto> todos() {
        List<Projeto> l = new ArrayList<Projeto>(Projeto.todos(this));
        for (File f : Recentes.lista(this)) {
            Projeto p = Projeto.abrirQualquer(f);
            if (p != null) l.add(p);
        }
        Collections.sort(l, new Comparator<Projeto>() {
            public int compare(Projeto a, Projeto b) {
                if (porNome) return a.nome.compareToIgnoreCase(b.nome);
                long x = a.modificado(), y = b.modificado();
                return x == y ? 0 : (x > y ? -1 : 1);
            }
        });
        return l;
    }

    View abaProjetos() {
        LinearLayout c = new LinearLayout(this);
        ScrollView sv = rolagem(c);
        LinearLayout lb = new LinearLayout(this);
        lb.setGravity(Gravity.CENTER_VERTICAL);
        EditText e = Ui.campo(this, "Buscar projeto...", busca);
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable x) { busca = x.toString(); preencherProjetos(); }
        });
        lb.addView(e, new LinearLayout.LayoutParams(0, -2, 1));
        Ui.espaco(lb, 8);
        lb.addView(Ui.icone(this, "ordenar", 44, new View.OnClickListener() {
            public void onClick(View v) { porNome = !porNome; Ui.aviso(MainActivity.this, porNome ? "Ordem: nome" : "Ordem: mais recentes"); preencherProjetos(); }
        }));
        Ui.espaco(lb, 6);
        ImageView novoB = Ui.fab(this, "mais", new View.OnClickListener() {
            public void onClick(View v) { menuNovo(); }
        });
        int pdn = Ui.dp(this, 11);
        novoB.setPadding(pdn, pdn, pdn, pdn);
        novoB.setElevation(0);
        novoB.setContentDescription("Novo projeto");
        lb.addView(novoB, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        c.addView(lb);
        Ui.espaco(c, 10);
        LinearLayout chips = new LinearLayout(this);
        String[][] fs = {{"todos", "Todos"}, {"app", "Apps"}, {"jogo2d", "Jogos 2D"}, {"jogo3d", "Jogos 3D"}, {"android", "Android"}, {"pasta", "Pastas"}};
        for (final String[] f : fs) {
            boolean on = filtro.equals(f[0]);
            TextView t = Ui.texto(this, f[1], 13, on ? Ui.TEXTO_BOTAO : Ui.TEXTO);
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
            t.setBackground(on ? Ui.gradiente(this, 16, Ui.DESTAQUE, Ui.DESTAQUE_2) : Ui.vidro(this, 16));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { filtro = f[0]; mostrar("projetos"); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = Ui.dp(this, 8);
            chips.addView(t, lp);
        }
        c.addView(Ui.rolagemH(this, chips));
        Ui.espaco(c, 12);
        listaProjetos = new LinearLayout(this);
        listaProjetos.setOrientation(LinearLayout.VERTICAL);
        c.addView(listaProjetos);
        preencherProjetos();
        return sv;
    }

    void preencherProjetos() {
        if (listaProjetos == null) return;
        listaProjetos.removeAllViews();
        int n = 0;
        String b = busca.trim().toLowerCase();
        for (Projeto p : todos()) {
            if (!filtro.equals("todos") && !filtro.equals(p.categoria())) continue;
            if (b.length() > 0 && !p.nome.toLowerCase().contains(b) && !p.pacote.toLowerCase().contains(b)) continue;
            listaProjetos.addView(cartao(p));
            n++;
        }
        if (n == 0) listaProjetos.addView(Ui.vazio(this, busca.length() > 0 ? "Nada encontrado para \"" + busca + "\"" : "Nenhum projeto neste filtro."));
    }

    View cartao(final Projeto p) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14));
        c.setBackground(Ui.toque(this, Ui.vidro(this, 22), 22));

        ImageView ic = new ImageView(this);
        ic.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ic.setClipToOutline(true);
        ic.setBackground(Ui.vidro(this, 14, Ui.VIDRO_FORTE, Ui.BORDA));
        Bitmap bm = null;
        File fi = p.icone();
        if (fi == null && p.pastaRes() != null) {
            String[] cands = {"mipmap-xxhdpi/ic_launcher.png", "mipmap-xhdpi/ic_launcher.png", "drawable-xhdpi/ic_launcher.png", "drawable/ic_launcher.png", "mipmap-hdpi/ic_launcher.png"};
            for (String cand : cands) { File k = new File(p.pastaRes(), cand); if (k.isFile()) { fi = k; break; } }
        }
        if (fi != null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 4;
            try { bm = BitmapFactory.decodeFile(fi.getAbsolutePath(), o); } catch (Throwable t) { }
        }
        String cat = p.categoria();
        String icn = cat.equals("jogo3d") ? "cubo" : cat.equals("jogo2d") ? "jogo" : cat.equals("android") ? "apk" : cat.equals("pasta") ? "pasta" : "app";
        if (bm != null) ic.setImageBitmap(bm);
        else {
            ic.setImageDrawable(new Ui.Icone(icn, Ui.TEXTO));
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
        String chip = cat.equals("jogo3d") ? "JOGO 3D" : cat.equals("jogo2d") ? "JOGO 2D" : cat.equals("android") ? "ANDROID" : cat.equals("pasta") ? "PASTA" : "APP";
        int corChip = cat.equals("jogo3d") ? Ui.ROXO : cat.equals("jogo2d") ? Ui.ROSA : cat.equals("android") ? Ui.VERDE : cat.equals("pasta") ? Ui.AMARELO : Ui.AZUL;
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
        lp.bottomMargin = Ui.dp(this, 10);
        c.setLayoutParams(lp);
        return c;
    }

    // =================================================================== Comunidade e Conta

    View abaComunidade() {
        LinearLayout c = new LinearLayout(this);
        ScrollView sv = rolagem(c);
        c.addView(secao("COMUNIDADE"));
        c.addView(grande("discord", "Discord", "Mostre seus apps e jogos e tire duvidas", "EM BREVE", new Runnable() {
            public void run() { ComunidadeActivity.abrir(MainActivity.this, "discord"); }
        }));
        c.addView(grande("site", "Site oficial", ComunidadeActivity.SITE, null, new Runnable() {
            public void run() { ComunidadeActivity.abrir(MainActivity.this, "site"); }
        }));
        c.addView(grande("compartilhar", "Indicar o FlowLabs Studio", "Mande para um amigo", null, new Runnable() {
            public void run() {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, "Estou criando apps e jogos no celular com o FlowLabs Studio! " + ComunidadeActivity.SITE);
                startActivity(Intent.createChooser(i, "Compartilhar"));
            }
        }));
        c.addView(secao("NOVIDADES DA VERSAO " + SplashActivity.VERSAO));
        LinearLayout g = Ui.painel(this, 22, 16);
        String[] nov = {"Editor estilo Unity: Hierarquia, Inspetor, Projeto (pastas e assets) e Console num painel encaixado",
                "Edite com a tela deitada: botao de girar a tela nos editores",
                "Terreno 3D: 8 estilos procedurais e pincel para elevar, abaixar, suavizar e achatar",
                "Luzes (lampada, holofote, sol, ceu), cameras de 1a/3a pessoa, de cima, de lado e orbita",
                "15 comportamentos prontos (seguir, patrulha, coletavel, perigo, porta, gerador...) e presets de controles",
                "Editor de pixel art e animacao 2D por folha de sprites; importar animacoes 3D (FBX/GLB)",
                "Configuracoes completas: aparencia, acessibilidade, notificacoes, seguranca com PIN e backup"};
        for (String s : nov) {
            TextView t = Ui.texto(this, "•  " + s, 13, Ui.TEXTO_2);
            t.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            g.addView(t);
        }
        c.addView(g);
        return sv;
    }

    View grande(String ic, String t, String s, String chip, final Runnable r) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18));
        l.setBackground(Ui.toque(this, Ui.vidro(this, 22), 22));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(ic, Ui.TEXTO));
        int p = Ui.dp(this, 11);
        iv.setPadding(p, p, p, p);
        iv.setBackground(Ui.vidro(this, 16, Ui.VIDRO_FORTE, Ui.BORDA));
        l.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        Ui.espaco(l, 14);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.titulo(this, t, 16));
        TextView st = Ui.texto(this, s, 12, Ui.TEXTO_2);
        st.setSingleLine(true);
        st.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(st);
        l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        if (chip != null) l.addView(Ui.chip(this, chip, Ui.TEXTO));
        l.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { r.run(); }
        });
        Ui.pressionar(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 10);
        l.setLayoutParams(lp);
        return l;
    }

    View abaConta() {
        LinearLayout c = new LinearLayout(this);
        ScrollView sv = rolagem(c);
        LinearLayout perfil = Ui.painel(this, 26, 22);
        perfil.setGravity(Gravity.CENTER_HORIZONTAL);
        String nome = LoginActivity.nome(this);
        TextView av = Ui.titulo(this, nome.length() > 0 ? nome.substring(0, 1).toUpperCase() : "?", 30);
        av.setGravity(Gravity.CENTER);
        av.setTextColor(Ui.TEXTO_BOTAO);
        av.setBackground(Ui.gradiente(this, 40, Ui.DESTAQUE, Ui.DESTAQUE_2));
        perfil.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 80), Ui.dp(this, 80)));
        Ui.espaco(perfil, 12);
        perfil.addView(Ui.titulo(this, nome, 20));
        perfil.addView(Ui.texto(this, "Conta local · " + todos().size() + " projetos", 12, Ui.TEXTO_2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 10);
        c.addView(perfil, lp);
        c.addView(secao("CONTA"));
        LinearLayout g = Ui.painel(this, 22, 4);
        g.setElevation(0);
        g.addView(linha("ajustes", "Configuracoes", "Aparencia, acessibilidade, seguranca, backup", new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, AjustesActivity.class)); }
        }));
        g.addView(linha("usuario", "Criar conta na nuvem", "Em breve", new Runnable() {
            public void run() { ComunidadeActivity.abrir(MainActivity.this, "cadastro"); }
        }));
        g.addView(linha("sair", "Sair da conta", null, new Runnable() {
            public void run() {
                Ui.confirmar(MainActivity.this, "Sair da conta?", "Voce vai precisar entrar de novo.", "Sair", new Runnable() {
                    public void run() { LoginActivity.sair(MainActivity.this); }
                });
            }
        }));
        c.addView(g);
        Ui.espaco(c, 30);
        TextView dir = Ui.texto(this, "FlowLabs Studio " + SplashActivity.VERSAO + "\n" + SplashActivity.direitos(), 11, Ui.TEXTO_3);
        dir.setGravity(Gravity.CENTER);
        c.addView(dir);
        return sv;
    }

    // =================================================================== permissao e atualizacao

    void pedirPermissao() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISSAO);
        } else {
            Importador.limpar(this);
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] p, int[] r) {
        Arq.esquecerRaiz();
        if (r.length > 0 && r[0] != PackageManager.PERMISSION_GRANTED)
            Ui.aviso(this, "Sem permissao de arquivos: os projetos ficarao na pasta privada do app.");
        Importador.limpar(this);
        mostrar(aba);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (conteudo == null) return;
        if (temaAtual != null && !Ui.prefs(this).getString("tema", "preto").equals(temaAtual)) montar();
        else if (aba.equals("projetos")) preencherProjetos();
        else mostrar(aba);
        assinatura = assinaturaRasa();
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
            if (s != assinatura) {
                assinatura = s;
                if (aba.equals("projetos")) preencherProjetos();
                else if (aba.equals("inicio")) mostrar(aba);
            }
            h.postDelayed(this, 1500);
        }
    };

    long assinaturaRasa() {
        File[] fs = Arq.projetos(this).listFiles();
        long s = 7 + Recentes.lista(this).hashCode();
        if (fs != null) for (File f : fs) {
            s = s * 31 + f.getName().hashCode();
            s = s * 31 + new File(f, "flow.json").lastModified();
            s = s * 31 + new File(f, "icon.png").lastModified();
        }
        return s;
    }

    // =================================================================== acoes

    void abrir(Projeto p) {
        if (p.flow && p.ehJogo() && Ui.prefs(this).getBoolean("abrirDireto", false)) {
            Intent v = new Intent(this, VisualActivity.class);
            v.putExtra("pasta", p.pasta.getAbsolutePath());
            v.putExtra("editor", "cena");
            startActivity(v);
            return;
        }
        Intent i = new Intent(this, ProjectActivity.class);
        i.putExtra("pasta", p.pasta.getAbsolutePath());
        startActivity(i);
    }

    void novo(String modelo) {
        Intent i = new Intent(this, NovoProjetoActivity.class);
        if (modelo != null) i.putExtra("modelo", modelo);
        startActivity(i);
    }

    void menuNovo() {
        Ui.Folha f = new Ui.Folha(this, "Criar ou abrir");
        for (final String[] m : Projeto.MODELOS) f.item(m[3], m[1], m[2], new Runnable() {
            public void run() { novo(m[0]); }
        });
        f.separador();
        f.item("pasta", "Abrir pasta do celular", "Projeto do AIDE ou qualquer pasta", new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, PastaActivity.class)); }
        });
        f.item("importar", "Importar zip", "Qualquer zip vira projeto", new Runnable() {
            public void run() { escolherZip(); }
        });
        f.mostrar();
    }

    void opcoes(final Projeto p) {
        Ui.Folha f = new Ui.Folha(this, p.nome);
        f.item("pasta", "Abrir", p.pasta.getAbsolutePath(), new Runnable() {
            public void run() { abrir(p); }
        });
        if (p.flow || new File(p.pasta, "index.html").isFile()) f.item("play", "Preview", new Runnable() {
            public void run() {
                Intent i = new Intent(MainActivity.this, PreviewActivity.class);
                i.putExtra("pasta", p.pasta.getAbsolutePath());
                startActivity(i);
            }
        });
        f.item("renomear", "Renomear", new Runnable() {
            public void run() {
                Ui.pedirTexto(MainActivity.this, "Novo nome", null, p.nome, new Ui.Texto() {
                    public void ok(String s) {
                        try { p.renomear(s, Arq.dentro(Arq.projetos(MainActivity.this), p.pasta)); mostrar(aba); }
                        catch (Throwable t) { Ui.aviso(MainActivity.this, "Erro: " + t.getMessage()); }
                    }
                });
            }
        });
        f.item("copiar", "Duplicar", new Runnable() {
            public void run() { duplicar(p); }
        });
        f.item("exportar", "Exportar zip", "Salva em /FlowLabs/zips", new Runnable() {
            public void run() { ProjectActivity.exportar(MainActivity.this, p, false); }
        });
        f.item("compartilhar", "Compartilhar zip", "Mandar para o Claude, WhatsApp...", new Runnable() {
            public void run() { ProjectActivity.exportar(MainActivity.this, p, true); }
        });
        final File aide = new File(Environment.getExternalStorageDirectory(), "AppProjects");
        if (!Arq.dentro(aide, p.pasta)) f.item("apk", "Copiar para AppProjects (AIDE)", "Para abrir o projeto no AIDE", new Runnable() {
            public void run() {
                try {
                    File d = Arq.livre(aide, p.pasta.getName());
                    Arq.copiarTudo(p.pasta, d);
                    Recentes.adicionar(MainActivity.this, d);
                    Ui.aviso(MainActivity.this, "Copiado para " + d.getAbsolutePath());
                    mostrar(aba);
                } catch (Throwable t) { Ui.aviso(MainActivity.this, "Erro: " + t.getMessage()); }
            }
        });
        f.separador();
        if (!Arq.dentro(Arq.projetos(this), p.pasta)) f.item("fechar", "Tirar da lista", "A pasta continua no celular", new Runnable() {
            public void run() { Recentes.remover(MainActivity.this, p.pasta); mostrar(aba); }
        });
        f.item("lixeira", "Apagar", "Apaga a pasta (faz backup em zip antes)", new Runnable() {
            public void run() {
                final Runnable apagar = new Runnable() {
                    public void run() {
                        Seguranca.confirmar(MainActivity.this, "para apagar \"" + p.nome + "\"", new Runnable() {
                            public void run() {
                                Importador.backup(MainActivity.this, p.pasta);
                                Recentes.remover(MainActivity.this, p.pasta);
                                Arq.apagar(p.pasta);
                                mostrar(aba);
                            }
                        });
                    }
                };
                if (!Ui.prefs(MainActivity.this).getBoolean("confirmarApagar", true)) { apagar.run(); return; }
                Ui.confirmar(MainActivity.this, "Apagar \"" + p.nome + "\"?", "A pasta inteira sera apagada. Um backup vai para /FlowLabs/zips/backup.", "Apagar", apagar);
            }
        });
        f.mostrar();
    }

    void duplicar(final Projeto p) {
        Ui.pedirTexto(this, "Nome da copia", null, p.nome + " copia", new Ui.Texto() {
            public void ok(String nome) {
                try {
                    File d = Arq.livre(p.pasta.getParentFile(), Arq.nomeSeguro(nome));
                    Arq.copiarTudo(p.pasta, d);
                    Projeto np = Projeto.abrirQualquer(d);
                    if (np != null && np.flow) { np.nome = nome; np.pacote = Projeto.pacoteDe(nome); np.salvar(); }
                    if (!Arq.dentro(Arq.projetos(MainActivity.this), d)) Recentes.adicionar(MainActivity.this, d);
                    mostrar(aba);
                } catch (Throwable t) {
                    Ui.aviso(MainActivity.this, "Erro: " + t.getMessage());
                }
            }
        });
    }

    void escolherZip() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(Intent.createChooser(i, "Escolha o zip"), PEDIR_ZIP); }
        catch (Throwable t) { zipsDaPasta(); }
    }

    void zipsDaPasta() {
        ArrayList<File> zs = new ArrayList<File>();
        File[] fs = Arq.zips(this).listFiles();
        if (fs != null) for (File z : fs) if (z.getName().toLowerCase().endsWith(".zip")) zs.add(z);
        fs = new File(Environment.getExternalStorageDirectory(), "Download").listFiles();
        if (fs != null) for (File z : fs) if (z.getName().toLowerCase().endsWith(".zip")) zs.add(z);
        Ui.Folha f = new Ui.Folha(this, "Zips no celular");
        for (final File z : zs) f.item("zip", z.getName(), z.getParentFile().getName() + " · " + Arq.tamanho(z.length()), new Runnable() {
            public void run() {
                Intent i = new Intent(MainActivity.this, ImportarActivity.class);
                i.putExtra("arquivo", z.getAbsolutePath());
                startActivity(i);
            }
        });
        if (zs.isEmpty()) f.item("info", "Nenhum zip encontrado", "Procurei em /FlowLabs/zips e Download", null);
        f.mostrar();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == PEDIR_ZIP && res == RESULT_OK && data != null && data.getData() != null) {
            Intent i = new Intent(this, ImportarActivity.class);
            i.setData(data.getData());
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        }
    }
}
