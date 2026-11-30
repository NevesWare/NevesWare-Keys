package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.InputType;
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
import java.util.List;

/** Assistente de novo projeto: modelo, nome, pacote, orientacao e onde salvar. */
public class NovoProjetoActivity extends Activity {

    String modelo = "app";
    String orientacao = "retrato";
    boolean noAppProjects = false;
    boolean pacoteEditado = false;
    EditText nome, pacote;
    final List<View> cards = new ArrayList<View>();
    LinearLayout orientacoes, locais;

    String orientacaoPadrao(String m) {
        String o = Ui.prefs(this).getString("orientacaoPadrao", "auto");
        if (!o.equals("auto")) return o;
        return m.equals("jogo3d") ? "paisagem" : "retrato";
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String m = getIntent().getStringExtra("modelo");
        if (m != null) modelo = m;
        orientacao = orientacaoPadrao(modelo);
        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Ui.barraTopo(this, "Novo projeto", "Escolha o modelo e de um nome", true));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 120));
        sv.addView(c);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        c.addView(secao("MODELO"));
        for (final String[] md : Projeto.MODELOS) {
            View v = cardModelo(md);
            cards.add(v);
            c.addView(v);
        }

        c.addView(secao("PROJETO"));
        LinearLayout g = Ui.painel(this, 22, 16);
        g.addView(rotulo("Nome"));
        nome = Ui.campo(this, "Ex.: Meu App", "");
        nome.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        g.addView(nome);
        Ui.espaco(g, 12);
        g.addView(rotulo("Pacote (id unico do app)"));
        pacote = Ui.campo(this, "com.seunome.meuapp", "");
        pacote.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        g.addView(pacote);
        nome.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable e) { if (!pacoteEditado) { atualizando = true; pacote.setText(e.length() == 0 ? "" : Projeto.pacoteDe(e.toString())); atualizando = false; } }
        });
        pacote.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable e) { if (!atualizando) pacoteEditado = true; }
        });
        Ui.espaco(g, 14);
        g.addView(rotulo("Orientacao"));
        orientacoes = new LinearLayout(this);
        g.addView(orientacoes);
        Ui.espaco(g, 14);
        g.addView(rotulo("Onde salvar"));
        locais = new LinearLayout(this);
        g.addView(locais);
        c.addView(g);

        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));
        TextView criar = Ui.botao(this, "Criar projeto", new View.OnClickListener() {
            public void onClick(View v) { criar(); }
        });
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        fl.setMargins(Ui.dp(this, 18), 0, Ui.dp(this, 18), Ui.dp(this, 22));
        raiz.addView(criar, fl);
        setContentView(raiz);
        pintar();
    }

    boolean atualizando = false;

    TextView secao(String t) {
        TextView s = Ui.texto(this, t, 11, Ui.TEXTO_3);
        s.setLetterSpacing(0.15f);
        s.setPadding(Ui.dp(this, 6), Ui.dp(this, 14), 0, Ui.dp(this, 8));
        return s;
    }

    TextView rotulo(String t) {
        TextView r = Ui.texto(this, t, 12, Ui.TEXTO_2);
        r.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 6));
        return r;
    }

    View cardModelo(final String[] md) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        l.setTag(md[0]);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(md[3], Ui.TEXTO));
        int p = Ui.dp(this, 10);
        iv.setPadding(p, p, p, p);
        iv.setBackground(Ui.vidro(this, 14, Ui.VIDRO_FORTE, Ui.BORDA));
        l.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46)));
        Ui.espaco(l, 14);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.titulo(this, md[1], 15));
        tx.addView(Ui.texto(this, md[2], 12, Ui.TEXTO_2));
        l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        l.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                modelo = md[0];
                orientacao = orientacaoPadrao(modelo);
                pintar();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 10);
        l.setLayoutParams(lp);
        Ui.pressionar(l);
        return l;
    }

    void pintar() {
        for (View v : cards) {
            boolean on = modelo.equals(v.getTag());
            v.setBackground(Ui.toque(this, Ui.vidro(this, 22, on ? Ui.VIDRO_FORTE : Ui.VIDRO, on ? Ui.TEXTO : Ui.BORDA), 22));
        }
        orientacoes.removeAllViews();
        String[][] os = {{"retrato", "Retrato"}, {"paisagem", "Paisagem"}, {"auto", "Girar"}};
        for (final String[] o : os) orientacoes.addView(opcao(o[1], orientacao.equals(o[0]), new Runnable() {
            public void run() { orientacao = o[0]; pintar(); }
        }));
        locais.removeAllViews();
        locais.addView(opcao("FlowLabs", !noAppProjects, new Runnable() {
            public void run() { noAppProjects = false; pintar(); }
        }));
        locais.addView(opcao("AppProjects (AIDE)", noAppProjects, new Runnable() {
            public void run() { noAppProjects = true; pintar(); }
        }));
    }

    View opcao(String t, boolean on, final Runnable r) {
        TextView v = Ui.texto(this, t, 13, on ? Ui.TEXTO_BOTAO : Ui.TEXTO);
        v.setTypeface(Ui.FONTE_MEDIA);
        v.setGravity(Gravity.CENTER);
        v.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        v.setBackground(on ? Ui.gradiente(this, 16, Ui.DESTAQUE, Ui.DESTAQUE_2) : Ui.vidro(this, 16));
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { r.run(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.rightMargin = Ui.dp(this, 8);
        v.setLayoutParams(lp);
        return v;
    }

    void criar() {
        String n = nome.getText().toString().trim();
        if (n.length() == 0) { Ui.aviso(this, "De um nome para o projeto"); nome.requestFocus(); return; }
        String pk = pacote.getText().toString().trim();
        if (pk.length() > 0 && !Projeto.pacoteValido(pk)) { Ui.aviso(this, "Pacote invalido. Ex.: com.seunome.meuapp"); return; }
        File base = noAppProjects ? new File(Environment.getExternalStorageDirectory(), "AppProjects") : null;
        try {
            Projeto p = Projeto.criar(this, n, modelo, pk.length() > 0 ? pk : null, orientacao, base);
            if (noAppProjects) Recentes.adicionar(this, p.pasta);
            Ui.aviso(this, "Projeto criado: " + p.nome);
            Intent i = new Intent(this, ProjectActivity.class);
            i.putExtra("pasta", p.pasta.getAbsolutePath());
            startActivity(i);
            finish();
        } catch (Throwable t) {
            Ui.aviso(this, "Erro ao criar: " + t.getMessage());
        }
    }
}
