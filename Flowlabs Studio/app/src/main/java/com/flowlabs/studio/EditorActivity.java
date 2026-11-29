package com.flowlabs.studio;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/**
 * Editor de codigo: numeros de linha, cores, barra de simbolos, desfazer/refazer,
 * tamanho da fonte, salvamento automatico e recarga quando o arquivo muda por fora.
 */
public class EditorActivity extends Activity {

    static final String[] SIMBOLOS = {"⇥", "{", "}", "(", ")", "[", "]", "<", ">", "/", "=", "\"", "'", ";", ":", ".", ",", "+", "-", "*", "!", "&", "|", "$", "#", "_", "?", "%", "`", "\\"};

    File arquivo, projeto;
    String ext;
    CodigoEditText ed;
    TextView titulo, sub;
    ScrollView rolV;
    HorizontalScrollView rolH;
    Handler h = new Handler();
    long modificado;
    String salvo = "";
    boolean sujo;
    float fonte = 14;
    SharedPreferences prefs;
    boolean quebra = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        arquivo = new File(getIntent().getStringExtra("arquivo"));
        String pj = getIntent().getStringExtra("projeto");
        projeto = pj == null ? arquivo.getParentFile() : new File(pj);
        ext = Arq.extensao(arquivo.getName());
        prefs = getSharedPreferences("editor", Context.MODE_PRIVATE);
        fonte = prefs.getFloat("fonte", 14);
        quebra = prefs.getBoolean("quebra", false);

        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        LinearLayout topo = Ui.barraTopo(this, arquivo.getName(), Arq.relativo(projeto, arquivo), true);
        titulo = (TextView) topo.findViewWithTag("titulo");
        sub = (TextView) topo.findViewWithTag("sub");
        topo.addView(botao("desfazer", new View.OnClickListener() {
            public void onClick(View v) { if (!ed.desfazer()) Ui.aviso(EditorActivity.this, "Nada para desfazer"); }
        }));
        topo.addView(botao("refazer", new View.OnClickListener() {
            public void onClick(View v) { ed.refazer(); }
        }));
        topo.addView(botao("menu", new View.OnClickListener() {
            public void onClick(View v) { menu(); }
        }));
        col.addView(topo);

        // barra de acoes (para trocar codigo com a IA: copiar tudo / substituir tudo)
        LinearLayout acoes = new LinearLayout(this);
        acoes.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), Ui.dp(this, 8));
        acoes.addView(Ui.acao(this, "copiar", "Copiar tudo", new View.OnClickListener() {
            public void onClick(View v) { copiarTudo(); }
        }));
        acoes.addView(Ui.acao(this, "colar", "Colar", new View.OnClickListener() {
            public void onClick(View v) { colar(); }
        }));
        acoes.addView(Ui.acao(this, "recarregar", "Substituir tudo", new View.OnClickListener() {
            public void onClick(View v) { substituirTudo(); }
        }));
        acoes.addView(Ui.acao(this, "lixeira", "Apagar tudo", new View.OnClickListener() {
            public void onClick(View v) { apagarTudo(); }
        }));
        acoes.addView(Ui.acao(this, "selecionar", "Selecionar tudo", new View.OnClickListener() {
            public void onClick(View v) { ed.requestFocus(); ed.selectAll(); }
        }));
        acoes.addView(Ui.acao(this, "buscar", "Buscar", new View.OnClickListener() {
            public void onClick(View v) { buscar(); }
        }));
        acoes.addView(Ui.acao(this, "editar", "Substituir texto", new View.OnClickListener() {
            public void onClick(View v) { substituir(); }
        }));
        acoes.addView(Ui.acao(this, "fonte", "A-", new View.OnClickListener() {
            public void onClick(View v) { mudarFonte(-1); }
        }));
        acoes.addView(Ui.acao(this, "fonte", "A+", new View.OnClickListener() {
            public void onClick(View v) { mudarFonte(1); }
        }));
        col.addView(Ui.rolagemH(this, acoes));

        // area de codigo em painel de vidro
        FrameLayout area = new FrameLayout(this);
        area.setBackground(Ui.vidro(this, 20, 0xF20D0D12, Ui.BORDA)); // codigo sempre em fundo escuro
        LinearLayout.LayoutParams la = new LinearLayout.LayoutParams(-1, 0, 1);
        la.setMargins(Ui.dp(this, 10), 0, Ui.dp(this, 10), Ui.dp(this, 8));
        ed = new CodigoEditText(this);
        ed.setTextSize(fonte);
        ed.setPadding(ed.getPaddingLeft(), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 200));
        aplicarQuebra(area);
        col.addView(area, la);

        // barra de simbolos
        LinearLayout simb = new LinearLayout(this);
        simb.setPadding(Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4));
        for (final String s : SIMBOLOS) {
            TextView t = Ui.texto(this, s, 16, Ui.TEXTO);
            t.setTypeface(android.graphics.Typeface.MONOSPACE);
            t.setGravity(Gravity.CENTER);
            t.setMinWidth(Ui.dp(this, 40));
            t.setPadding(Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8));
            t.setBackground(Ui.toque(this, Ui.vidro(this, 12, Ui.VIDRO, 0), 12));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (s.equals("⇥")) ed.inserir("  ");
                    else ed.inserir(s);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = Ui.dp(this, 5);
            simb.addView(t, lp);
        }
        HorizontalScrollView hs = Ui.rolagemH(this, simb);
        hs.setBackground(Ui.vidro(this, 18, Ui.VIDRO_ESCURO, Ui.BORDA));
        LinearLayout.LayoutParams ls = new LinearLayout.LayoutParams(-1, -2);
        ls.setMargins(Ui.dp(this, 10), 0, Ui.dp(this, 10), Ui.dp(this, 10));
        col.addView(hs, ls);

        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);

        carregar();
        ed.aoMudar = new Runnable() {
            public void run() {
                sujo = !ed.getText().toString().equals(salvo);
                marcar();
                h.removeCallbacks(realcar);
                h.postDelayed(realcar, 350);
                h.removeCallbacks(autoSalvar);
                if (Ui.prefs(EditorActivity.this).getBoolean("autosalvar", true)) h.postDelayed(autoSalvar, 1200);
            }
        };
        final int linha = getIntent().getIntExtra("linha", 0);
        if (linha > 0) ed.post(new Runnable() {
            public void run() { ed.requestFocus(); ed.irParaLinha(linha); }
        });
    }

    void aplicarQuebra(FrameLayout area) {
        Ui.soltar(ed);
        if (rolV != null) Ui.soltar(rolV);
        rolV = new ScrollView(this);
        rolV.setFillViewport(true);
        rolV.setVerticalScrollBarEnabled(true);
        if (quebra) {
            ed.setHorizontallyScrolling(false);
            rolV.addView(ed, new FrameLayout.LayoutParams(-1, -2));
        } else {
            ed.setHorizontallyScrolling(true);
            rolH = new HorizontalScrollView(this);
            rolH.setFillViewport(true);
            rolH.setHorizontalScrollBarEnabled(false);
            rolH.addView(ed, new FrameLayout.LayoutParams(-2, -1));
            rolV.addView(rolH, new FrameLayout.LayoutParams(-1, -2));
        }
        area.removeAllViews();
        area.addView(rolV, new FrameLayout.LayoutParams(-1, -1));
        ed.setMinWidth(getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 20));
    }

    ImageView botao(String ic, View.OnClickListener ok) {
        ImageView v = Ui.icone(this, ic, 40, ok);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
        lp.leftMargin = Ui.dp(this, 6);
        v.setLayoutParams(lp);
        return v;
    }

    final Runnable realcar = new Runnable() {
        public void run() { Realce.aplicar(ed.getText(), ext); }
    };

    final Runnable autoSalvar = new Runnable() {
        public void run() { salvar(false); }
    };

    void carregar() {
        String s = Arq.lerTextoOu(arquivo, "");
        salvo = s;
        modificado = arquivo.lastModified();
        ed.definirSemHistorico(s);
        Realce.aplicar(ed.getText(), ext);
        sujo = false;
        marcar();
    }

    void marcar() {
        String rel = Arq.relativo(projeto, arquivo);
        sub.setText((sujo ? "● " : "") + rel + " · linha " + ed.linhaAtual());
    }

    boolean salvar(boolean avisar) {
        String s = ed.getText().toString();
        if (s.equals(salvo)) { if (avisar) Ui.aviso(this, "Ja esta salvo"); return true; }
        sujo = true;
        try {
            Arq.escreverTexto(arquivo, s);
            salvo = s;
            modificado = arquivo.lastModified();
            sujo = false;
            marcar();
            if (avisar) Ui.aviso(this, "Salvo");
            return true;
        } catch (Throwable t) {
            Ui.aviso(this, "Erro ao salvar: " + t.getMessage());
            return false;
        }
    }

    /** Recarrega quando o arquivo muda por fora (zip importado / gerenciador de arquivos / editor visual). */
    final Runnable vigia = new Runnable() {
        public void run() {
            if (arquivo.exists() && arquivo.lastModified() != modificado) {
                if (!sujo) {
                    int pos = ed.getSelectionStart();
                    carregar();
                    ed.setSelection(Math.min(Math.max(0, pos), ed.getText().length()));
                    Ui.aviso(EditorActivity.this, "Arquivo atualizado por fora: recarregado");
                } else {
                    modificado = arquivo.lastModified();
                    Ui.confirmar(EditorActivity.this, "O arquivo mudou por fora", "Voce tem alteracoes nao salvas. Recarregar e perder as suas?", "Recarregar", new Runnable() {
                        public void run() { carregar(); }
                    });
                }
            }
            h.postDelayed(this, 1500);
        }
    };

    void menu() {
        new Ui.Folha(this, arquivo.getName())
                .item("salvar", "Salvar agora", "O salvamento e automatico", new Runnable() {
                    public void run() { salvar(true); }
                })
                .item("fonte", "Fonte maior", "Agora: " + (int) fonte + " sp", new Runnable() {
                    public void run() { mudarFonte(1); }
                })
                .item("fonte", "Fonte menor", new Runnable() {
                    public void run() { mudarFonte(-1); }
                })
                .item("quebra", quebra ? "Desligar quebra de linha" : "Ligar quebra de linha", new Runnable() {
                    public void run() {
                        quebra = !quebra;
                        prefs.edit().putBoolean("quebra", quebra).apply();
                        aplicarQuebra((FrameLayout) rolV.getParent());
                    }
                })
                .item("buscar", "Ir para linha", new Runnable() {
                    public void run() {
                        Ui.pedirTexto(EditorActivity.this, "Ir para linha", "numero", "", new Ui.Texto() {
                            public void ok(String s) {
                                try { ed.requestFocus(); ed.irParaLinha(Integer.parseInt(s)); } catch (Throwable t) { }
                            }
                        });
                    }
                })
                .item("buscar", "Buscar", new Runnable() {
                    public void run() { buscar(); }
                })
                .item("editar", "Buscar e substituir", new Runnable() {
                    public void run() { substituir(); }
                })
                .item("recarregar", "Recarregar do disco", new Runnable() {
                    public void run() { carregar(); }
                })
                .mostrar();
    }

    String ultimaBusca = "";

    void buscar() {
        Ui.pedirTexto(this, "Buscar", "texto", ultimaBusca, new Ui.Texto() {
            public void ok(String s) {
                ultimaBusca = s;
                String t = ed.getText().toString();
                int de = Math.max(0, ed.getSelectionEnd());
                int i = t.indexOf(s, de);
                if (i < 0) i = t.indexOf(s);
                if (i < 0) { Ui.aviso(EditorActivity.this, "Nao encontrado"); return; }
                ed.requestFocus();
                ed.setSelection(i, i + s.length());
            }
        });
    }

    void copiarTudo() {
        Ui.copiar(this, ed.getText().toString());
        Ui.aviso(this, "Codigo copiado (" + ed.getLineCount() + " linhas). Cole no Claude.");
    }

    void colar() {
        String t = Ui.colar(this);
        if (t == null || t.length() == 0) { Ui.aviso(this, "A area de transferencia esta vazia"); return; }
        ed.requestFocus();
        ed.inserir(t);
    }

    /** Troca o arquivo inteiro pelo que esta copiado (ex.: o codigo que o Claude mandou). */
    void substituirTudo() {
        final String t = Ui.colar(this);
        if (t == null || t.length() == 0) { Ui.aviso(this, "Copie o codigo novo primeiro (ex.: do Claude)"); return; }
        int n = t.split("\n", -1).length;
        Ui.confirmar(this, "Substituir o arquivo inteiro?", "O conteudo de " + arquivo.getName() + " sera trocado pelo que esta copiado (" + n + " linhas). Da para desfazer.", "Substituir", new Runnable() {
            public void run() {
                ed.getText().replace(0, ed.getText().length(), t);
                ed.setSelection(0);
                salvar(false);
                Ui.aviso(EditorActivity.this, "Arquivo substituido e salvo");
            }
        });
    }

    void apagarTudo() {
        Ui.confirmar(this, "Apagar todo o codigo?", "O arquivo fica vazio. Da para desfazer.", "Apagar", new Runnable() {
            public void run() { ed.getText().clear(); }
        });
    }

    void substituir() {
        Ui.pedirTexto(this, "Buscar (para substituir)", "texto", ultimaBusca, new Ui.Texto() {
            public void ok(final String de) {
                ultimaBusca = de;
                final String t = ed.getText().toString();
                int n = 0, i = -1;
                while ((i = t.indexOf(de, i + 1)) >= 0) n++;
                if (n == 0) { Ui.aviso(EditorActivity.this, "Nao encontrado"); return; }
                final int total = n;
                Ui.pedirTexto(EditorActivity.this, "Trocar " + total + " ocorrencia(s) por", "novo texto", "", new Ui.Texto() {
                    public void ok(String para) {
                        int pos = ed.getSelectionStart();
                        ed.getText().replace(0, ed.getText().length(), t.replace(de, para));
                        ed.setSelection(Math.min(pos, ed.getText().length()));
                        Ui.aviso(EditorActivity.this, total + " trocado(s) — use desfazer se precisar");
                    }
                });
            }
        });
    }

    void mudarFonte(int d) {
        fonte = Math.max(9, Math.min(28, fonte + d));
        ed.setTextSize(fonte);
        prefs.edit().putFloat("fonte", fonte).apply();
    }

    @Override
    protected void onResume() {
        super.onResume();
        h.postDelayed(vigia, 1500);
    }

    @Override
    protected void onPause() {
        h.removeCallbacks(vigia);
        h.removeCallbacks(autoSalvar);
        salvar(false);
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        salvar(false);
        super.onBackPressed();
    }
}
