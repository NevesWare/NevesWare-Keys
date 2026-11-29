package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Preview: roda o projeto de verdade (WebView + funcoes nativas), recarrega sozinho
 * quando um arquivo muda (~1,2 s) e mostra um console com arquivo e linha.
 */
public class PreviewActivity extends Activity {

    static class Msg {
        String nivel, texto, arquivo;
        int linha;
    }

    Projeto p;
    WebView web;
    FrameLayout raiz;
    LinearLayout console, listaConsole, barra;
    ScrollView rolConsole;
    TextView badge;
    Handler h = new Handler();
    long assinatura;
    final List<Msg> msgs = new ArrayList<Msg>();
    int erros = 0;
    String cena;
    boolean barraVisivel = true;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.aplicarTema(this);
        p = Projeto.abrirQualquer(new File(getIntent().getStringExtra("pasta")));
        if (p == null) { finish(); return; }
        cena = getIntent().getStringExtra("cena");
        FlowWeb.aplicarConfig(this, p);
        raiz = new FrameLayout(this);
        raiz.setBackgroundColor(0xFF000000);
        FlowBridge ponte = new FlowBridge(this, p, p.pasta, true);
        ponte.aoSair = new Runnable() {
            public void run() { finish(); }
        };
        web = FlowWeb.criar(this, ponte, "FlowNative", new FlowWeb.Console() {
            public void mensagem(final String nivel, final String texto, final String arquivo, final int linha) {
                h.post(new Runnable() {
                    public void run() { adicionar(nivel, texto, arquivo, linha); }
                });
            }
        });
        raiz.addView(web, new FrameLayout.LayoutParams(-1, -1));
        montarBarra();
        montarConsole();
        setContentView(raiz);
        carregar();
    }

    void montarBarra() {
        barra = new LinearLayout(this);
        barra.setGravity(Gravity.CENTER_VERTICAL);
        barra.setPadding(Ui.dp(this, 5), Ui.dp(this, 5), Ui.dp(this, 5), Ui.dp(this, 5));
        barra.setBackground(Ui.vidro(this, 24, 0xB3120E2E, Ui.BORDA));
        barra.setElevation(Ui.dp(this, 8));
        barra.addView(botao("fechar", new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        }));
        barra.addView(botao("recarregar", new View.OnClickListener() {
            public void onClick(View v) { carregar(); Ui.aviso(PreviewActivity.this, "Recarregado"); }
        }));
        FrameLayout fc = new FrameLayout(this);
        fc.addView(botao("console", new View.OnClickListener() {
            public void onClick(View v) { alternarConsole(); }
        }));
        badge = Ui.texto(this, "", 9, 0xFFFFFFFF);
        badge.setTypeface(Ui.FONTE_MEDIA);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.gradiente(this, 9, Ui.VERMELHO, Ui.VERMELHO));
        badge.setVisibility(View.GONE);
        fc.addView(badge, new FrameLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18), Gravity.TOP | Gravity.END));
        barra.addView(fc);
        barra.addView(botao("menu", new View.OnClickListener() {
            public void onClick(View v) { menu(); }
        }));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
        fl.setMargins(0, (p.telaCheia ? 0 : Ui.alturaStatus(this)) + Ui.dp(this, 10), Ui.dp(this, 10), 0);
        raiz.addView(barra, fl);
    }

    ImageView botao(String ic, View.OnClickListener ok) {
        ImageView v = Ui.icone(this, ic, 38, ok);
        v.setBackground(Ui.toque(this, new android.graphics.drawable.ColorDrawable(0), 19));
        return v;
    }

    void montarConsole() {
        console = new LinearLayout(this);
        console.setOrientation(LinearLayout.VERTICAL);
        console.setBackground(Ui.vidroFolha(this));
        console.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        console.setElevation(Ui.dp(this, 12));
        LinearLayout topo = new LinearLayout(this);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        topo.addView(Ui.titulo(this, "Console", 15), new LinearLayout.LayoutParams(0, -2, 1));
        TextView limpar = Ui.botaoVidro(this, "Limpar", new View.OnClickListener() {
            public void onClick(View v) { msgs.clear(); erros = 0; listaConsole.removeAllViews(); atualizarBadge(); }
        });
        limpar.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
        topo.addView(limpar);
        Ui.espaco(topo, 6);
        topo.addView(botao("fechar", new View.OnClickListener() {
            public void onClick(View v) { alternarConsole(); }
        }));
        console.addView(topo);
        rolConsole = new ScrollView(this);
        listaConsole = new LinearLayout(this);
        listaConsole.setOrientation(LinearLayout.VERTICAL);
        rolConsole.addView(listaConsole);
        console.addView(rolConsole, new LinearLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.42f), Gravity.BOTTOM);
        fl.setMargins(Ui.dp(this, 8), 0, Ui.dp(this, 8), Ui.dp(this, 8));
        console.setVisibility(View.GONE);
        raiz.addView(console, fl);
    }

    void alternarConsole() {
        if (console.getVisibility() == View.VISIBLE) {
            console.animate().translationY(Ui.dp(this, 80)).alpha(0).setDuration(150).withEndAction(new Runnable() {
                public void run() { console.setVisibility(View.GONE); }
            }).start();
        } else {
            console.setVisibility(View.VISIBLE);
            console.setTranslationY(Ui.dp(this, 80));
            console.setAlpha(0);
            console.animate().translationY(0).alpha(1).setDuration(200).start();
            rolConsole.post(new Runnable() {
                public void run() { rolConsole.fullScroll(View.FOCUS_DOWN); }
            });
        }
    }

    void adicionar(String nivel, String texto, String arquivo, int linha) {
        // o motor escreve "... @ scripts/x.js:12" para apontar o arquivo certo
        java.util.regex.Matcher mm = java.util.regex.Pattern.compile(" @ ([^\\s]+):(\\d+)$").matcher(texto == null ? "" : texto);
        if (mm.find()) {
            arquivo = "file://" + p.pasta.getAbsolutePath() + "/" + mm.group(1);
            try { linha = Integer.parseInt(mm.group(2)); } catch (Throwable t) { }
        }
        Msg m = new Msg();
        m.nivel = nivel;
        m.texto = texto;
        m.arquivo = relativo(arquivo);
        m.linha = linha;
        msgs.add(m);
        if (msgs.size() > 400) { msgs.remove(0); if (listaConsole.getChildCount() > 0) listaConsole.removeViewAt(0); }
        if ("erro".equals(nivel)) erros++;
        listaConsole.addView(linhaConsole(m));
        atualizarBadge();
        if ("erro".equals(nivel) && erros == 1 && console.getVisibility() != View.VISIBLE) alternarConsole();
        rolConsole.post(new Runnable() {
            public void run() { rolConsole.fullScroll(View.FOCUS_DOWN); }
        });
    }

    String relativo(String url) {
        if (url == null) return "";
        int q = url.indexOf('?');
        if (q >= 0) url = url.substring(0, q);
        q = url.indexOf('#');
        if (q >= 0) url = url.substring(0, q);
        String base = "file://" + p.pasta.getAbsolutePath() + "/";
        if (url.startsWith(base)) return url.substring(base.length());
        int i = url.lastIndexOf('/');
        return i >= 0 ? url.substring(i + 1) : url;
    }

    View linhaConsole(final Msg m) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Ui.dp(this, 4), Ui.dp(this, 7), Ui.dp(this, 4), Ui.dp(this, 7));
        int cor = "erro".equals(m.nivel) ? Ui.VERMELHO : "aviso".equals(m.nivel) ? Ui.AMARELO : Ui.TEXTO;
        TextView t = Ui.texto(this, m.texto, 12, cor);
        t.setTypeface(Typeface.MONOSPACE);
        l.addView(t);
        if (m.arquivo.length() > 0) {
            TextView a = Ui.texto(this, m.arquivo + ":" + m.linha, 11, Ui.AZUL);
            a.setTypeface(Typeface.MONOSPACE);
            l.addView(a);
            l.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    File f = new File(p.pasta, m.arquivo);
                    if (!f.isFile()) return;
                    Intent i = new Intent(PreviewActivity.this, EditorActivity.class);
                    i.putExtra("arquivo", f.getAbsolutePath());
                    i.putExtra("projeto", p.pasta.getAbsolutePath());
                    i.putExtra("linha", m.linha);
                    startActivity(i);
                }
            });
        }
        View sep = new View(this);
        sep.setBackgroundColor(Ui.alfa(Ui.TEXTO, 0x14));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(l);
        box.addView(sep, new LinearLayout.LayoutParams(-1, 1));
        return box;
    }

    void atualizarBadge() {
        if (erros > 0) {
            badge.setVisibility(View.VISIBLE);
            badge.setText(erros > 99 ? "99" : "" + erros);
        } else badge.setVisibility(View.GONE);
    }

    void carregar() {
        assinatura = Arq.assinaturaPasta(p.pasta);
        Projeto np = Projeto.abrir(p.pasta);
        if (np != null) p = np;
        erros = 0;
        atualizarBadge();
        adicionar("debug", "— carregando " + p.inicio + (cena != null ? " (cena " + cena + ")" : "") + " —", "", 0);
        String url = "file://" + p.pasta.getAbsolutePath() + "/" + p.inicio + "?t=" + System.currentTimeMillis();
        if (cena != null) url += "#cena=" + cena;
        web.loadUrl(url);
    }

    void menu() {
        new Ui.Folha(this, "Preview")
                .item("console", "Console", new Runnable() {
                    public void run() { alternarConsole(); }
                })
                .item("recarregar", "Recarregar", new Runnable() {
                    public void run() { carregar(); }
                })
                .item("fechar", barraVisivel ? "Esconder botoes (toque longo no canto para voltar)" : "Mostrar botoes", new Runnable() {
                    public void run() {
                        barraVisivel = !barraVisivel;
                        barra.setAlpha(barraVisivel ? 1f : 0.12f);
                    }
                })
                .item("info", "Dica", "O botao voltar navega entre as telas do app, como no APK.", null)
                .mostrar();
    }

    final Runnable vigia = new Runnable() {
        public void run() {
            long s = Arq.assinaturaPasta(p.pasta);
            if (s != assinatura) {
                carregar();
            }
            h.postDelayed(this, 1200);
        }
    };

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        h.postDelayed(vigia, 1200);
    }

    @Override
    protected void onPause() {
        h.removeCallbacks(vigia);
        web.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (console.getVisibility() == View.VISIBLE) { alternarConsole(); return; }
        FlowWeb.voltar(web, new Runnable() {
            public void run() { finish(); }
        });
    }
}
