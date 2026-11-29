package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;

/** Configuracoes do projeto: nome, pacote, versao, icone, orientacao, tela cheia, cor da barra. */
public class ConfigActivity extends Activity {

    static final int PEDIR_ICONE = 31;
    static final String[] ORIENTACOES = {"retrato", "paisagem", "auto"};
    static final String[] ROTULOS_OR = {"Retrato", "Paisagem", "Girar sozinho"};
    static final String[] CORES = {"#0B0820", "#000000", "#FFFFFF", "#1E88E5", "#8B7CFF", "#E91E63", "#43A047", "#FF9800"};

    Projeto p;
    EditText nome, pacote, versao, codigo, cor;
    TextView orientacao, telaCheia, tipo;
    ImageView icone;
    String orient;
    boolean cheia;
    String tipoV;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = Projeto.abrir(new File(getIntent().getStringExtra("pasta")));
        if (p == null) { finish(); return; }
        orient = p.orientacao;
        cheia = p.telaCheia;
        tipoV = p.tipo;
        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout topo = Ui.barraTopo(this, "Configuracoes", p.nome, true);
        topo.addView(Ui.icone(this, "check", 42, new View.OnClickListener() {
            public void onClick(View v) { salvar(true); }
        }));
        col.addView(topo);
        ScrollView sv = new ScrollView(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 40));
        sv.addView(c);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        // icone
        LinearLayout gi = Ui.painel(this, 22, 16);
        LinearLayout li = new LinearLayout(this);
        li.setGravity(Gravity.CENTER_VERTICAL);
        icone = new ImageView(this);
        icone.setScaleType(ImageView.ScaleType.CENTER_CROP);
        icone.setClipToOutline(true);
        icone.setBackground(Ui.vidro(this, 18, Ui.VIDRO_FORTE, Ui.BORDA));
        li.addView(icone, new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 72)));
        Ui.espaco(li, 16);
        LinearLayout ti = new LinearLayout(this);
        ti.setOrientation(LinearLayout.VERTICAL);
        ti.addView(Ui.titulo(this, "Icone", 15));
        ti.addView(Ui.texto(this, "icon.png (512×512 recomendado)", 12, Ui.TEXTO_2));
        Ui.espaco(ti, 8);
        ti.addView(Ui.botaoVidro(this, "Trocar icone", new View.OnClickListener() {
            public void onClick(View v) { trocarIcone(); }
        }));
        li.addView(ti, new LinearLayout.LayoutParams(0, -2, 1));
        gi.addView(li);
        c.addView(gi);
        atualizarIcone();

        Ui.espaco(c, 14);
        LinearLayout g = Ui.painel(this, 22, 16);
        nome = campo(g, "Nome do app", p.nome, InputType.TYPE_CLASS_TEXT);
        pacote = campo(g, "Pacote (id unico)", p.pacote, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        LinearLayout lv = new LinearLayout(this);
        LinearLayout a1 = new LinearLayout(this);
        a1.setOrientation(LinearLayout.VERTICAL);
        LinearLayout a2 = new LinearLayout(this);
        a2.setOrientation(LinearLayout.VERTICAL);
        versao = campo(a1, "Versao (texto)", p.versao, InputType.TYPE_CLASS_TEXT);
        codigo = campo(a2, "Versao (codigo)", "" + p.versaoCodigo, InputType.TYPE_CLASS_NUMBER);
        lv.addView(a1, new LinearLayout.LayoutParams(0, -2, 1));
        Ui.espaco(lv, 10);
        lv.addView(a2, new LinearLayout.LayoutParams(0, -2, 1));
        g.addView(lv);
        TextView dica = Ui.texto(this, "Para lancar uma atualizacao, aumente o codigo da versao. A assinatura precisa ser a mesma (/FlowLabs/.assinatura).", 11, Ui.TEXTO_3);
        g.addView(dica);
        c.addView(g);

        Ui.espaco(c, 14);
        LinearLayout g2 = Ui.painel(this, 22, 8);
        orientacao = opcao(g2, "Orientacao", new View.OnClickListener() {
            public void onClick(View v) {
                Ui.escolher(ConfigActivity.this, "Orientacao", ROTULOS_OR, new Ui.Escolha() {
                    public void ok(int i) { orient = ORIENTACOES[i]; mostrarOpcoes(); }
                });
            }
        });
        telaCheia = opcao(g2, "Tela cheia", new View.OnClickListener() {
            public void onClick(View v) { cheia = !cheia; mostrarOpcoes(); }
        });
        tipo = opcao(g2, "Tipo de projeto", new View.OnClickListener() {
            public void onClick(View v) {
                Ui.escolher(ConfigActivity.this, "Tipo", new String[]{"Aplicativo", "Jogo"}, new Ui.Escolha() {
                    public void ok(int i) { tipoV = i == 1 ? "jogo" : "app"; mostrarOpcoes(); }
                });
            }
        });
        c.addView(g2);
        mostrarOpcoes();

        Ui.espaco(c, 14);
        LinearLayout g3 = Ui.painel(this, 22, 16);
        cor = campo(g3, "Cor da barra (#RRGGBB)", p.corBarra, InputType.TYPE_CLASS_TEXT);
        LinearLayout cores = new LinearLayout(this);
        for (final String k : CORES) {
            View v = new View(this);
            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
            gd.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            gd.setColor(Color.parseColor(k));
            gd.setStroke(Ui.dp(this, 1), Ui.BORDA);
            v.setBackground(gd);
            v.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) { cor.setText(k); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30));
            lp.rightMargin = Ui.dp(this, 10);
            cores.addView(v, lp);
        }
        g3.addView(Ui.rolagemH(this, cores));
        c.addView(g3);

        Ui.espaco(c, 20);
        c.addView(Ui.botao(this, "Salvar", new View.OnClickListener() {
            public void onClick(View v) { salvar(true); }
        }));
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);
    }

    EditText campo(LinearLayout g, String rotulo, String valor, int tipoEntrada) {
        TextView r = Ui.texto(this, rotulo, 12, Ui.TEXTO_2);
        r.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), 0, Ui.dp(this, 6));
        g.addView(r);
        EditText e = Ui.campo(this, rotulo, valor);
        e.setInputType(tipoEntrada);
        g.addView(e);
        Ui.espaco(g, 8);
        return e;
    }

    TextView opcao(LinearLayout g, String rotulo, View.OnClickListener ok) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14));
        l.setBackground(Ui.toque(this, new android.graphics.drawable.ColorDrawable(0), 16));
        l.addView(Ui.texto(this, rotulo, 15, Ui.TEXTO), new LinearLayout.LayoutParams(0, -2, 1));
        TextView v = Ui.texto(this, "", 14, Ui.ROXO);
        l.addView(v);
        l.setOnClickListener(ok);
        g.addView(l);
        return v;
    }

    void mostrarOpcoes() {
        int i = 0;
        for (int k = 0; k < ORIENTACOES.length; k++) if (ORIENTACOES[k].equals(orient)) i = k;
        orientacao.setText(ROTULOS_OR[i]);
        telaCheia.setText(cheia ? "Sim" : "Nao");
        tipo.setText("jogo".equals(tipoV) ? "Jogo" : "Aplicativo");
    }

    void atualizarIcone() {
        File f = new File(p.pasta, "icon.png");
        Bitmap bm = f.isFile() ? BitmapFactory.decodeFile(f.getAbsolutePath()) : null;
        if (bm != null) icone.setImageBitmap(bm);
        else icone.setImageDrawable(new Ui.Icone("imagem", Ui.TEXTO_2));
    }

    void trocarIcone() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(Intent.createChooser(i, "Escolha o icone"), PEDIR_ICONE); }
        catch (Throwable t) { Ui.aviso(this, "Sem seletor de imagens"); }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PEDIR_ICONE || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            InputStream in = getContentResolver().openInputStream(data.getData());
            Bitmap bm = BitmapFactory.decodeStream(in);
            in.close();
            if (bm == null) throw new Exception("imagem invalida");
            // recorta quadrado central e redimensiona para 512
            int lado = Math.min(bm.getWidth(), bm.getHeight());
            Bitmap q = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(q);
            Paint pt = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
            Rect src = new Rect((bm.getWidth() - lado) / 2, (bm.getHeight() - lado) / 2, (bm.getWidth() + lado) / 2, (bm.getHeight() + lado) / 2);
            c.drawBitmap(bm, src, new Rect(0, 0, 512, 512), pt);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            q.compress(Bitmap.CompressFormat.PNG, 100, bo);
            Arq.escrever(new File(p.pasta, "icon.png"), bo.toByteArray());
            atualizarIcone();
            Ui.aviso(this, "Icone atualizado");
        } catch (Throwable t) {
            Ui.aviso(this, "Erro: " + t.getMessage());
        }
    }

    boolean salvar(boolean sair) {
        String pk = pacote.getText().toString().trim();
        if (!Projeto.pacoteValido(pk)) {
            Ui.aviso(this, "Pacote invalido. Use algo como com.seunome.meuapp (e nao com.flowlabs.studio)");
            return false;
        }
        String cb = cor.getText().toString().trim();
        try { Color.parseColor(cb); } catch (Throwable t) { Ui.aviso(this, "Cor invalida: " + cb); return false; }
        int vc;
        try { vc = Integer.parseInt(codigo.getText().toString().trim()); } catch (Throwable t) { Ui.aviso(this, "Codigo da versao deve ser numero"); return false; }
        if (vc < 1) { Ui.aviso(this, "Codigo da versao deve ser 1 ou mais"); return false; }
        p.nome = nome.getText().toString().trim();
        if (p.nome.length() == 0) p.nome = "Meu App";
        p.pacote = pk;
        p.versao = versao.getText().toString().trim();
        if (p.versao.length() == 0) p.versao = "1.0";
        p.versaoCodigo = vc;
        p.orientacao = orient;
        p.telaCheia = cheia;
        p.corBarra = cb;
        p.tipo = tipoV;
        try {
            p.salvar();
            Ui.aviso(this, "Salvo");
            if (sair) finish();
            return true;
        } catch (Throwable t) {
            Ui.aviso(this, "Erro: " + t.getMessage());
            return false;
        }
    }
}
