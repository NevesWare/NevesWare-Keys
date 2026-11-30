package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Configuracoes do FlowLabs Studio, por categorias (como nas configuracoes do Android / Unity / VS Code):
 * Conta, Aparencia, Editor, Acessibilidade, Notificacoes, Seguranca, Armazenamento, Projetos, Comunidade e Sobre.
 * Cada categoria abre uma pagina propria para tudo caber na tela.
 */
public class AjustesActivity extends Activity {

    SharedPreferences p;
    LinearLayout c;
    String pagina = null;
    final Handler h = new Handler();

    static final String[][] CATEGORIAS = {
            {"conta", "usuario", "Conta", "Usuario, conta na nuvem, sair"},
            {"aparencia", "paleta", "Aparencia", "Tema, efeitos de vidro, tamanho do texto"},
            {"editor", "codigo", "Editor", "Fonte, quebra de linha, salvar, girar a tela"},
            {"acessibilidade", "acessibilidade", "Acessibilidade", "Texto grande, alto contraste, menos animacao"},
            {"notificacoes", "sino", "Notificacoes", "APK pronto, erros, lembrete de backup"},
            {"seguranca", "escudo", "Seguranca e privacidade", "PIN, bloquear prints, sessao"},
            {"armazenamento", "disco", "Armazenamento e backup", "Pastas, espaco usado, backup de tudo"},
            {"projetos", "pasta", "Projetos", "Pacote e orientacao padrao, como abrir"},
            {"comunidade", "pessoas", "Comunidade", "Discord e site"},
            {"sobre", "info", "Sobre", "Versao, motor, licencas"}
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = Ui.prefs(this);
        pagina = b != null ? b.getString("pagina") : getIntent().getStringExtra("pagina");
        montar();
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        if (pagina != null) b.putString("pagina", pagina);
    }

    String tituloDe(String id) {
        for (String[] k : CATEGORIAS) if (k[0].equals(id)) return k[2];
        return "Configuracoes";
    }

    void montar() {
        Ui.aplicarTema(this);
        FrameLayout raiz = Ui.janela(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Ui.barraTopo(this, pagina == null ? "Configuracoes" : tituloDe(pagina), pagina == null ? "FlowLabs Studio " + SplashActivity.VERSAO : "Configuracoes", true));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 40));
        sv.addView(c);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);
        if (pagina == null) lista();
        else if (pagina.equals("conta")) conta();
        else if (pagina.equals("aparencia")) aparencia();
        else if (pagina.equals("editor")) editor();
        else if (pagina.equals("acessibilidade")) acessibilidade();
        else if (pagina.equals("notificacoes")) notificacoes();
        else if (pagina.equals("seguranca")) seguranca();
        else if (pagina.equals("armazenamento")) armazenamento();
        else if (pagina.equals("projetos")) projetos();
        else if (pagina.equals("comunidade")) comunidade();
        else sobre();
        Ui.entrar(c, 0);
    }

    void abrirPagina(String id) { pagina = id; montar(); }

    // ------------------------------------------------------------------ lista de categorias

    void lista() {
        LinearLayout g = grupo();
        for (final String[] k : CATEGORIAS) {
            linha(g, k[1], k[2], k[3], new Runnable() {
                public void run() { abrirPagina(k[0]); }
            });
        }
        c.addView(g);
        Ui.espaco(c, 22);
        TextView dir = Ui.centro(Ui.texto(this, "FlowLabs Studio " + SplashActivity.VERSAO + "\n" + SplashActivity.direitos(), 11, Ui.TEXTO_3));
        c.addView(dir);
    }

    // ------------------------------------------------------------------ paginas

    void conta() {
        LinearLayout perfil = Ui.painel(this, 26, 20);
        perfil.setGravity(Gravity.CENTER_HORIZONTAL);
        String nome = LoginActivity.nome(this);
        TextView av = Ui.titulo(this, nome.length() > 0 ? nome.substring(0, 1).toUpperCase() : "?", 28);
        av.setGravity(Gravity.CENTER);
        av.setTextColor(Ui.TEXTO_BOTAO);
        av.setBackground(Ui.gradiente(this, 36, Ui.DESTAQUE, Ui.DESTAQUE_2));
        perfil.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 72)));
        Ui.espaco(perfil, 10);
        perfil.addView(Ui.centro(Ui.titulo(this, nome, 19)));
        perfil.addView(Ui.centro(Ui.texto(this, "Conta local neste celular", 12, Ui.TEXTO_2)));
        c.addView(perfil);
        secao("CONTA");
        LinearLayout g = grupo();
        opcao(g, "Criar conta na nuvem", "Em breve", new Runnable() {
            public void run() { ComunidadeActivity.abrir(AjustesActivity.this, "cadastro"); }
        });
        chave(g, "Manter conectado", "Entra direto ao abrir o app", "manter", true);
        opcao(g, "Sair da conta", null, new Runnable() {
            public void run() {
                Ui.confirmar(AjustesActivity.this, "Sair da conta?", "Voce vai precisar entrar de novo.", "Sair", new Runnable() {
                    public void run() { LoginActivity.sair(AjustesActivity.this); }
                });
            }
        });
        c.addView(g);
    }

    void aparencia() {
        secao("TEMA");
        LinearLayout temas = new LinearLayout(this);
        temas.addView(tema("preto", "Preto", 0xFF050505, 0xFFFFFFFF));
        Ui.espaco(temas, 10);
        temas.addView(tema("branco", "Branco", 0xFFF4F4F4, 0xFF111111));
        Ui.espaco(temas, 10);
        temas.addView(tema("roxo", "Glass roxo", 0xFF151038, 0xFF8B7CFF));
        c.addView(temas);
        secao("INTERFACE");
        LinearLayout g = grupo();
        chave(g, "Efeitos de vidro", "Desfoque real no Android 12+", "efeitos", true);
        chave(g, "Animacoes", "Telas entrando, botoes que encolhem", "animacoes", true);
        final float esc = p.getFloat("escalaTexto", 1f);
        opcao(g, "Tamanho do texto", nomeEscala(esc), new Runnable() {
            public void run() {
                final float[] v = {0.9f, 1f, 1.15f, 1.3f};
                Ui.escolher(AjustesActivity.this, "Tamanho do texto", new String[]{"Pequeno", "Normal", "Grande", "Muito grande"}, new Ui.Escolha() {
                    public void ok(int i) { p.edit().putFloat("escalaTexto", v[i]).apply(); montar(); }
                });
            }
        });
        c.addView(g);
        dica("O tema tambem muda os editores visuais (cena, layouts e pixel art).");
    }

    String nomeEscala(float e) { return e < 0.95f ? "Pequeno" : e < 1.1f ? "Normal" : e < 1.25f ? "Grande" : "Muito grande"; }

    void editor() {
        secao("EDITOR DE CODIGO");
        LinearLayout g = grupo();
        final SharedPreferences ed = getSharedPreferences("editor", MODE_PRIVATE);
        opcao(g, "Tamanho da fonte", (int) ed.getFloat("fonte", 14) + " sp", new Runnable() {
            public void run() {
                final String[] t = {"11", "12", "13", "14", "15", "16", "18", "20"};
                Ui.escolher(AjustesActivity.this, "Tamanho da fonte", t, new Ui.Escolha() {
                    public void ok(int i) { ed.edit().putFloat("fonte", Float.parseFloat(t[i])).apply(); montar(); }
                });
            }
        });
        final boolean q = ed.getBoolean("quebra", false);
        opcao(g, "Quebra de linha", q ? "Ligada" : "Desligada", new Runnable() {
            public void run() { ed.edit().putBoolean("quebra", !q).apply(); montar(); }
        });
        chave(g, "Salvamento automatico", "Salva 1 s depois de parar de digitar", "autosalvar", true);
        c.addView(g);
        secao("EDITORES VISUAIS (CENA, LAYOUT, PIXEL ART)");
        g = grupo();
        final String or = p.getString("orientacaoEditor", "auto");
        opcao(g, "Orientacao da tela", or.equals("retrato") ? "Sempre em pe" : or.equals("paisagem") ? "Sempre deitado" : "Gira com o celular (ou pelo botao do editor)", new Runnable() {
            public void run() {
                final String[] v = {"auto", "retrato", "paisagem"};
                Ui.escolher(AjustesActivity.this, "Orientacao dos editores", new String[]{"Automatica", "Sempre em pe (retrato)", "Sempre deitado (paisagem)"}, new Ui.Escolha() {
                    public void ok(int i) { p.edit().putString("orientacaoEditor", v[i]).apply(); montar(); }
                });
            }
        });
        chave(g, "Abrir jogos direto no editor de cena", "Pula a tela do projeto", "abrirDireto", false);
        c.addView(g);
    }

    void acessibilidade() {
        LinearLayout g = grupo();
        final boolean grande = p.getFloat("escalaTexto", 1f) >= 1.15f;
        opcao(g, "Texto grande", grande ? "Ligado" : "Desligado", new Runnable() {
            public void run() { p.edit().putFloat("escalaTexto", grande ? 1f : 1.25f).apply(); montar(); }
        });
        chave(g, "Alto contraste", "Textos e bordas mais fortes", "altoContraste", false);
        final boolean anim = p.getBoolean("animacoes", true);
        opcao(g, "Reduzir movimento", anim ? "Desligado" : "Ligado · sem animacoes", new Runnable() {
            public void run() { p.edit().putBoolean("animacoes", !anim).apply(); montar(); }
        });
        chave(g, "Vibrar ao tocar", "Resposta leve em cada botao", "vibrarToque", false);
        chave(g, "Confirmar antes de apagar", "Pergunta antes de apagar arquivos e projetos", "confirmarApagar", true);
        c.addView(g);
        dica("Os botoes tem nome para leitores de tela (TalkBack). Os icones seguem o mesmo desenho em todo o app: lapis = editar, brilho = IA, robo = APK, mapa = estrutura.");
    }

    void notificacoes() {
        LinearLayout g = grupo();
        chave(g, "Permitir notificacoes", null, "notificacoes", true);
        c.addView(g);
        if (!p.getBoolean("notificacoes", true)) { dica("Ligue para receber avisos quando o APK ficar pronto."); return; }
        secao("AVISAR QUANDO");
        g = grupo();
        chave(g, "O APK ficar pronto", "Toque na notificacao para instalar", "notifApk", true);
        chave(g, "Der erro ao compilar", null, "notifErro", true);
        chave(g, "Som e vibracao", null, "notifSom", true);
        c.addView(g);
        secao("BACKUP");
        g = grupo();
        chave(g, "Lembrete de backup", "Seus projetos ficam so no celular", "lembreteBackup", true);
        final int dias = p.getInt("diasBackup", 7);
        opcao(g, "Lembrar a cada", dias + " dias", new Runnable() {
            public void run() {
                final int[] v = {3, 7, 14, 30};
                Ui.escolher(AjustesActivity.this, "Lembrar a cada", new String[]{"3 dias", "7 dias", "14 dias", "30 dias"}, new Ui.Escolha() {
                    public void ok(int i) { p.edit().putInt("diasBackup", v[i]).apply(); montar(); }
                });
            }
        });
        opcao(g, "Testar notificacao", null, new Runnable() {
            public void run() { Notificacoes.mostrar(AjustesActivity.this, 9, "FlowLabs Studio", "As notificacoes estao funcionando.", null); }
        });
        c.addView(g);
    }

    void seguranca() {
        secao("BLOQUEIO");
        LinearLayout g = grupo();
        final boolean tem = Seguranca.temPin(this);
        if (!tem) {
            opcao(g, "Criar PIN", "Protege o app e os projetos neste celular", new Runnable() {
                public void run() { Seguranca.definir(AjustesActivity.this, new Runnable() { public void run() { p.edit().putBoolean("pinAoAbrir", true).apply(); montar(); } }); }
            });
        } else {
            chave(g, "Pedir PIN ao abrir o app", null, "pinAoAbrir", true);
            chave(g, "Pedir PIN para apagar projetos", null, "pinApagar", false);
            opcao(g, "Trocar PIN", null, new Runnable() {
                public void run() {
                    Seguranca.teclado(AjustesActivity.this, "PIN atual", null, false, new Seguranca.Resultado() {
                        public void ok(String pin) {
                            if (!Seguranca.confere(AjustesActivity.this, pin)) { Ui.aviso(AjustesActivity.this, "PIN errado"); return; }
                            Seguranca.definir(AjustesActivity.this, null);
                        }
                    });
                }
            });
            opcao(g, "Remover PIN", null, new Runnable() {
                public void run() {
                    Seguranca.teclado(AjustesActivity.this, "PIN atual", "para remover", false, new Seguranca.Resultado() {
                        public void ok(String pin) {
                            if (!Seguranca.confere(AjustesActivity.this, pin)) { Ui.aviso(AjustesActivity.this, "PIN errado"); return; }
                            Seguranca.salvarPin(AjustesActivity.this, null);
                            Ui.aviso(AjustesActivity.this, "PIN removido");
                            montar();
                        }
                    });
                }
            });
        }
        c.addView(g);
        secao("PRIVACIDADE");
        g = grupo();
        chave(g, "Bloquear prints e gravacao de tela", "O conteudo do Studio nao aparece em capturas", "bloquearCaptura", false);
        chave(g, "Manter conectado", "Desligado: pede usuario e senha toda vez", "manter", true);
        c.addView(g);
        dica("Tudo fica so neste celular: o Studio nao envia seus projetos para a internet. O zip so sai quando voce compartilha.");
    }

    void armazenamento() {
        secao("PASTAS");
        LinearLayout g = grupo();
        opcao(g, "Projetos", Arq.projetos(this).getAbsolutePath(), null);
        opcao(g, "Zips exportados", Arq.zips(this).getAbsolutePath(), null);
        opcao(g, "APKs gerados", Arq.apks(this).getAbsolutePath(), null);
        c.addView(g);
        secao("ESPACO USADO");
        final LinearLayout esp = grupo();
        final TextView calc = Ui.texto(this, "Calculando...", 13, Ui.TEXTO_2);
        calc.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        esp.addView(calc);
        c.addView(esp);
        new Thread(new Runnable() {
            public void run() {
                final long pr = tamanho(Arq.projetos(AjustesActivity.this)), zi = tamanho(Arq.zips(AjustesActivity.this)), ap = tamanho(Arq.apks(AjustesActivity.this)), ca = tamanho(getCacheDir());
                h.post(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        calc.setText("Projetos: " + Arq.tamanho(pr) + "\nZips e backups: " + Arq.tamanho(zi) + "\nAPKs: " + Arq.tamanho(ap) + "\nCache: " + Arq.tamanho(ca));
                    }
                });
            }
        }).start();
        secao("BACKUP");
        g = grupo();
        long ult = p.getLong("ultimoBackup", 0);
        opcao(g, "Fazer backup de todos os projetos", ult > 0 ? "Ultimo: " + new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).format(new Date(ult)) : "Gera um zip de cada projeto em /FlowLabs/zips/backup", new Runnable() {
            public void run() { backupTudo(); }
        });
        opcao(g, "Backup da chave de assinatura", "Guarde: sem ela nao da para atualizar o app instalado", new Runnable() {
            public void run() {
                try {
                    File z = new File(Arq.zips(AjustesActivity.this), "chave_assinatura_backup.zip");
                    Arq.zipar(Arq.assinatura(AjustesActivity.this), z);
                    ProjectActivity.compartilharArquivo(AjustesActivity.this, z);
                } catch (Throwable t) { Ui.aviso(AjustesActivity.this, "Erro: " + t.getMessage()); }
            }
        });
        c.addView(g);
        secao("LIMPEZA");
        g = grupo();
        opcao(g, "Limpar backups automaticos", "/FlowLabs/zips/backup", new Runnable() {
            public void run() {
                Ui.confirmar(AjustesActivity.this, "Apagar os backups?", "Backups feitos antes de importar zips e apagar projetos.", "Apagar", new Runnable() {
                    public void run() { Arq.apagar(new File(Arq.zips(AjustesActivity.this), "backup")); Ui.aviso(AjustesActivity.this, "Backups apagados"); montar(); }
                });
            }
        });
        opcao(g, "Limpar cache", "Arquivos temporarios do app", new Runnable() {
            public void run() { File[] fs = getCacheDir().listFiles(); if (fs != null) for (File f : fs) Arq.apagar(f); Ui.aviso(AjustesActivity.this, "Cache limpo"); montar(); }
        });
        opcao(g, "Limpar lista de pastas abertas", "As pastas continuam no celular", new Runnable() {
            public void run() { for (File f : Recentes.lista(AjustesActivity.this)) Recentes.remover(AjustesActivity.this, f); Ui.aviso(AjustesActivity.this, "Lista limpa"); }
        });
        c.addView(g);
    }

    static long tamanho(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long t = 0;
        File[] fs = f.listFiles();
        if (fs != null) for (File x : fs) t += tamanho(x);
        return t;
    }

    void backupTudo() {
        Ui.aviso(this, "Fazendo backup...");
        new Thread(new Runnable() {
            public void run() {
                int n = 0;
                String erro = null;
                try {
                    File dir = new File(Arq.zips(AjustesActivity.this), "backup");
                    dir.mkdirs();
                    String data = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.ROOT).format(new Date());
                    File[] fs = Arq.projetos(AjustesActivity.this).listFiles();
                    if (fs != null) for (File f : fs) {
                        if (!f.isDirectory() || f.getName().startsWith(".")) continue;
                        Arq.zipar(f, new File(dir, f.getName() + "_" + data + ".zip"));
                        n++;
                    }
                } catch (Throwable t) { erro = t.getMessage(); }
                final int total = n;
                final String e = erro;
                h.post(new Runnable() {
                    public void run() {
                        if (e != null) { Ui.aviso(AjustesActivity.this, "Erro: " + e); return; }
                        p.edit().putLong("ultimoBackup", System.currentTimeMillis()).apply();
                        Ui.aviso(AjustesActivity.this, total + " projeto(s) salvos em /FlowLabs/zips/backup");
                        if (!isFinishing()) montar();
                    }
                });
            }
        }).start();
    }

    void projetos() {
        LinearLayout g = grupo();
        final String pre = p.getString("prefixoPacote", "com.flowlabs");
        opcao(g, "Comeco do pacote", pre + ".meuapp", new Runnable() {
            public void run() {
                Ui.pedirTexto(AjustesActivity.this, "Comeco do pacote", "ex.: com.seunome", pre, new Ui.Texto() {
                    public void ok(String s) {
                        s = s.trim().toLowerCase(Locale.ROOT);
                        if (!Projeto.pacoteValido(s + ".app")) { Ui.aviso(AjustesActivity.this, "Pacote invalido. Ex.: com.seunome"); return; }
                        p.edit().putString("prefixoPacote", s).apply();
                        montar();
                    }
                });
            }
        });
        final String or = p.getString("orientacaoPadrao", "auto");
        opcao(g, "Orientacao de apps novos", or.equals("auto") ? "Retrato (jogo 3D: paisagem)" : or.equals("retrato") ? "Retrato" : "Paisagem", new Runnable() {
            public void run() {
                final String[] v = {"auto", "retrato", "paisagem"};
                Ui.escolher(AjustesActivity.this, "Orientacao padrao", new String[]{"Automatica pelo modelo", "Retrato", "Paisagem"}, new Ui.Escolha() {
                    public void ok(int i) { p.edit().putString("orientacaoPadrao", v[i]).apply(); montar(); }
                });
            }
        });
        chave(g, "Abrir jogos direto no editor de cena", "Pula a tela do projeto", "abrirDireto", false);
        c.addView(g);
        dica("Projetos do AIDE (AppProjects) continuam abrindo pela opcao Abrir pasta.");
    }

    void comunidade() {
        LinearLayout g = grupo();
        linha(g, "discord", "Discord", "Em breve", new Runnable() {
            public void run() { ComunidadeActivity.abrir(AjustesActivity.this, "discord"); }
        });
        linha(g, "site", "Site", ComunidadeActivity.SITE, new Runnable() {
            public void run() { ComunidadeActivity.abrir(AjustesActivity.this, "site"); }
        });
        c.addView(g);
    }

    void sobre() {
        LinearLayout sobre = Ui.painel(this, 22, 20);
        sobre.setGravity(Gravity.CENTER_HORIZONTAL);
        sobre.addView(new Logo(this, Ui.TEXTO), new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 64)));
        Ui.espaco(sobre, 12);
        sobre.addView(Ui.centro(Ui.titulo(this, "FlowLabs Studio " + SplashActivity.VERSAO, 17)));
        sobre.addView(Ui.centro(Ui.texto(this, "Engine de jogos 2D/3D, apps e sites no celular", 12, Ui.TEXTO_2)));
        Ui.espaco(sobre, 10);
        sobre.addView(Ui.centro(Ui.texto(this, SplashActivity.direitos(), 11, Ui.TEXTO_3)));
        c.addView(sobre);
        secao("COMPONENTES");
        LinearLayout g = grupo();
        opcao(g, "Motor Flow", "flow.js (2D, 3D, telas XML, fisica, comportamentos)", null);
        opcao(g, "three.js 0.149", "Licenca MIT · js/lib/THREE-LICENSE.txt", null);
        opcao(g, "Compilador de APK", "Sem Gradle: reempacota e assina v1 no celular", null);
        c.addView(g);
    }

    // ------------------------------------------------------------------ pecas

    void secao(String t) {
        TextView s = Ui.texto(this, t, 11, Ui.TEXTO_3);
        s.setLetterSpacing(0.15f);
        s.setPadding(Ui.dp(this, 6), Ui.dp(this, 18), 0, Ui.dp(this, 8));
        c.addView(s);
    }

    void dica(String t) {
        TextView d = Ui.centro(Ui.texto(this, t, 12, Ui.TEXTO_3));
        d.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12), 0);
        c.addView(d);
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
        l.addView(Ui.centro(Ui.texto(this, nome + (on ? " ✓" : ""), 12, Ui.TEXTO)));
        l.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                p.edit().putString("tema", id).apply();
                montar();
                Ui.aviso(AjustesActivity.this, "Tema aplicado");
            }
        });
        l.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        return l;
    }

    /** Linha com icone (lista de categorias). */
    void linha(LinearLayout g, String ic, String titulo, String det, final Runnable r) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        l.setBackground(Ui.toque(this, new android.graphics.drawable.ColorDrawable(0), 18));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(new Ui.Icone(ic, Ui.TEXTO));
        int pd = Ui.dp(this, 8);
        iv.setPadding(pd, pd, pd, pd);
        iv.setBackground(Ui.vidro(this, 12, Ui.VIDRO_FORTE, 0));
        l.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));
        Ui.espaco(l, 14);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.texto(this, titulo, 15, Ui.TEXTO));
        if (det != null) {
            TextView d = Ui.texto(this, det, 12, Ui.TEXTO_2);
            d.setSingleLine(true);
            d.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tx.addView(d);
        }
        l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView seta = new ImageView(this);
        seta.setImageDrawable(new Ui.Icone("frente", Ui.TEXTO_3));
        l.addView(seta, new LinearLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, 16)));
        l.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { r.run(); }
        });
        g.addView(l);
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

    /** Linha com interruptor (liga/desliga). */
    void chave(LinearLayout g, String titulo, String det, final String k, boolean padrao) {
        final boolean v = p.getBoolean(k, padrao);
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        l.setBackground(Ui.toque(this, new android.graphics.drawable.ColorDrawable(0), 18));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.texto(this, titulo, 15, Ui.TEXTO));
        if (det != null) {
            TextView d = Ui.texto(this, det, 12, Ui.TEXTO_2);
            tx.addView(d);
        }
        l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        Ui.espaco(l, 10);
        View sw = new View(this);
        android.graphics.drawable.GradientDrawable trilho = new android.graphics.drawable.GradientDrawable();
        trilho.setCornerRadius(Ui.dp(this, 14));
        trilho.setColor(v ? Ui.DESTAQUE : Ui.VIDRO_FORTE);
        android.graphics.drawable.GradientDrawable bola = new android.graphics.drawable.GradientDrawable();
        bola.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        bola.setColor(v ? Ui.TEXTO_BOTAO : Ui.TEXTO);
        android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{trilho, bola});
        int m = Ui.dp(this, 4), d = Ui.dp(this, 20);
        if (v) ld.setLayerInset(1, Ui.dp(this, 46) - d - m, m, m, m); else ld.setLayerInset(1, m, m, Ui.dp(this, 46) - d - m, m);
        sw.setBackground(ld);
        l.addView(sw, new LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 28)));
        l.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { p.edit().putBoolean(k, !v).apply(); montar(); }
        });
        g.addView(l);
    }

    @Override
    public void onBackPressed() {
        if (pagina != null && getIntent().getStringExtra("pagina") == null) { pagina = null; montar(); return; }
        if (pagina != null) { pagina = null; getIntent().removeExtra("pagina"); montar(); return; }
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }
}
