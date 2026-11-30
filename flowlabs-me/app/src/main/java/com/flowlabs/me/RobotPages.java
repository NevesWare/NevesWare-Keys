package com.flowlabs.me;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Aba "Visual": prévia do robô + seções em abas (sem rolar a tela). */
public final class RobotPages {
    private RobotPages() {}

    public static final int[] COLORS = {0xFF8FE3FF, 0xFFFFFFFF, 0xFF7CF5B5, 0xFFB388FF, 0xFFFF6FB5,
            0xFFFFA94D, 0xFFFF4D4D, 0xFFFFE08A, 0xFF4D8DFF, 0xFF00FFC8};

    private static int section = 0;
    private static int moodIdx = 0;

    public interface OnPick { void pick(int index); }

    public static WrapLayout chips(MainActivity a, String[] names, int selected, OnPick cb) {
        return chips(a, names, selected, false, cb);
    }

    /** Grupo de chips em que só um fica selecionado. */
    public static WrapLayout chips(MainActivity a, String[] names, int selected, boolean small, OnPick cb) {
        WrapLayout w = new WrapLayout(a, Ui.dp(a, small ? 6 : 8));
        fill(a, w, names, selected, small, cb);
        return w;
    }

    private static void fill(final MainActivity a, final WrapLayout w, final String[] names, int selected, final boolean small, final OnPick cb) {
        w.removeAllViews();
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView c = Ui.chip(a, names[i], i == selected, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cb.pick(idx);
                    fill(a, w, names, idx, small, cb);
                }
            });
            if (small) {
                c.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12 * Ui.k);
                c.setPadding(Ui.dp(a, 11), Ui.dp(a, 6), Ui.dp(a, 11), Ui.dp(a, 6));
            }
            w.addView(c);
        }
    }

    public static View visual(final MainActivity a) {
        final Store s = Store.get(a);
        LinearLayout col = Ui.column(a);

        // prévia (toque para ver as expressões)
        LinearLayout prev = Ui.card(a);
        prev.setPadding(Ui.dp(a, 8), Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 10));
        final FaceView face = new FaceView(a);
        face.applyConfig(s);
        face.autoSleep = false;
        final String[] moodNames = {"Normal", "Feliz", "Bravo", "Triste", "Apaixonado", "Deboche", "Surpreso", "Pensando", "Tédio", "Dormindo", "Falando"};
        final FaceView.Mood[] moods = {FaceView.Mood.NEUTRAL, FaceView.Mood.HAPPY, FaceView.Mood.ANGRY, FaceView.Mood.SAD, FaceView.Mood.LOVE,
                FaceView.Mood.SMUG, FaceView.Mood.SURPRISED, FaceView.Mood.THINKING, FaceView.Mood.BORED, FaceView.Mood.SLEEPING, FaceView.Mood.HAPPY};
        final TextView moodLabel = Ui.text(a, "Toque no rosto para ver as expressões", 12, Ui.FAINT, false);
        moodLabel.setGravity(Gravity.CENTER);
        face.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                moodIdx = (moodIdx + 1) % moods.length;
                boolean talk = moodIdx == moods.length - 1;
                face.setTalking(talk);
                face.setMood(moods[moodIdx]);
                if (moods[moodIdx] == FaceView.Mood.HAPPY && !talk) face.boop();
                moodLabel.setText(moodNames[moodIdx]);
            }
        });
        prev.addView(face, Ui.fill(1f));
        prev.addView(moodLabel);
        col.addView(prev, Ui.fill(1f));

        col.addView(Ui.segmented(a, new String[]{"Olhos", "Boca", "Cor", "Itens", "Voz"}, section, new Ui.OnValue() {
            @Override public void value(int v) { section = v; a.refresh(); }
        }), Ui.matchWrap(a, 12));

        final Runnable ap = new Runnable() {
            @Override public void run() { face.applyConfig(s); MainActivity.notifyRobot(); }
        };
        LinearLayout panel = Ui.column(a);
        panel.setPadding(Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 2), 0);

        if (section == 0) {
            panel.addView(chips(a, FaceView.EYE_NAMES, s.eyeStyle(), new OnPick() {
                @Override public void pick(int i) { s.put("eye_style", i); ap.run(); }
            }));
        } else if (section == 1) {
            panel.addView(chips(a, FaceView.MOUTH_NAMES, s.mouthStyle(), new OnPick() {
                @Override public void pick(int i) { s.put("mouth_style", i); ap.run(); }
            }));
        } else if (section == 2) {
            WrapLayout sw = new WrapLayout(a, Ui.dp(a, 10));
            for (int i = 0; i < COLORS.length; i++) {
                final int c = COLORS[i];
                View dot = new View(a);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(c);
                boolean sel = c == s.robotColor();
                g.setStroke(Ui.dp(a, sel ? 3 : 1), sel ? Color.WHITE : 0x33FFFFFF);
                dot.setBackground(g);
                dot.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { s.put("robot_color", c); ap.run(); a.refresh(); }
                });
                dot.setLayoutParams(Ui.lp(Ui.dp(a, 34), Ui.dp(a, 34)));
                sw.addView(dot);
            }
            panel.addView(sw);
            float[] hsv = new float[3];
            Color.colorToHSV(s.robotColor(), hsv);
            panel.addView(Ui.seekRow(a, "Tom personalizado", (int) hsv[0], 360, "°", new Ui.OnValue() {
                @Override public void value(int v) { s.put("robot_color", Color.HSVToColor(new float[]{v, 0.6f, 1f})); ap.run(); }
            }), Ui.matchWrap(a, 8));
            panel.addView(Ui.seekRow(a, "Brilho", s.glow(), 100, "%", new Ui.OnValue() {
                @Override public void value(int v) { s.put("glow", v); ap.run(); }
            }));
            panel.addView(Ui.switchRow(a, "Cor muda com o humor", null, s.moodColors(), new Ui.OnToggle() {
                @Override public void toggled(boolean on) { s.put("mood_colors", on); ap.run(); }
            }));
        } else if (section == 3) {
            panel.addView(Ui.text(a, "Cabeça", 13, Ui.MUTED, true));
            panel.addView(chips(a, FaceView.HEAD_NAMES, s.cosHead(), true, new OnPick() {
                @Override public void pick(int i) { s.put("cos_head", i); ap.run(); }
            }), Ui.matchWrap(a, 6));
            TextView fl = Ui.text(a, "Rosto", 13, Ui.MUTED, true);
            fl.setPadding(0, Ui.dp(a, 12), 0, 0);
            panel.addView(fl);
            panel.addView(chips(a, FaceView.FACE_NAMES, s.cosFace(), true, new OnPick() {
                @Override public void pick(int i) { s.put("cos_face", i); ap.run(); }
            }), Ui.matchWrap(a, 6));
            TextView nl = Ui.text(a, "Pescoço", 13, Ui.MUTED, true);
            nl.setPadding(0, Ui.dp(a, 12), 0, 0);
            panel.addView(nl);
            panel.addView(chips(a, FaceView.NECK_NAMES, s.cosNeck(), true, new OnPick() {
                @Override public void pick(int i) { s.put("cos_neck", i); ap.run(); }
            }), Ui.matchWrap(a, 6));
        } else {
            final EditText name = Ui.input(a, "Nome do robô", false);
            name.setText(s.robotName());
            name.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence x, int st, int c, int af) {}
                @Override public void onTextChanged(CharSequence x, int st, int b, int c) {}
                @Override public void afterTextChanged(Editable e) { s.put("robot_name", e.toString().trim()); }
            });
            panel.addView(name);
            panel.addView(Ui.seekRow(a, "Tom da voz", s.voicePitch(), 200, "%", new Ui.OnValue() {
                @Override public void value(int v) { s.put("voice_pitch", Math.max(50, v)); MainActivity.notifyRobot(); }
            }), Ui.matchWrap(a, 8));
            panel.addView(Ui.seekRow(a, "Velocidade", s.voiceRate(), 200, "%", new Ui.OnValue() {
                @Override public void value(int v) { s.put("voice_rate", Math.max(50, v)); MainActivity.notifyRobot(); }
            }));
            panel.addView(Ui.seekRow(a, "Tamanho na tela", s.robotSize() - 90, 150, "", new Ui.OnValue() {
                @Override public void value(int v) { s.put("robot_size", v + 90); MainActivity.notifyRobot(); }
            }));
            panel.addView(Ui.ghost(a, "Testar voz", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (RobotService.instance == null) Ui.toast(a, "Ligue o robô na aba Início para ouvir a voz.");
                    else RobotService.instance.sayFromOutside("Oi! Essa é a minha voz. Gostou?", FaceView.Mood.HAPPY);
                }
            }), Ui.matchWrap(a, 8));
        }
        col.addView(panel);
        return col;
    }
}
