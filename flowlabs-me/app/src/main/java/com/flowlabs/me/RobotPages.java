package com.flowlabs.me;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Aba "Visual": aparência do robô, cosméticos e voz. */
public final class RobotPages {
    private RobotPages() {}

    public static final int[] COLORS = {0xFF5CE1FF, 0xFFFFFFFF, 0xFF7CF5B5, 0xFFB388FF, 0xFFFF6FB5,
            0xFFFFA94D, 0xFFFF4D4D, 0xFFFFE08A, 0xFF4D8DFF, 0xFF00FFC8};
    public static final String[] COLOR_NAMES = {"Ciano", "Branco", "Menta", "Roxo", "Rosa", "Laranja", "Vermelho", "Amarelo", "Azul", "Neon"};

    public interface OnPick { void pick(int index); }

    /** Grupo de chips em que só um fica selecionado; atualiza sozinho sem recarregar a tela. */
    public static WrapLayout chips(final MainActivity a, final String[] names, int selected, final OnPick cb) {
        WrapLayout w = new WrapLayout(a, Ui.dp(a, 8));
        fill(a, w, names, selected, cb);
        return w;
    }

    private static void fill(final MainActivity a, final WrapLayout w, final String[] names, int selected, final OnPick cb) {
        w.removeAllViews();
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            w.addView(Ui.chip(a, names[i], i == selected, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cb.pick(idx);
                    fill(a, w, names, idx, cb);
                }
            }));
        }
    }

    public static View visual(final MainActivity a) {
        final Store s = Store.get(a);
        LinearLayout col = Ui.column(a);

        // prévia
        LinearLayout prev = Ui.card(a);
        final FaceView face = new FaceView(a);
        face.applyConfig(s);
        face.autoSleep = false;
        face.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { face.boop(); }
        });
        prev.addView(face, new LinearLayout.LayoutParams(-1, Ui.dp(a, 230)));
        TextView hint = Ui.text(a, "Teste as expressões:", 13, Ui.MUTED, false);
        hint.setPadding(Ui.dp(a, 4), Ui.dp(a, 4), 0, Ui.dp(a, 8));
        prev.addView(hint);
        final String[] moodNames = {"Normal", "Feliz", "Bravo", "Triste", "Apaixonado", "Deboche", "Surpreso", "Pensando", "Tédio", "Dormindo", "Falando"};
        final FaceView.Mood[] moods = {FaceView.Mood.NEUTRAL, FaceView.Mood.HAPPY, FaceView.Mood.ANGRY, FaceView.Mood.SAD, FaceView.Mood.LOVE,
                FaceView.Mood.SMUG, FaceView.Mood.SURPRISED, FaceView.Mood.THINKING, FaceView.Mood.BORED, FaceView.Mood.SLEEPING, FaceView.Mood.HAPPY};
        final WrapLayout mw = new WrapLayout(a, Ui.dp(a, 6));
        for (int i = 0; i < moodNames.length; i++) {
            final int idx = i;
            TextView c = Ui.chip(a, moodNames[i], false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    face.setTalking(idx == moodNames.length - 1);
                    face.setMood(moods[idx]);
                    if (idx == moodNames.length - 1) {
                        face.postDelayed(new Runnable() { @Override public void run() { face.setTalking(false); } }, 3000);
                    }
                }
            });
            c.setTextSize(12);
            c.setPadding(Ui.dp(a, 12), Ui.dp(a, 7), Ui.dp(a, 12), Ui.dp(a, 7));
            mw.addView(c);
        }
        prev.addView(mw);
        col.addView(prev);

        // nome
        col.addView(Ui.section(a, "Nome"));
        final EditText name = Ui.input(a, "Nome do robô", false);
        name.setText(s.robotName());
        name.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence x, int st, int c, int af) {}
            @Override public void onTextChanged(CharSequence x, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { s.put("robot_name", e.toString().trim()); }
        });
        col.addView(name);

        Runnable apply = new Runnable() {
            @Override public void run() { face.applyConfig(s); MainActivity.notifyRobot(); }
        };
        final Runnable ap = apply;

        col.addView(Ui.section(a, "Olhos"));
        col.addView(chips(a, FaceView.EYE_NAMES, s.eyeStyle(), new OnPick() {
            @Override public void pick(int i) { s.put("eye_style", i); ap.run(); }
        }));
        col.addView(Ui.section(a, "Boca"));
        col.addView(chips(a, FaceView.MOUTH_NAMES, s.mouthStyle(), new OnPick() {
            @Override public void pick(int i) { s.put("mouth_style", i); ap.run(); }
        }));

        col.addView(Ui.section(a, "Cor"));
        LinearLayout colorCard = Ui.card(a);
        final WrapLayout sw = new WrapLayout(a, Ui.dp(a, 12));
        for (int i = 0; i < COLORS.length; i++) {
            final int c = COLORS[i];
            View dot = new View(a);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(c);
            g.setStroke(Ui.dp(a, c == s.robotColor() ? 3 : 1), c == s.robotColor() ? Color.WHITE : 0x33FFFFFF);
            dot.setBackground(g);
            dot.setContentDescription(COLOR_NAMES[i]);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { s.put("robot_color", c); ap.run(); a.refresh(); }
            });
            dot.setLayoutParams(Ui.lp(Ui.dp(a, 40), Ui.dp(a, 40)));
            sw.addView(dot);
        }
        colorCard.addView(sw);
        float[] hsv = new float[3];
        Color.colorToHSV(s.robotColor(), hsv);
        colorCard.addView(Ui.seekRow(a, "Tom personalizado", (int) hsv[0], 360, "°", new Ui.OnValue() {
            @Override public void value(int v) {
                s.put("robot_color", Color.HSVToColor(new float[]{v, 0.65f, 1f}));
                ap.run();
            }
        }), Ui.matchWrap(a, 10));
        colorCard.addView(Ui.seekRow(a, "Brilho", s.glow(), 100, "%", new Ui.OnValue() {
            @Override public void value(int v) { s.put("glow", v); ap.run(); }
        }));
        colorCard.addView(Ui.switchRow(a, "Cor muda com o humor", "Vermelho quando bravo, rosa apaixonado, azul triste...", s.moodColors(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("mood_colors", on); ap.run(); }
        }));
        col.addView(colorCard);

        col.addView(Ui.section(a, "Tamanho na tela"));
        LinearLayout sizeCard = Ui.card(a);
        sizeCard.addView(Ui.seekRow(a, "Tamanho", s.robotSize() - 90, 150, "", new Ui.OnValue() {
            @Override public void value(int v) { s.put("robot_size", v + 90); MainActivity.notifyRobot(); }
        }));
        col.addView(sizeCard);

        col.addView(Ui.section(a, "Cosméticos"));
        LinearLayout cos = Ui.card(a);
        cos.addView(Ui.text(a, "Cabeça", 15, Ui.WHITE, true));
        cos.addView(chips(a, FaceView.HEAD_NAMES, s.cosHead(), new OnPick() {
            @Override public void pick(int i) { s.put("cos_head", i); ap.run(); }
        }), Ui.matchWrap(a, 10));
        TextView fl = Ui.text(a, "Rosto", 15, Ui.WHITE, true);
        fl.setPadding(0, Ui.dp(a, 18), 0, 0);
        cos.addView(fl);
        cos.addView(chips(a, FaceView.FACE_NAMES, s.cosFace(), new OnPick() {
            @Override public void pick(int i) { s.put("cos_face", i); ap.run(); }
        }), Ui.matchWrap(a, 10));
        TextView nl = Ui.text(a, "Pescoço", 15, Ui.WHITE, true);
        nl.setPadding(0, Ui.dp(a, 18), 0, 0);
        cos.addView(nl);
        cos.addView(chips(a, FaceView.NECK_NAMES, s.cosNeck(), new OnPick() {
            @Override public void pick(int i) { s.put("cos_neck", i); ap.run(); }
        }), Ui.matchWrap(a, 10));
        col.addView(cos);

        col.addView(Ui.section(a, "Voz"));
        LinearLayout voice = Ui.card(a);
        voice.addView(Ui.seekRow(a, "Tom da voz", s.voicePitch(), 200, "%", new Ui.OnValue() {
            @Override public void value(int v) { s.put("voice_pitch", Math.max(50, v)); MainActivity.notifyRobot(); }
        }));
        voice.addView(Ui.seekRow(a, "Velocidade", s.voiceRate(), 200, "%", new Ui.OnValue() {
            @Override public void value(int v) { s.put("voice_rate", Math.max(50, v)); MainActivity.notifyRobot(); }
        }));
        TextView test = Ui.ghost(a, "Testar voz", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (RobotService.instance == null) Ui.toast(a, "Ligue o robô na aba Início para ouvir a voz.");
                else RobotService.instance.sayFromOutside("Oi! Essa é a minha voz. Gostou?", FaceView.Mood.HAPPY);
            }
        });
        voice.addView(test, Ui.matchWrap(a, 12));
        col.addView(voice);

        TextView tip = Ui.text(a, "Dica: as mudanças aparecem na hora no robô da tela.", 13, Ui.FAINT, false);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(0, Ui.dp(a, 18), 0, 0);
        col.addView(tip);
        return col;
    }
}
