package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/** Configuracoes do FlowLabs Studio (tema, editor, efeitos, conta, pastas, sobre). */
public class AjustesActivity extends Activity {

    SharedPreferences p;
    LinearLayout c;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = Ui.prefs(this);
        montar();
    }

    void montar() {
        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Ui.barraTopo(this, "Configuracoes", "FlowLabs Studio " + SplashActivity.VERSAO, true));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 40));
        sv.addView(c);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);

        // ---------- aparencia ----------
        secao("APARENCIA");
        LinearLayout temas = new LinearLayout(this);
        temas.addView(tema("preto", "Preto", 0xFF050505, 0xFFFFFFFF));
        Ui.espaco(temas, 10);
        temas.addView(tema("branco", "Branco", 0xFFF4F4F4, 0xFF111111));
        Ui.espaco(temas, 10);
        temas.addView(tema("roxo", "Glass roxo", 0xFF151038, 0xFF8B7CFF));
        c.addView(temas);
        Ui.espaco(c, 10);
        LinearLayout g = grupo();
        chave(g, "Efeitos de vidro e animacoes", "Desfoque real no Android 12+", "efeitos", true);
        c.addView(g);

        // ---------- editor ----------
        secao("EDITOR DE CODIGO");
        g = grupo();
        final SharedPreferences ed = getSharedPreferences("editor", MODE_PRIVATE);
        opcao(g, "Tamanho da fonte", (int) ed.getFloat("fonte", 14) + " sp", new Runnable() {
            public void run() {
                final String[] t = {"11", "12", "13", "14", "15", "16", "18", "20"};
                Ui.escolher(AjustesActivity.this, "Tamanho da fonte", t, new Ui.Escolha() {
                    public void ok(int i) { ed.edit().putFloat("fonte", Float.parseFloat(t[i])).apply(); recriar(); }
                });
            }
        });
        final boolean q = ed.getBoolean("quebra", false);
        opcao(g, "Quebra de linha", q ? "Ligada" : "Desligada", new Runnable() {
            public void run() { ed.edit().putBoolean("quebra", !q).apply(); recriar(); }
        });
        chave(g, "Salvamento automatico", "Salva 1 s depois de parar de digitar", "autosalvar", true);
        c.addView(g);

        // ---------- projetos ----------
        secao("PROJETOS E ARQUIVOS");
        g = grupo();
        opcao(g, "Pasta dos projetos", Arq.projetos(this).getAbsolutePath(), null);
        opcao(g, "Zips exportados", Arq.zips(this).getAbsolutePath(), null);
        opcao(g, "APKs gerados", Arq.apks(this).getAbsolutePath(), null);
        opcao(g, "Fazer backup da chave de assinatura", "Gera um zip de /FlowLabs/.assinatura", new Runnable() {
            public void run() {
                try {
                    File z = new File(Arq.zips(AjustesActivity.this), "chave_assinatura_backup.zip");
                    Arq.zipar(Arq.assinatura(AjustesActivity.this), z);
                    ProjectActivity.compartilharArquivo(AjustesActivity.this, z);
                } catch (Throwable t) { Ui.aviso(AjustesActivity.this, "Erro: " + t.getMessage()); }
            }
        });
        opcao(g, "Limpar backups automaticos", "/FlowLabs/zips/backup", new Runnable() {
            public void run() {
                Ui.confirmar(AjustesActivity.this, "Apagar os backups?", "Backups feitos antes de importar zips.", "Apagar", new Runnable() {
                    public void run() { Arq.apagar(new File(Arq.zips(AjustesActivity.this), "backup")); Ui.aviso(AjustesActivity.this, "Backups apagados"); }
                });
            }
        });
        opcao(g, "Limpar lista de pastas abertas", null, new Runnable() {
            public void run() { for (File f : Recentes.lista(AjustesActivity.this)) Recentes.remover(AjustesActivity.this, f); Ui.aviso(AjustesActivity.this, "Lista limpa"); }
        });
        c.addView(g);

        // ---------- conta ----------
        secao("CONTA");
        g = grupo();
        opcao(g, "Usuario", LoginActivity.nome(this) + " (conta local)", null);
        opcao(g, "Criar conta na nuvem", "Em breve", new Runnable() {
            public void run() { ComunidadeActivity.abrir(AjustesActivity.this, "cadastro"); }
        });
        opcao(g, "Sair da conta", null, new Runnable() {
            public void run() {
                Ui.confirmar(AjustesActivity.this, "Sair da conta?", "Voce vai precisar entrar de novo.", "Sair", new Runnable() {
                    public void run() { LoginActivity.sair(AjustesActivity.this); }
                });
            }
        });
        c.addView(g);

        // ---------- comunidade ----------
        secao("COMUNIDADE");
        g = grupo();
        opcao(g, "Discord", "Em breve", new Runnable() {
            public void run() { ComunidadeActivity.abrir(AjustesActivity.this, "discord"); }
        });
        opcao(g, "Site", ComunidadeActivity.SITE, new Runnable() {
            public void run() { ComunidadeActivity.abrir(AjustesActivity.this, "site"); }
        });
        c.addView(g);

        // ---------- sobre ----------
        secao("SOBRE");
        LinearLayout sobre = Ui.painel(this, 22, 18);
        sobre.setGravity(Gravity.CENTER_HORIZONTAL);
        sobre.addView(new Logo(this, Ui.TEXTO), new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56)));
        Ui.espaco(sobre, 10);
        sobre.addView(Ui.titulo(this, "FlowLabs Studio " + SplashActivity.VERSAO, 16));
        TextView d = Ui.texto(this, "Apps e jogos 2D/3D no celular · motor Flow " + "2.1", 12, Ui.TEXTO_2);
        d.setGravity(Gravity.CENTER);
        sobre.addView(d);
        Ui.espaco(sobre, 8);
        TextView dir = Ui.texto(this, SplashActivity.direitos(), 11, Ui.TEXTO_3);
        dir.setGravity(Gravity.CENTER);
        sobre.addView(dir);
        c.addView(sobre);
    }

    void recriar() { montar(); }

    void secao(String t) {
        TextView s = Ui.texto(this, t, 11, Ui.TEXTO_3);
        s.setLetterSpacing(0.15f);
        s.setPadding(Ui.dp(this, 6), Ui.dp(this, 18), 0, Ui.dp(this, 8));
        c.addView(s);
    }

    LinearLayout grupo() {
        LinearLayout g = Ui.painel(this, 22, 4);
        g.setElevation(0);
        return g;
    }

    View tema(final String id, String nome, int fundo, int frente) {
        boolean on = Ui.TEMA.equals(id);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 12));
        l.setBackground(Ui.toque(this, Ui.vidro(this, 20, on ? Ui.VIDRO_FORTE : Ui.VIDRO, on ? Ui.TEXTO : Ui.BORDA), 20));
        Logo lg = new Logo(this, frente);
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(fundo);
        gd.setCornerRadius(Ui.dp(this, 14));
        gd.setStroke(1, 0x33888888);
        lg.setBackground(gd);
        int pd = Ui.dp(this, 6);
        lg.setPadding(pd, pd, pd, pd);
        l.addView(lg, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        Ui.espaco(l, 8);
        l.addView(Ui.texto(this, nome + (on ? " ✓" : ""), 12, Ui.TEXTO));
        l.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                p.edit().putString("tema", id).apply();
                Ui.aplicarTema(AjustesActivity.this);
                montar();
                Ui.aviso(AjustesActivity.this, "Tema aplicado");
            }
        });
        l.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        return l;
    }

    void opcao(LinearLayout g, String titulo, String det, final Runnable r) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 12), Ui.dp(this, 13));
        l.setBackground(Ui.toque(this, new android.graphics.drawable.ColorDrawable(0), 18));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.texto(this, titulo, 15, Ui.TEXTO));
        if (det != null) {
            TextView d = Ui.texto(this, det, 12, Ui.TEXTO_2);
            d.setSingleLine(true);
            d.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            tx.addView(d);
        }
        l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        if (r != null) {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(new Ui.Icone("frente", Ui.TEXTO_3));
            l.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
            l.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { r.run(); }
            });
        }
        g.addView(l);
    }

    void chave(LinearLayout g, String titulo, String det, final String k, boolean padrao) {
        final boolean v = p.getBoolean(k, padrao);
        opcao(g, titulo, (v ? "Ligado" : "Desligado") + (det != null ? " · " + det : ""), new Runnable() {
            public void run() { p.edit().putBoolean(k, !v).apply(); Ui.aplicarTema(AjustesActivity.this); montar(); }
        });
    }

    @Override
    public void onBackPressed() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }
}
