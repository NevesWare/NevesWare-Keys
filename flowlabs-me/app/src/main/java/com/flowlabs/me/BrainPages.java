package com.flowlabs.me;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/** Aba "Cérebro": personalidade, humor, memória, aprendizado e IA online. */
public final class BrainPages {
    private BrainPages() {}

    private static final String[] PRESETS = {"flowlabs", "mordomo", "parceira", "zen", "caotico"};
    private static final String[] PRESET_NAMES = {"Flow Labs (padrão)", "Mordomo", "Parceira", "Zen", "Caótico"};

    private static int presetIndex(String id) {
        for (int i = 0; i < PRESETS.length; i++) if (PRESETS[i].equals(id)) return i;
        return 0;
    }

    private static View bar(MainActivity a, String label, float v, int color) {
        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 4), Ui.dp(a, 6), Ui.dp(a, 4), Ui.dp(a, 6));
        LinearLayout head = Ui.row(a);
        head.addView(Ui.text(a, label, 14, Ui.WHITE, false), new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(Ui.text(a, Math.round(v * 100) + "%", 13, Ui.MUTED, false));
        col.addView(head);
        FrameLayout track = new FrameLayout(a);
        GradientDrawable tg = new GradientDrawable();
        tg.setColor(0x1FFFFFFF);
        tg.setCornerRadius(Ui.dp(a, 4));
        track.setBackground(tg);
        View fillv = new View(a);
        GradientDrawable fg = new GradientDrawable();
        fg.setColor(color);
        fg.setCornerRadius(Ui.dp(a, 4));
        fillv.setBackground(fg);
        track.addView(fillv, new FrameLayout.LayoutParams(0, -1));
        final View fv = fillv;
        final float val = Math.max(0.02f, Math.min(1f, v));
        track.post(new Runnable() {
            @Override public void run() {
                View p = (View) fv.getParent();
                fv.getLayoutParams().width = (int) (p.getWidth() * val);
                fv.requestLayout();
            }
        });
        col.addView(track, new LinearLayout.LayoutParams(-1, Ui.dp(a, 8)));
        return col;
    }

    public static View brain(final MainActivity a) {
        final Store s = Store.get(a);
        final Brain brain = Brain.get(a);
        final MoodEngine mood = MoodEngine.get(a);
        LinearLayout col = Ui.column(a);

        // humor agora
        LinearLayout moodCard = Ui.card(a);
        moodCard.addView(Ui.text(a, "Humor agora: " + mood.describe(), 18, Ui.WHITE, true));
        TextView ms = Ui.text(a, "Muda com o que acontece: elogios, broncas, cutucadas, horário e tempo sem atenção.", 13, Ui.MUTED, false);
        ms.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 8));
        moodCard.addView(ms);
        moodCard.addView(bar(a, "Alegria", mood.joy, 0xFF7CF5B5));
        moodCard.addView(bar(a, "Irritação", mood.anger, 0xFFFF6B6B));
        moodCard.addView(bar(a, "Energia", mood.energy, 0xFFFFE08A));
        moodCard.addView(bar(a, "Carinho por você", mood.affection, 0xFFFF6FB5));
        col.addView(moodCard);

        // personalidade
        col.addView(Ui.section(a, "Personalidade"));
        LinearLayout pers = Ui.card(a);
        pers.addView(RobotPages.chips(a, PRESET_NAMES, presetIndex(s.preset()), new RobotPages.OnPick() {
            @Override public void pick(int i) {
                s.applyPreset(PRESETS[i]);
                MainActivity.notifyRobot();
                a.refresh();
            }
        }));
        TextView pd = Ui.text(a, presetDescription(s.preset()), 13, Ui.MUTED, false);
        pd.setPadding(Ui.dp(a, 4), Ui.dp(a, 12), 0, Ui.dp(a, 6));
        pers.addView(pd);
        pers.addView(slider(a, "Humor (piadas e zoeira)", "p_humor", s.humor()));
        pers.addView(slider(a, "Sarcasmo / deboche", "p_sarcasm", s.sarcasm()));
        pers.addView(slider(a, "Irritabilidade (brabeza)", "p_temper", s.temper()));
        pers.addView(slider(a, "Pegadinhas", "p_prank", s.prankRate()));
        pers.addView(slider(a, "Tagarelice (fala sozinho)", "p_chatty", s.chatty()));
        pers.addView(Ui.switchRow(a, "Pegadinhas ligadas", "Apagão falso, tela bugada, fuga, susto, imitação...", s.pranksOn(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("pranks_on", on); }
        }));
        pers.addView(Ui.switchRow(a, "Falar formal", "Estilo mordomo: \"Pois não, senhor.\"", s.formal(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("p_formal", on); }
        }));
        col.addView(pers);

        // memória
        col.addView(Ui.section(a, "Memória e aprendizado"));
        LinearLayout mem = Ui.card(a);
        mem.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 4));
        final List<String> facts = brain.facts();
        mem.addView(Ui.listRow(a, "user", Ui.WHITE, "O que ele sabe sobre você", facts.size() + " fatos", new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.push("Sobre você", "O que " + s.robotName() + " aprendeu", new MainActivity.Builder() {
                    @Override public View build() { return factsPage(a); }
                });
            }
        }));
        mem.addView(Ui.divider(a));
        mem.addView(Ui.listRow(a, "chat", Ui.WHITE, "Respostas ensinadas", brain.pairs("teach").size() + " respostas", new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.push("Respostas ensinadas", "Quando você fala X, ele responde Y", new MainActivity.Builder() {
                    @Override public View build() { return pairsPage(a, "teach"); }
                });
            }
        }));
        mem.addView(Ui.divider(a));
        mem.addView(Ui.listRow(a, "spark", Ui.WHITE, "Atalhos ensinados", brain.pairs("macros").size() + " atalhos", new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.push("Atalhos", "Quando você fala X, ele faz Y", new MainActivity.Builder() {
                    @Override public View build() { return pairsPage(a, "macros"); }
                });
            }
        }));
        mem.addView(Ui.divider(a));
        mem.addView(Ui.listRow(a, "apps", Ui.WHITE, "Apps que você mais usa", "Ele observa para te conhecer", new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.push("Seus apps", "Tempo total em cada app", new MainActivity.Builder() {
                    @Override public View build() { return appsPage(a); }
                });
            }
        }));
        mem.addView(Ui.divider(a));
        mem.addView(Ui.listRow(a, "brain", Ui.WHITE, "Aprendizado por reforço", "O que ele aprendeu que você gosta ou não", new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.push("Reforço", "Elogios aumentam, broncas diminuem", new MainActivity.Builder() {
                    @Override public View build() { return rlPage(a); }
                });
            }
        }));
        mem.addView(Ui.divider(a));
        mem.addView(Ui.listRow(a, "info", Ui.WHITE, "Como ensinar", "Exemplos de frases", new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.push("Como ensinar", null, new MainActivity.Builder() {
                    @Override public View build() { return howToPage(a); }
                });
            }
        }));
        col.addView(mem);

        LinearLayout memBtns = Ui.row(a);
        memBtns.addView(Ui.ghost(a, "Exportar memória", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_SEND).setType("application/json")
                        .putExtra(Intent.EXTRA_SUBJECT, "Memória do " + s.robotName())
                        .putExtra(Intent.EXTRA_TEXT, brain.exportJson());
                a.startActivity(Intent.createChooser(i, "Exportar memória"));
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        View gap = new View(a);
        memBtns.addView(gap, Ui.lp(Ui.dp(a, 10), 1));
        memBtns.addView(Ui.ghost(a, "Apagar memória", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.confirm(a, "Apagar toda a memória?", "Ele vai esquecer tudo que aprendeu com você. Não dá para desfazer.", "Apagar", new Runnable() {
                    @Override public void run() { brain.wipe(); Ui.toast(a, "Memória apagada."); a.refresh(); }
                });
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(memBtns, Ui.matchWrap(a, 12));

        // ouvir
        col.addView(Ui.section(a, "Audição"));
        LinearLayout ear = Ui.card(a);
        ear.addView(Ui.switchRow(a, "Sempre ouvindo (beta)", "Ele escuta o tempo todo e aprende com o ambiente. Gasta mais bateria e o celular pode fazer um bipe.",
                s.alwaysListen(), new Ui.OnToggle() {
                    @Override public void toggled(boolean on) { s.put("always_listen", on); MainActivity.notifyRobot(); }
                }));
        ear.addView(Ui.switchRow(a, "Só responder quando chamarem pelo nome", "Ex.: \"" + s.robotName() + ", abre o YouTube\"",
                s.wakeWord(), new Ui.OnToggle() {
                    @Override public void toggled(boolean on) { s.put("wake_word", on); }
                }));
        col.addView(ear);

        // IA online
        col.addView(Ui.section(a, "Cérebro online"));
        LinearLayout ai = Ui.card(a);
        ai.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 4));
        ai.addView(Ui.listRow(a, "spark", Ui.WHITE, "IA online (Claude)", s.aiOn() ? "Ligada · " + s.model() : "Desligada · toque para configurar",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        a.push("Cérebro online", "Conversa de verdade, visão e controle total", new MainActivity.Builder() {
                            @Override public View build() { return aiPage(a); }
                        });
                    }
                }));
        col.addView(ai);
        return col;
    }

    private static String presetDescription(String p) {
        if ("mordomo".equals(p)) return "Formal, elegante e eficiente. Humor seco, quase nunca brinca.";
        if ("parceira".equals(p)) return "Amigável e prestativa, conversa bastante, pouco deboche.";
        if ("zen".equals(p)) return "Calmo e tranquilo. Sem pegadinhas, sem brabeza.";
        if ("caotico".equals(p)) return "Totalmente sem filtro: zoa, briga, apronta pegadinha toda hora.";
        return "Solto, divertido, engraçado. Às vezes debochado, às vezes ranzinza. Pode brigar com você e aprontar pegadinhas.";
    }

    private static View slider(final MainActivity a, String title, final String key, int value) {
        return Ui.seekRow(a, title, value, 100, "", new Ui.OnValue() {
            @Override public void value(int v) { Store.get(a).put(key, v); Store.get(a).put("preset", "custom"); }
        });
    }

    // ---------------- subpáginas ----------------

    private static View factsPage(final MainActivity a) {
        final Brain brain = Brain.get(a);
        LinearLayout col = Ui.column(a);
        final List<String> facts = brain.facts();
        col.addView(Ui.primary(a, "Ensinar algo novo", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.prompt(a, "Ensinar um fato", "Ex.: Você gosta de pizza", "", false, 0, new Ui.OnText() {
                    @Override public void text(String t) { if (t.trim().length() > 0) { brain.addFact(t.trim()); a.refresh(); } }
                });
            }
        }), Ui.matchWrap(a, 12));
        if (facts.isEmpty()) {
            col.addView(empty(a, "Ele ainda não sabe nada sobre você. Fale \"aprende que eu gosto de pizza\" ou só converse com ele."));
            return col;
        }
        LinearLayout card = Ui.card(a);
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 4));
        for (int i = facts.size() - 1; i >= 0; i--) {
            final int idx = i;
            LinearLayout r = Ui.listRow(a, null, Ui.WHITE, facts.get(i), null, null);
            r.addView(Ui.iconButton(a, "trash", 40, new View.OnClickListener() {
                @Override public void onClick(View v) { brain.removeFact(idx); a.refresh(); }
            }));
            card.addView(r);
            if (i > 0) card.addView(Ui.divider(a));
        }
        col.addView(card, Ui.matchWrap(a, 16));
        return col;
    }

    private static View pairsPage(final MainActivity a, final String list) {
        final Brain brain = Brain.get(a);
        LinearLayout col = Ui.column(a);
        final boolean teach = "teach".equals(list);
        col.addView(Ui.primary(a, teach ? "Ensinar uma resposta" : "Criar atalho", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.prompt(a, "Quando eu falar...", "Ex.: bom dia meu robô", "", false, 0, new Ui.OnText() {
                    @Override public void text(final String q) {
                        if (q.trim().length() == 0) return;
                        Ui.prompt(a, teach ? "...ele responde:" : "...ele faz (comando):", teach ? "Ex.: Bom dia, chefe!" : "Ex.: abre o Spotify",
                                "", false, 0, new Ui.OnText() {
                                    @Override public void text(String ans) {
                                        if (ans.trim().length() == 0) return;
                                        if (teach) brain.teach(q, ans); else brain.addMacro(q, ans);
                                        a.refresh();
                                    }
                                });
                    }
                });
            }
        }), Ui.matchWrap(a, 12));
        List<String[]> pairs = brain.pairs(list);
        if (pairs.isEmpty()) {
            col.addView(empty(a, teach ? "Fale: \"quando eu falar bom dia, responde bom dia chefe\"."
                    : "Fale: \"quando eu falar modo foco, abre o Spotify\"."));
            return col;
        }
        LinearLayout card = Ui.card(a);
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 4));
        for (int i = pairs.size() - 1; i >= 0; i--) {
            final int idx = i;
            LinearLayout r = Ui.listRow(a, null, Ui.WHITE, "\"" + pairs.get(i)[0] + "\"", "→ " + pairs.get(i)[1], null);
            r.addView(Ui.iconButton(a, "trash", 40, new View.OnClickListener() {
                @Override public void onClick(View v) { brain.removePair(list, idx); a.refresh(); }
            }));
            card.addView(r);
            if (i > 0) card.addView(Ui.divider(a));
        }
        col.addView(card, Ui.matchWrap(a, 16));
        return col;
    }

    private static View appsPage(MainActivity a) {
        LinearLayout col = Ui.column(a);
        List<String[]> top = Brain.get(a).topApps(15);
        if (top.isEmpty()) {
            col.addView(empty(a, "Ative a acessibilidade e use o celular normalmente. Ele vai aprendendo seus hábitos."));
            return col;
        }
        LinearLayout card = Ui.card(a);
        long max = 1;
        for (String[] t : top) max = Math.max(max, Long.parseLong(t[1]));
        for (String[] t : top) {
            long m = Long.parseLong(t[1]);
            String time = m >= 60 ? (m / 60) + " h " + (m % 60) + " min" : m + " min";
            card.addView(bar(a, t[0] + " · " + time, (float) m / max, 0xFF5CE1FF));
        }
        col.addView(card);
        return col;
    }

    private static View rlPage(MainActivity a) {
        Brain b = Brain.get(a);
        LinearLayout col = Ui.column(a);
        TextView info = Ui.text(a, "Quando você elogia (\"muito bem!\", \"kkkk\"), o que ele acabou de fazer ganha pontos. "
                + "Quando você reclama (\"para\", \"não gostei\"), perde. Com o tempo ele faz mais o que você curte e menos o que te irrita.", 14, Ui.MUTED, false);
        info.setLineSpacing(0, 1.2f);
        col.addView(info);
        LinearLayout card = Ui.card(a);
        String[] names = {"Piadas", "Pegadinhas", "Deboche", "Brabeza", "Falar sozinho"};
        for (int i = 0; i < Brain.RL_KEYS.length; i++) {
            double v = b.rl(Brain.RL_KEYS[i]);
            card.addView(bar(a, names[i] + (v > 0.2 ? " · você curte" : v < -0.2 ? " · você não curte" : " · neutro"), (float) ((v + 1) / 2),
                    v >= 0 ? 0xFF7CF5B5 : 0xFFFF6B6B));
        }
        col.addView(card, Ui.matchWrap(a, 16));
        LinearLayout stats = Ui.card(a);
        stats.addView(Ui.text(a, "Elogios recebidos: " + b.stat("praised"), 15, Ui.WHITE, false));
        stats.addView(Ui.text(a, "Broncas recebidas: " + b.stat("scolded"), 15, Ui.WHITE, false));
        stats.addView(Ui.text(a, "Frases ouvidas: " + b.stat("heard"), 15, Ui.WHITE, false));
        List<String> topics = b.favoriteTopics(6);
        if (!topics.isEmpty()) stats.addView(Ui.text(a, "Assuntos favoritos: " + topics.toString().replace("[", "").replace("]", ""), 15, Ui.WHITE, false));
        col.addView(stats, Ui.matchWrap(a, 12));
        return col;
    }

    private static View howToPage(MainActivity a) {
        LinearLayout col = Ui.column(a);
        String[][] ex = {
                {"Ensinar um fato", "\"Aprende que meu time é o Flamengo\"\n\"Lembra que minha irmã se chama Ana\""},
                {"Ensinar uma resposta", "\"Quando eu falar bom dia, responde bom dia chefe\""},
                {"Criar um atalho", "\"Quando eu falar modo foco, abre o Spotify\""},
                {"Ele aprende sozinho", "\"Eu gosto de pizza\", \"Eu moro em São Paulo\", \"Meu jogo favorito é Minecraft\""},
                {"Perguntar", "\"O que você sabe sobre mim?\"\n\"O que você já aprendeu?\""},
                {"Esquecer", "\"Esquece que eu gosto de pizza\""},
                {"Reforço", "Elogie (\"muito bem\", \"kkkk\") ou reclame (\"não gostei\", \"para\") logo depois que ele fizer algo."},
                {"Quando ele não sabe", "Ele pergunta o que devia responder. A próxima frase que você falar vira a resposta."},
        };
        for (String[] e : ex) {
            LinearLayout c = Ui.card(a);
            c.addView(Ui.text(a, e[0], 16, Ui.WHITE, true));
            TextView t = Ui.text(a, e[1], 14, Ui.MUTED, false);
            t.setPadding(0, Ui.dp(a, 6), 0, 0);
            t.setLineSpacing(0, 1.2f);
            c.addView(t);
            col.addView(c, Ui.matchWrap(a, 12));
        }
        return col;
    }

    private static View aiPage(final MainActivity a) {
        final Store s = Store.get(a);
        LinearLayout col = Ui.column(a);
        TextView info = Ui.text(a, "Sem IA online ele já entende comandos, aprende e brinca. Com a IA online (Claude, da Anthropic) ele conversa "
                + "sobre qualquer coisa, enxerga a tela e a câmera e faz tarefas de vários passos, como um assistente de verdade.\n\n"
                + "Você precisa de uma chave da API (console.anthropic.com). O uso é cobrado pela Anthropic por quantidade de texto e imagens. "
                + "Quando você usa, a tela, a foto e sua memória vão para a Anthropic para gerar a resposta.", 14, Ui.MUTED, false);
        info.setLineSpacing(0, 1.2f);
        col.addView(info);

        LinearLayout card = Ui.card(a);
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 4));
        String key = s.apiKey();
        String masked = key.length() > 12 ? key.substring(0, 7) + "…" + key.substring(key.length() - 4) : (key.length() > 0 ? "configurada" : "não configurada");
        card.addView(Ui.listRow(a, "key", Ui.WHITE, "Chave da API", masked, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.prompt(a, "Chave da API", "sk-ant-...", "", true, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, new Ui.OnText() {
                    @Override public void text(String t) { s.put("ai_key", t.trim()); a.refresh(); }
                });
            }
        }));
        card.addView(Ui.divider(a));
        card.addView(Ui.switchRow(a, "Usar IA online", null, s.flag("ai_on", true), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("ai_on", on); }
        }));
        card.addView(Ui.switchRow(a, "Visão (tela e câmera)", "Manda imagens quando você pergunta o que tem na tela ou pede pra ele olhar", s.vision(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("ai_vision", on); }
        }));
        col.addView(card, Ui.matchWrap(a, 16));

        col.addView(Ui.section(a, "Modelo"));
        int sel = 0;
        for (int i = 0; i < AiClient.MODELS.length; i++) if (AiClient.MODELS[i].equals(s.model())) sel = i;
        col.addView(RobotPages.chips(a, AiClient.MODEL_NAMES, sel, new RobotPages.OnPick() {
            @Override public void pick(int i) { s.put("ai_model", AiClient.MODELS[i]); }
        }));

        final TextView result = Ui.text(a, "", 14, Ui.MUTED, false);
        result.setPadding(Ui.dp(a, 4), Ui.dp(a, 12), 0, 0);
        col.addView(Ui.primary(a, "Testar conexão", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (s.apiKey().length() == 0) { result.setText("Coloque a chave primeiro."); return; }
                result.setText("Testando...");
                final Handler h = new Handler(Looper.getMainLooper());
                new Thread(new Runnable() {
                    @Override public void run() {
                        JSONArray msgs = new JSONArray();
                        try { msgs.put(new JSONObject().put("role", "user").put("content", "Diga um oi curto e divertido para o seu criador.")); } catch (Exception ignored) {}
                        final AiClient.Reply r = AiClient.ask(s.apiKey(), s.model(), new Router(a).systemPrompt(""), msgs);
                        h.post(new Runnable() {
                            @Override public void run() {
                                result.setText(r.error != null ? "Erro: " + r.error : "Funcionou! Ele disse: \"" + r.say + "\"");
                                result.setTextColor(r.error != null ? Ui.DANGER : Ui.OK);
                            }
                        });
                    }
                }).start();
            }
        }), Ui.matchWrap(a, 20));
        col.addView(result);
        return col;
    }

    static View empty(MainActivity a, String msg) {
        LinearLayout c = Ui.card(a);
        TextView t = Ui.text(a, msg, 14, Ui.MUTED, false);
        t.setLineSpacing(0, 1.2f);
        c.addView(t);
        LinearLayout.LayoutParams lp = Ui.matchWrap(a, 16);
        c.setLayoutParams(lp);
        return c;
    }
}
