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

/** Aba "Cérebro": humor, personalidade, memória e IA online, em seções (sem rolar a tela). */
public final class BrainPages {
    private BrainPages() {}

    private static final String[] PRESETS = {"flowlabs", "mordomo", "parceira", "zen", "caotico"};
    private static final String[] PRESET_NAMES = {"Flow Labs", "Mordomo", "Parceira", "Zen", "Caótico"};
    private static int section = 0;

    private static int presetIndex(String id) {
        for (int i = 0; i < PRESETS.length; i++) if (PRESETS[i].equals(id)) return i;
        return -1;
    }

    static View bar(MainActivity a, String label, float v, int color) {
        LinearLayout col = Ui.column(a);
        col.setPadding(Ui.dp(a, 4), Ui.dp(a, 5), Ui.dp(a, 4), Ui.dp(a, 5));
        LinearLayout head = Ui.row(a);
        TextView l = Ui.text(a, label, 13, Ui.WHITE, false);
        l.setSingleLine(true);
        head.addView(l, Ui.weight(1f));
        head.addView(Ui.text(a, Math.round(v * 100) + "%", 12, Ui.MUTED, false));
        col.addView(head);
        FrameLayout track = new FrameLayout(a);
        GradientDrawable tg = new GradientDrawable();
        tg.setColor(0x1FFFFFFF);
        tg.setCornerRadius(Ui.dp(a, 4));
        track.setBackground(tg);
        final View fv = new View(a);
        GradientDrawable fg = new GradientDrawable();
        fg.setColor(color);
        fg.setCornerRadius(Ui.dp(a, 4));
        fv.setBackground(fg);
        track.addView(fv, new FrameLayout.LayoutParams(0, -1));
        final float val = Math.max(0.02f, Math.min(1f, v));
        track.post(new Runnable() {
            @Override public void run() {
                View p = (View) fv.getParent();
                fv.getLayoutParams().width = (int) (p.getWidth() * val);
                fv.requestLayout();
            }
        });
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, Ui.dp(a, 7));
        tl.topMargin = Ui.dp(a, 5);
        col.addView(track, tl);
        return col;
    }

    public static View brain(final MainActivity a) {
        final Store s = Store.get(a);
        final Brain brain = Brain.get(a);
        final MoodEngine mood = MoodEngine.get(a);
        LinearLayout col = Ui.column(a);
        col.addView(Ui.segmented(a, new String[]{"Humor", "Jeito", "Memória", "IA"}, section, new Ui.OnValue() {
            @Override public void value(int v) { section = v; a.refresh(); }
        }));
        LinearLayout panel = Ui.column(a);
        panel.setPadding(0, Ui.dp(a, 12), 0, 0);
        col.addView(panel);

        if (section == 0) {
            LinearLayout mc = Ui.card(a);
            mc.addView(Ui.text(a, "Agora: " + mood.describe(), 17, Ui.WHITE, true));
            TextView ms = Ui.text(a, "Muda com elogios, broncas, cutucadas, horário e tempo sem atenção.", 12, Ui.MUTED, false);
            ms.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 6));
            mc.addView(ms);
            mc.addView(bar(a, "Alegria", mood.joy, 0xFF7CF5B5));
            mc.addView(bar(a, "Irritação", mood.anger, 0xFFFF6B6B));
            mc.addView(bar(a, "Energia", mood.energy, 0xFFFFE08A));
            mc.addView(bar(a, "Carinho por você", mood.affection, 0xFFFF6FB5));
            panel.addView(mc);
            LinearLayout ear = Ui.card(a);
            ear.setPadding(Ui.dp(a, 14), Ui.dp(a, 6), Ui.dp(a, 14), Ui.dp(a, 6));
            ear.addView(Ui.switchRow(a, "Sempre ouvindo (beta)", "Gasta mais bateria; pode fazer bipe", s.alwaysListen(), new Ui.OnToggle() {
                @Override public void toggled(boolean on) { s.put("always_listen", on); MainActivity.notifyRobot(); }
            }));
            ear.addView(Ui.switchRow(a, "Só responder pelo nome", "\"" + s.robotName() + ", abre o YouTube\"", s.wakeWord(), new Ui.OnToggle() {
                @Override public void toggled(boolean on) { s.put("wake_word", on); }
            }));
            panel.addView(ear, Ui.matchWrap(a, 10));
        } else if (section == 1) {
            panel.addView(RobotPages.chips(a, PRESET_NAMES, presetIndex(s.preset()), true, new RobotPages.OnPick() {
                @Override public void pick(int i) { s.applyPreset(PRESETS[i]); MainActivity.notifyRobot(); a.refresh(); }
            }));
            TextView pd = Ui.text(a, presetDescription(s.preset()), 12, Ui.MUTED, false);
            pd.setPadding(Ui.dp(a, 4), Ui.dp(a, 8), 0, Ui.dp(a, 4));
            pd.setMaxLines(2);
            panel.addView(pd);
            LinearLayout pc = Ui.card(a);
            pc.setPadding(Ui.dp(a, 14), Ui.dp(a, 6), Ui.dp(a, 14), Ui.dp(a, 6));
            pc.addView(slider(a, "Humor", "p_humor", s.humor()));
            pc.addView(slider(a, "Sarcasmo", "p_sarcasm", s.sarcasm()));
            pc.addView(slider(a, "Brabeza", "p_temper", s.temper()));
            pc.addView(slider(a, "Pegadinhas", "p_prank", s.prankRate()));
            pc.addView(slider(a, "Tagarelice", "p_chatty", s.chatty()));
            pc.addView(Ui.switchRow(a, "Pegadinhas ligadas", null, s.pranksOn(), new Ui.OnToggle() {
                @Override public void toggled(boolean on) { s.put("pranks_on", on); }
            }));
            pc.addView(Ui.switchRow(a, "Falar formal", null, s.formal(), new Ui.OnToggle() {
                @Override public void toggled(boolean on) { s.put("p_formal", on); }
            }));
            panel.addView(pc, Ui.matchWrap(a, 6));
        } else if (section == 2) {
            LinearLayout mem = Ui.card(a);
            mem.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 2));
            mem.addView(Ui.listRow(a, "spark", Ui.WHITE, "Tudo que ele sabe fazer", Skills.CATALOG.length + " categorias de atalhos", go(a, "Tudo que ele sabe", "Fale qualquer um destes", new MainActivity.Builder() {
                @Override public View build() { return commandsPage(a); }
            })));
            mem.addView(Ui.divider(a));
            mem.addView(Ui.listRow(a, "user", Ui.WHITE, "O que ele sabe sobre você", brain.facts().size() + " fatos", go(a, "Sobre você", null, new MainActivity.Builder() {
                @Override public View build() { return factsPage(a); }
            })));
            mem.addView(Ui.divider(a));
            mem.addView(Ui.listRow(a, "chat", Ui.WHITE, "Respostas ensinadas", brain.pairs("teach").size() + " respostas", go(a, "Respostas", "Você fala X, ele responde Y", new MainActivity.Builder() {
                @Override public View build() { return pairsPage(a, "teach"); }
            })));
            mem.addView(Ui.divider(a));
            mem.addView(Ui.listRow(a, "apps", Ui.WHITE, "Atalhos ensinados", brain.pairs("macros").size() + " atalhos", go(a, "Atalhos", "Você fala X, ele faz Y", new MainActivity.Builder() {
                @Override public View build() { return pairsPage(a, "macros"); }
            })));
            mem.addView(Ui.divider(a));
            mem.addView(Ui.listRow(a, "home", Ui.WHITE, "Apps que você mais usa", "Ele observa para te conhecer", go(a, "Seus apps", null, new MainActivity.Builder() {
                @Override public View build() { return appsPage(a); }
            })));
            mem.addView(Ui.divider(a));
            mem.addView(Ui.listRow(a, "brain", Ui.WHITE, "Aprendizado por reforço", "O que você curte ou não", go(a, "Reforço", null, new MainActivity.Builder() {
                @Override public View build() { return rlPage(a); }
            })));
            mem.addView(Ui.divider(a));
            mem.addView(Ui.listRow(a, "info", Ui.WHITE, "Como ensinar", null, go(a, "Como ensinar", null, new MainActivity.Builder() {
                @Override public View build() { return howToPage(a); }
            })));
            panel.addView(mem);
            LinearLayout btns = Ui.row(a);
            btns.addView(Ui.ghost(a, "Exportar", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(Intent.ACTION_SEND).setType("application/json")
                            .putExtra(Intent.EXTRA_SUBJECT, "Memória do " + s.robotName()).putExtra(Intent.EXTRA_TEXT, brain.exportJson());
                    a.startActivity(Intent.createChooser(i, "Exportar memória"));
                }
            }), Ui.weight(1f));
            View gap = new View(a);
            btns.addView(gap, Ui.lp(Ui.dp(a, 10), 1));
            btns.addView(Ui.ghost(a, "Apagar memória", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Ui.confirm(a, "Apagar toda a memória?", "Ele esquece tudo que aprendeu com você.", "Apagar", new Runnable() {
                        @Override public void run() { brain.wipe(); Ui.toast(a, "Memória apagada."); a.refresh(); }
                    });
                }
            }), Ui.weight(1f));
            panel.addView(btns, Ui.matchWrap(a, 10));
        } else {
            panel.addView(aiPage(a));
        }
        return col;
    }

    private static View.OnClickListener go(final MainActivity a, final String title, final String sub, final MainActivity.Builder b) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) { a.push(title, sub, b); }
        };
    }

    private static String presetDescription(String p) {
        if ("mordomo".equals(p)) return "Formal, elegante e eficiente, estilo mordomo de bilionário.";
        if ("parceira".equals(p)) return "Amigável e prestativa, conversa bastante, pouco deboche.";
        if ("zen".equals(p)) return "Calmo e tranquilo. Sem pegadinha, sem brabeza.";
        if ("caotico".equals(p)) return "Sem filtro: zoa, briga e apronta toda hora.";
        if ("flowlabs".equals(p)) return "Solto, divertido e engraçado. Às vezes debochado ou ranzinza, briga e apronta pegadinhas.";
        return "Personalidade personalizada.";
    }

    private static View slider(final MainActivity a, String title, final String key, int value) {
        return Ui.seekRow(a, title, value, 100, "", new Ui.OnValue() {
            @Override public void value(int v) { Store.get(a).put(key, v); Store.get(a).put("preset", "custom"); }
        });
    }

    // ---------------- subpáginas ----------------

    private static View commandsPage(final MainActivity a) {
        final LinearLayout card = Ui.card(a);
        card.setPadding(Ui.dp(a, 14), Ui.dp(a, 4), Ui.dp(a, 14), Ui.dp(a, 10));
        card.addView(Ui.pager(a, Skills.CATALOG.length, 5, new Ui.ItemBuilder() {
            @Override public View item(int i) {
                LinearLayout c = Ui.column(a);
                c.setPadding(Ui.dp(a, 2), Ui.dp(a, 9), Ui.dp(a, 2), Ui.dp(a, 9));
                c.addView(Ui.text(a, Skills.CATALOG[i][0], 15, Ui.WHITE, true));
                TextView t = Ui.text(a, Skills.CATALOG[i][1], 13, Ui.MUTED, false);
                t.setPadding(0, Ui.dp(a, 4), 0, 0);
                t.setLineSpacing(0, 1.15f);
                t.setMaxLines(4);
                c.addView(t);
                return c;
            }
        }));
        return card;
    }

    private static View factsPage(final MainActivity a) {
        final Brain brain = Brain.get(a);
        LinearLayout col = Ui.column(a);
        col.addView(Ui.primary(a, "Ensinar algo novo", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.prompt(a, "Ensinar um fato", "Ex.: Você gosta de pizza", "", false, 0, new Ui.OnText() {
                    @Override public void text(String t) { if (t.trim().length() > 0) { brain.addFact(t.trim()); a.refresh(); } }
                });
            }
        }));
        final List<String> facts = brain.facts();
        if (facts.isEmpty()) {
            col.addView(empty(a, "Ele ainda não sabe nada sobre você. Fale \"aprende que eu gosto de pizza\" ou só converse com ele."));
            return col;
        }
        LinearLayout card = Ui.card(a);
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 8));
        final int n = facts.size();
        card.addView(Ui.pager(a, n, 7, new Ui.ItemBuilder() {
            @Override public View item(int i) {
                final int idx = n - 1 - i;
                LinearLayout r = Ui.listRow(a, null, Ui.WHITE, facts.get(idx), null, null);
                r.addView(Ui.iconButton(a, "trash", 36, new View.OnClickListener() {
                    @Override public void onClick(View v) { brain.removeFact(idx); a.refresh(); }
                }));
                return r;
            }
        }));
        col.addView(card, Ui.matchWrap(a, 12));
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
                        Ui.prompt(a, teach ? "...ele responde:" : "...ele faz:", teach ? "Ex.: Bom dia, chefe!" : "Ex.: abre o Spotify",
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
        }));
        final List<String[]> pairs = brain.pairs(list);
        if (pairs.isEmpty()) {
            col.addView(empty(a, teach ? "Fale: \"quando eu falar bom dia, responde bom dia chefe\"."
                    : "Fale: \"quando eu falar modo foco, abre o Spotify\"."));
            return col;
        }
        LinearLayout card = Ui.card(a);
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 8));
        final int n = pairs.size();
        card.addView(Ui.pager(a, n, 6, new Ui.ItemBuilder() {
            @Override public View item(int i) {
                final int idx = n - 1 - i;
                LinearLayout r = Ui.listRow(a, null, Ui.WHITE, "\"" + pairs.get(idx)[0] + "\"", "→ " + pairs.get(idx)[1], null);
                r.addView(Ui.iconButton(a, "trash", 36, new View.OnClickListener() {
                    @Override public void onClick(View v) { brain.removePair(list, idx); a.refresh(); }
                }));
                return r;
            }
        }));
        col.addView(card, Ui.matchWrap(a, 12));
        return col;
    }

    private static View appsPage(MainActivity a) {
        LinearLayout col = Ui.column(a);
        List<String[]> top = Brain.get(a).topApps(8);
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
            card.addView(bar(a, t[0] + " · " + time, (float) m / max, 0xFF8FE3FF));
        }
        col.addView(card);
        return col;
    }

    private static View rlPage(MainActivity a) {
        Brain b = Brain.get(a);
        LinearLayout col = Ui.column(a);
        TextView info = Ui.text(a, "Elogie (\"muito bem\", \"kkkk\") ou reclame (\"não gostei\", \"para\") logo depois que ele fizer algo. "
                + "Ele passa a fazer mais o que você curte.", 13, Ui.MUTED, false);
        info.setLineSpacing(0, 1.15f);
        col.addView(info);
        LinearLayout card = Ui.card(a);
        String[] names = {"Piadas", "Pegadinhas", "Deboche", "Brabeza", "Falar sozinho"};
        for (int i = 0; i < Brain.RL_KEYS.length; i++) {
            double v = b.rl(Brain.RL_KEYS[i]);
            card.addView(bar(a, names[i] + (v > 0.2 ? " · você curte" : v < -0.2 ? " · você não curte" : ""), (float) ((v + 1) / 2),
                    v >= 0 ? 0xFF7CF5B5 : 0xFFFF6B6B));
        }
        col.addView(card, Ui.matchWrap(a, 12));
        List<String> topics = b.favoriteTopics(5);
        TextView st = Ui.text(a, "Elogios: " + b.stat("praised") + "  ·  Broncas: " + b.stat("scolded") + "  ·  Frases ouvidas: " + b.stat("heard")
                + (topics.isEmpty() ? "" : "\nAssuntos favoritos: " + topics.toString().replace("[", "").replace("]", "")), 13, Ui.MUTED, false);
        st.setPadding(Ui.dp(a, 4), Ui.dp(a, 12), 0, 0);
        st.setLineSpacing(0, 1.2f);
        col.addView(st);
        return col;
    }

    private static View howToPage(final MainActivity a) {
        final String[][] ex = {
                {"Ensinar um fato", "\"Aprende que meu time é o Flamengo\""},
                {"Ensinar uma resposta", "\"Quando eu falar bom dia, responde bom dia chefe\""},
                {"Criar um atalho", "\"Quando eu falar modo foco, abre o Spotify\""},
                {"Ele aprende sozinho", "\"Eu gosto de pizza\", \"Eu moro em São Paulo\""},
                {"Perguntar", "\"O que você sabe sobre mim?\""},
                {"Esquecer", "\"Esquece que eu gosto de pizza\""},
                {"Reforço", "Elogie ou reclame logo depois que ele fizer algo."},
                {"Quando ele não sabe", "Ele pergunta, e a próxima frase que você falar vira a resposta."},
        };
        LinearLayout card = Ui.card(a);
        card.setPadding(Ui.dp(a, 14), Ui.dp(a, 4), Ui.dp(a, 14), Ui.dp(a, 10));
        card.addView(Ui.pager(a, ex.length, 6, new Ui.ItemBuilder() {
            @Override public View item(int i) {
                LinearLayout c = Ui.column(a);
                c.setPadding(Ui.dp(a, 2), Ui.dp(a, 8), Ui.dp(a, 2), Ui.dp(a, 8));
                c.addView(Ui.text(a, ex[i][0], 15, Ui.WHITE, true));
                TextView t = Ui.text(a, ex[i][1], 13, Ui.MUTED, false);
                t.setPadding(0, Ui.dp(a, 4), 0, 0);
                c.addView(t);
                return c;
            }
        }));
        return card;
    }

    private static View aiPage(final MainActivity a) {
        final Store s = Store.get(a);
        LinearLayout col = Ui.column(a);
        TextView info = Ui.text(a, "Sem chave ele já entende centenas de comandos, aprende, pesquisa na Wikipédia e vê o clima. "
                + "Com a IA online (Claude) ele conversa sobre tudo, enxerga a tela e a câmera e faz tarefas de vários passos sozinho. "
                + "Chave em console.anthropic.com; o uso é cobrado pela Anthropic.", 12, Ui.MUTED, false);
        info.setLineSpacing(0, 1.15f);
        col.addView(info);

        LinearLayout card = Ui.card(a);
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 2));
        String key = s.apiKey();
        String masked = key.length() > 12 ? key.substring(0, 7) + "…" + key.substring(key.length() - 4) : (key.length() > 0 ? "configurada" : "toque para colocar");
        card.addView(Ui.listRow(a, "key", Ui.WHITE, "Chave da API", masked, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.prompt(a, "Chave da API", "sk-ant-...", "", true, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, new Ui.OnText() {
                    @Override public void text(String t) { s.put("ai_key", t.trim()); a.refresh(); }
                });
            }
        }));
        card.addView(Ui.switchRow(a, "Usar IA online", null, s.flag("ai_on", true), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("ai_on", on); }
        }));
        card.addView(Ui.switchRow(a, "Visão (tela e câmera)", null, s.vision(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("ai_vision", on); }
        }));
        col.addView(card, Ui.matchWrap(a, 10));

        int sel = 0;
        String[] shortNames = {"Opus 5.5", "Sonnet 5.5", "Haiku 5.5"};
        for (int i = 0; i < AiClient.MODELS.length; i++) if (AiClient.MODELS[i].equals(s.model())) sel = i;
        col.addView(RobotPages.chips(a, shortNames, sel, true, new RobotPages.OnPick() {
            @Override public void pick(int i) { s.put("ai_model", AiClient.MODELS[i]); }
        }), Ui.matchWrap(a, 10));

        final TextView result = Ui.text(a, "", 13, Ui.MUTED, false);
        result.setPadding(Ui.dp(a, 4), Ui.dp(a, 8), 0, 0);
        result.setMaxLines(3);
        col.addView(Ui.ghost(a, "Testar conexão", new View.OnClickListener() {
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
                                result.setText(r.error != null ? "Erro: " + r.error : "Funcionou! \"" + r.say + "\"");
                                result.setTextColor(r.error != null ? Ui.DANGER : Ui.OK);
                            }
                        });
                    }
                }).start();
            }
        }), Ui.matchWrap(a, 10));
        col.addView(result);
        return col;
    }

    static View empty(MainActivity a, String msg) {
        LinearLayout c = Ui.card(a);
        TextView t = Ui.text(a, msg, 13, Ui.MUTED, false);
        t.setLineSpacing(0, 1.2f);
        c.addView(t);
        c.setLayoutParams(Ui.matchWrap(a, 12));
        return c;
    }
}
