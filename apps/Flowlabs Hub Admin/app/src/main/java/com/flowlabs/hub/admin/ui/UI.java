package com.flowlabs.hub.admin.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Kit de componentes no estilo FlowLabs Studio: vidro escuro/claro, cantos bem arredondados,
 * botão principal branco em pílula, tudo em código (sem XML) e compatível com Java 7 (AIDE).
 */
public final class UI {
    private UI() {}

    public interface OnText { void on(String value); }
    public interface OnTexts { void on(String[] values); }
    public interface OnIndex { void on(int index); }
    public interface OnBool { void on(boolean value); }

    public static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    public static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    // ------------------------------------------------------------ medidas

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    public static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.weight = weight;
        return p;
    }

    public static LinearLayout.LayoutParams margins(LinearLayout.LayoutParams p, Context c, float l, float t, float r, float b) {
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    // ------------------------------------------------------------ fundos

    public static GradientDrawable glass(Context c, float radiusDp, boolean strong) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{strong ? Theme.glassStrong : Theme.glass, Theme.alpha(strong ? Theme.glassStrong : Theme.glass, Theme.dark ? 0.03f : 0.55f)});
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(Math.max(1, dp(c, 1)), Theme.stroke);
        return g;
    }

    public static GradientDrawable solid(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    /** Gradiente do botão principal (branco → cinza claro no tema escuro). */
    public static GradientDrawable gradient(Context c, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{Theme.accent, Theme.accent2});
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static GradientDrawable field(Context c, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.field);
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(Math.max(1, dp(c, 1)), Theme.stroke);
        return g;
    }

    public static Drawable ripple(Context c, Drawable content, float radiusDp) {
        int rc = Theme.dark ? 0x26FFFFFF : 0x1A000000;
        return new RippleDrawable(ColorStateList.valueOf(rc), content, solid(c, Color.WHITE, radiusDp));
    }

    // ------------------------------------------------------------ layouts

    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout center(Context c) {
        LinearLayout l = vbox(c);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        return l;
    }

    public static View space(Context c, float dpH) {
        View v = new View(c);
        v.setLayoutParams(lp(1, dp(c, dpH)));
        return v;
    }

    public static View flex(Context c) {
        View v = new View(c);
        v.setLayoutParams(lp(0, 1, 1f));
        return v;
    }

    /** Espaço que estica na vertical (empurra o resto para baixo). */
    public static View vflex(Context c) {
        View v = new View(c);
        v.setLayoutParams(lp(1, 0, 1f));
        return v;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(Theme.stroke);
        v.setLayoutParams(margins(lp(MATCH, Math.max(1, dp(c, 1))), c, 0, 6, 0, 6));
        return v;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = vbox(c);
        l.setBackground(glass(c, 26, false));
        int p = dp(c, 16);
        l.setPadding(p, p, p, p);
        l.setLayoutParams(margins(lp(MATCH, WRAP), c, 0, 0, 0, 10));
        return l;
    }

    public static ScrollView scroll(Context c, View child) {
        ScrollView s = new ScrollView(c);
        s.setFillViewport(true);
        s.setVerticalScrollBarEnabled(false);
        s.setOverScrollMode(View.OVER_SCROLL_NEVER);
        s.addView(child);
        return s;
    }

    /** Coloca as views numa grade de N colunas. */
    public static LinearLayout grid(Context c, List<View> views, int cols, float gapDp) {
        LinearLayout box = vbox(c);
        int gap = dp(c, gapDp);
        for (int i = 0; i < views.size(); i += cols) {
            LinearLayout row = hbox(c);
            row.setGravity(Gravity.TOP);
            row.setLayoutParams(lp(MATCH, WRAP));
            for (int j = 0; j < cols; j++) {
                LinearLayout.LayoutParams p = lp(0, WRAP, 1f);
                if (j > 0) p.leftMargin = gap;
                p.bottomMargin = gap;
                if (i + j < views.size()) {
                    View v = views.get(i + j);
                    if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
                    v.setLayoutParams(p);
                    row.addView(v);
                } else {
                    View filler = new View(c);
                    filler.setLayoutParams(p);
                    row.addView(filler);
                }
            }
            box.addView(row);
        }
        return box;
    }

    // ------------------------------------------------------------ texto

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Typeface.create("sans-serif-medium", Typeface.NORMAL) : Typeface.create("sans-serif", Typeface.NORMAL));
        t.setLineSpacing(0, 1.1f);
        return t;
    }

    public static TextView h1(Context c, CharSequence s) { return text(c, s, 30, Theme.text, true); }
    public static TextView h2(Context c, CharSequence s) { return text(c, s, 20, Theme.text, true); }
    public static TextView h3(Context c, CharSequence s) { return text(c, s, 16, Theme.text, true); }
    public static TextView body(Context c, CharSequence s) { return text(c, s, 14, Theme.textDim, false); }
    public static TextView caption(Context c, CharSequence s) { return text(c, s, 12.5f, Theme.textFaint, false); }

    public static TextView centered(TextView t) {
        t.setGravity(Gravity.CENTER);
        t.setLayoutParams(lp(MATCH, WRAP));
        return t;
    }

    public static TextView section(Context c, String s) {
        TextView t = text(c, s.toUpperCase(Locale.ROOT), 12, Theme.textFaint, true);
        t.setLetterSpacing(0.16f);
        t.setLayoutParams(margins(lp(MATCH, WRAP), c, 6, 10, 6, 8));
        return t;
    }

    public static TextView mono(Context c, String s) {
        TextView t = text(c, s, 12.5f, Theme.text, false);
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextIsSelectable(true);
        return t;
    }

    public static TextView ellipsize(TextView t, int lines) {
        t.setMaxLines(lines);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    // ------------------------------------------------------------ ícones e pílulas

    public static Icon icon(Context c, String name, int color, float sizeDp) {
        Icon i = new Icon(c, name, color);
        i.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp)));
        return i;
    }

    /** Ícone dentro de um quadrado arredondado. No mono fica em vidro; colorido ganha um tom suave. */
    public static FrameLayout iconTile(Context c, String name, int color, float sizeDp) {
        FrameLayout f = new FrameLayout(c);
        GradientDrawable g;
        if (Theme.mono && color == Theme.accent) {
            g = new GradientDrawable();
            g.setColor(Theme.glassStrong);
            g.setStroke(Math.max(1, dp(c, 1)), Theme.stroke);
            color = Theme.text;
        } else {
            g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{Theme.alpha(color, 0.24f), Theme.alpha(color, 0.08f)});
        }
        g.setCornerRadius(dp(c, sizeDp * 0.32f));
        f.setBackground(g);
        f.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp)));
        Icon i = new Icon(c, name, color);
        int s = dp(c, sizeDp * 0.5f);
        f.addView(i, new FrameLayout.LayoutParams(s, s, Gravity.CENTER));
        return f;
    }

    public static TextView pill(Context c, String s, int color) {
        TextView t = text(c, s, 11, color, true);
        t.setLetterSpacing(0.08f);
        t.setBackground(solid(c, Theme.alpha(color, Theme.dark ? 0.16f : 0.12f), 99));
        GradientDrawable g = (GradientDrawable) t.getBackground();
        g.setStroke(Math.max(1, dp(c, 1)), Theme.alpha(color, 0.35f));
        t.setPadding(dp(c, 10), dp(c, 3), dp(c, 10), dp(c, 3));
        t.setLayoutParams(lp(WRAP, WRAP));
        return t;
    }

    public static LinearLayout coinPill(Context c, long amount) {
        LinearLayout l = hbox(c);
        l.setBackground(glass(c, 99, true));
        l.setPadding(dp(c, 10), dp(c, 6), dp(c, 12), dp(c, 6));
        l.addView(icon(c, "coin", Theme.warn, 16));
        TextView t = text(c, coins(amount), 13.5f, Theme.text, true);
        t.setPadding(dp(c, 6), 0, 0, 0);
        l.addView(t);
        return l;
    }

    // ------------------------------------------------------------ botões

    /** style: 0 = principal (pílula branca), 1 = vidro, 2 = perigo, 3 = texto. */
    public static LinearLayout button(Context c, String label, String icon, int style, final View.OnClickListener click) {
        LinearLayout b = hbox(c);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(c, style == 3 ? 40 : 50));
        b.setPadding(dp(c, 18), dp(c, 8), dp(c, 18), dp(c, 8));
        int fg;
        Drawable bg;
        switch (style) {
            case 0: bg = gradient(c, 99); fg = Theme.onAccent; b.setElevation(dp(c, 3)); break;
            case 2: bg = solid(c, Theme.alpha(Theme.danger, 0.14f), 99); ((GradientDrawable) bg).setStroke(Math.max(1, dp(c, 1)), Theme.alpha(Theme.danger, 0.4f)); fg = Theme.danger; break;
            case 3: bg = new ColorDrawable(Color.TRANSPARENT); fg = Theme.text; break;
            default: bg = glass(c, 99, true); fg = Theme.text;
        }
        b.setBackground(ripple(c, bg, 99));
        if (icon != null) b.addView(icon(c, icon, fg, 18));
        if (label != null) {
            TextView t = text(c, label, 15, fg, true);
            if (icon != null) t.setPadding(dp(c, 8), 0, 0, 0);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            b.addView(t);
        }
        b.setClickable(true);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { press(v); if (click != null) click.onClick(v); }
        });
        b.setLayoutParams(lp(MATCH, WRAP));
        return b;
    }

    public static FrameLayout iconButton(Context c, String icon, float sizeDp, final View.OnClickListener click) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(ripple(c, glass(c, sizeDp / 2f, true), sizeDp / 2f));
        f.setLayoutParams(lp(dp(c, sizeDp), dp(c, sizeDp)));
        Icon i = new Icon(c, icon, Theme.text);
        int s = dp(c, sizeDp * 0.46f);
        f.addView(i, new FrameLayout.LayoutParams(s, s, Gravity.CENTER));
        f.setClickable(true);
        f.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { press(v); if (click != null) click.onClick(v); }
        });
        return f;
    }

    /** Botão redondo principal (como o ▶ e o + do FlowLabs Studio). */
    public static FrameLayout fab(Context c, String icon, float sizeDp, View.OnClickListener click) {
        FrameLayout f = iconButton(c, icon, sizeDp, click);
        f.setBackground(ripple(c, gradient(c, sizeDp / 2f), sizeDp / 2f));
        f.setElevation(dp(c, 6));
        ((Icon) f.getChildAt(0)).setColor(Theme.onAccent);
        return f;
    }

    public static TextView link(Context c, String s, View.OnClickListener click) {
        TextView t = text(c, s, 15, Theme.text, true);
        t.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        t.setOnClickListener(click);
        return t;
    }

    public static TextView chip(Context c, String label, boolean selected, View.OnClickListener click) {
        TextView t = text(c, label, 13.5f, selected ? Theme.onAccent : Theme.text, true);
        t.setBackground(ripple(c, selected ? gradient(c, 99) : glass(c, 99, false), 99));
        t.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 8));
        LinearLayout.LayoutParams p = lp(WRAP, WRAP);
        p.rightMargin = dp(c, 8);
        t.setLayoutParams(p);
        t.setOnClickListener(click);
        return t;
    }

    /** Controle segmentado / abas (ex.: Escuro | Claro | AMOLED). */
    public static LinearLayout segmented(Context c, String[] options, int selected, final OnIndex on) {
        LinearLayout box = hbox(c);
        box.setBackground(glass(c, 99, false));
        box.setPadding(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4));
        box.setLayoutParams(lp(MATCH, WRAP));
        for (int i = 0; i < options.length; i++) {
            final int idx = i;
            TextView t = text(c, options[i], 13.5f, i == selected ? Theme.onAccent : Theme.textDim, true);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setPadding(dp(c, 4), dp(c, 9), dp(c, 4), dp(c, 9));
            if (i == selected) t.setBackground(gradient(c, 99));
            t.setLayoutParams(lp(0, WRAP, 1f));
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { on.on(idx); }
            });
            box.addView(t);
        }
        return box;
    }

    // ------------------------------------------------------------ campos

    public static EditText input(Context c, String hint, boolean password) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(Theme.textFaint);
        e.setTextColor(Theme.text);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        e.setSingleLine(true);
        e.setBackground(field(c, 20));
        e.setPadding(dp(c, 18), dp(c, 14), dp(c, 18), dp(c, 14));
        e.setInputType(password ? (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD) : InputType.TYPE_CLASS_TEXT);
        e.setLayoutParams(margins(lp(MATCH, WRAP), c, 0, 0, 0, 10));
        return e;
    }

    public static EditText area(Context c, String hint, int lines) {
        EditText e = input(c, hint, false);
        e.setSingleLine(false);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setMinLines(lines);
        e.setMaxLines(lines + 2);
        e.setGravity(Gravity.TOP | Gravity.START);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        return e;
    }

    public static EditText number(Context c, String hint, boolean signed) {
        EditText e = input(c, hint, false);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | (signed ? InputType.TYPE_NUMBER_FLAG_SIGNED : 0));
        return e;
    }

    /** Rótulo acima do campo, como no login do FlowLabs Studio. */
    public static View labeled(Context c, String label, View field) {
        LinearLayout l = vbox(c);
        TextView t = text(c, label, 13.5f, Theme.textDim, false);
        t.setPadding(dp(c, 6), 0, 0, dp(c, 6));
        l.addView(t);
        l.addView(field);
        return l;
    }

    /** "9,90" / "9.90" / "10" → centavos. */
    public static long parseCents(String s, long def) {
        try {
            String t = s.trim().replace("R$", "").replace(" ", "");
            if (t.contains(",")) t = t.replace(".", "").replace(",", ".");
            return Math.round(Double.parseDouble(t) * 100);
        } catch (Exception e) { return def; }
    }

    public static String centsText(long cents) {
        return String.format(Locale.ROOT, "%d,%02d", cents / 100, cents % 100);
    }

    public static long parseLong(String s, long def) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return def; }
    }

    // ------------------------------------------------------------ linhas

    /** Linha de lista: ícone de contorno, título, subtítulo e seta (estilo lista de arquivos do Studio). */
    public static LinearLayout row(Context c, String icon, String title, String subtitle, View.OnClickListener click) {
        LinearLayout r = hbox(c);
        r.setPadding(dp(c, 8), dp(c, 10), dp(c, 8), dp(c, 10));
        r.setBackground(ripple(c, new ColorDrawable(Color.TRANSPARENT), 16));
        if (icon != null) r.addView(icon(c, icon, Theme.text, 24));
        LinearLayout t = vbox(c);
        t.setPadding(dp(c, icon != null ? 16 : 4), 0, dp(c, 8), 0);
        t.setLayoutParams(lp(0, WRAP, 1f));
        TextView tt = text(c, title, 16, Theme.text, false);
        tt.setSingleLine(true);
        tt.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(tt);
        if (subtitle != null && !subtitle.isEmpty()) t.addView(ellipsize(caption(c, subtitle), 1));
        r.addView(t);
        if (click != null) {
            r.addView(icon(c, "next", Theme.textFaint, 18));
            r.setOnClickListener(click);
        }
        r.setLayoutParams(lp(MATCH, WRAP));
        return r;
    }

    public static LinearLayout toggleRow(Context c, String icon, String title, String subtitle, boolean checked, OnBool on) {
        LinearLayout r = row(c, icon, title, subtitle, null);
        final Toggle tg = new Toggle(c, checked);
        tg.setLayoutParams(lp(dp(c, 54), dp(c, 32)));
        tg.setListener(on);
        r.addView(tg);
        r.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { tg.toggle(); }
        });
        return r;
    }

    public static LinearLayout sliderRow(Context c, String title, final int min, int max, int value, final String suffix, final OnIndex on) {
        LinearLayout box = vbox(c);
        box.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
        LinearLayout head = hbox(c);
        TextView tt = text(c, title, 16, Theme.text, false);
        tt.setLayoutParams(lp(0, WRAP, 1f));
        final TextView val = text(c, value + suffix, 14, Theme.textDim, true);
        head.addView(tt);
        head.addView(val);
        box.addView(head);
        SeekBar sb = new SeekBar(c);
        sb.setMax(max - min);
        sb.setProgress(value - min);
        sb.setProgressTintList(ColorStateList.valueOf(Theme.highlight()));
        sb.setThumbTintList(ColorStateList.valueOf(Theme.highlight()));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(Theme.textFaint));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { val.setText((p + min) + suffix); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { on.on(s.getProgress() + min); }
        });
        sb.setLayoutParams(margins(lp(MATCH, WRAP), c, 0, 4, 0, 0));
        box.addView(sb);
        return box;
    }

    public static View empty(Context c, String icon, String title, String sub) {
        LinearLayout l = vbox(c);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(c, 24), dp(c, 28), dp(c, 24), dp(c, 28));
        l.addView(iconTile(c, icon, Theme.accent, 60));
        TextView t = centered(h3(c, title));
        t.setPadding(0, dp(c, 14), 0, dp(c, 4));
        l.addView(t);
        if (sub != null) l.addView(centered(body(c, sub)));
        return l;
    }

    // ------------------------------------------------------------ animações

    public static void animateIn(View v, int index) {
        long d = Theme.dur(360);
        if (d == 0) return;
        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 14));
        v.animate().alpha(1f).translationY(0).setStartDelay(Math.min(index, 10) * Theme.dur(40))
                .setDuration(d).setInterpolator(new DecelerateInterpolator(2f)).start();
    }

    public static void popIn(View v) {
        long d = Theme.dur(420);
        if (d == 0) return;
        v.setScaleX(0.85f); v.setScaleY(0.85f); v.setAlpha(0f);
        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(d).setInterpolator(new OvershootInterpolator(1.4f)).start();
    }

    public static void press(final View v) {
        final long d = Theme.dur(90);
        if (d == 0) return;
        v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(d).withEndAction(new Runnable() {
            @Override public void run() { v.animate().scaleX(1f).scaleY(1f).setDuration(d).start(); }
        }).start();
    }

    public static void shake(final View v) {
        final long d = Theme.dur(60);
        if (d == 0) return;
        final float o = dp(v.getContext(), 8);
        final float[] steps = {o, -o, o / 2, 0};
        final int[] i = {0};
        final Runnable[] next = new Runnable[1];
        next[0] = new Runnable() {
            @Override public void run() {
                if (i[0] >= steps.length) return;
                v.animate().translationX(steps[i[0]++]).setDuration(d).withEndAction(next[0]).start();
            }
        };
        next[0].run();
    }

    // ------------------------------------------------------------ diálogos

    /** Diálogo glass genérico, centralizado. Retorna o Dialog já exibido. */
    public static Dialog dialog(Activity a, String title, String message, View extra,
                                String okLabel, final Runnable ok, String cancelLabel, boolean dangerOk) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = vbox(a);
        GradientDrawable bg = solid(a, Theme.dark ? 0xF2161618 : 0xF7FFFFFF, 30);
        bg.setStroke(dp(a, 1), Theme.stroke);
        box.setBackground(bg);
        int p = dp(a, 22);
        box.setPadding(p, p, p, dp(a, 18));
        if (title != null) box.addView(centered(h2(a, title)));
        if (message != null) {
            TextView m = centered(body(a, message));
            m.setPadding(0, dp(a, 8), 0, dp(a, 4));
            box.addView(m);
        }
        if (extra != null) box.addView(extra, margins(lp(MATCH, WRAP), a, 0, 14, 0, 0));
        LinearLayout btns = hbox(a);
        btns.setPadding(0, dp(a, 16), 0, 0);
        if (cancelLabel != null) {
            LinearLayout cb = button(a, cancelLabel, null, 1, new View.OnClickListener() {
                @Override public void onClick(View v) { d.dismiss(); }
            });
            cb.setLayoutParams(lp(0, WRAP, 1f));
            btns.addView(cb);
        }
        if (okLabel != null) {
            LinearLayout ob = button(a, okLabel, null, dangerOk ? 2 : 0, new View.OnClickListener() {
                @Override public void onClick(View v) { if (ok != null) ok.run(); d.dismiss(); }
            });
            ob.setLayoutParams(margins(lp(0, WRAP, 1f), a, cancelLabel != null ? 10 : 0, 0, 0, 0));
            btns.addView(ob);
        }
        box.addView(btns);
        ScrollView sv = scroll(a, box);
        FrameLayout wrap = new FrameLayout(a);
        wrap.setPadding(dp(a, 18), dp(a, 18), dp(a, 18), dp(a, 18));
        wrap.addView(sv);
        d.setContentView(wrap);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int maxW = Math.min(a.getResources().getDisplayMetrics().widthPixels, dp(a, 500));
            w.setLayout(maxW, WindowManager.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.6f);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        d.show();
        popIn(box);
        return d;
    }

    public static void alert(Activity a, String title, String message) {
        dialog(a, title, message, null, "OK", null, null, false);
    }

    public static void confirm(Activity a, String title, String message, String okLabel, boolean danger, Runnable ok) {
        dialog(a, title, message, null, okLabel, ok, "Cancelar", danger);
    }

    /** Diálogo com vários campos de texto. */
    public static void prompt(Activity a, String title, String[] hints, String[] initial, boolean[] multiline, String okLabel, final OnTexts on) {
        LinearLayout fields = vbox(a);
        final EditText[] es = new EditText[hints.length];
        for (int i = 0; i < hints.length; i++) {
            boolean ml = multiline != null && multiline[i];
            es[i] = ml ? area(a, hints[i], 4) : input(a, hints[i], hints[i].toLowerCase(Locale.ROOT).contains("senha"));
            if (initial != null && initial[i] != null) es[i].setText(initial[i]);
            fields.addView(es[i]);
        }
        dialog(a, title, null, fields, okLabel, new Runnable() {
            @Override public void run() {
                String[] out = new String[es.length];
                for (int i = 0; i < es.length; i++) out[i] = es[i].getText().toString();
                on.on(out);
            }
        }, "Cancelar", false);
    }

    public static void choose(Activity a, String title, String[] options, final OnIndex on) {
        LinearLayout list = vbox(a);
        final Dialog[] ref = new Dialog[1];
        for (int i = 0; i < options.length; i++) {
            final int idx = i;
            list.addView(row(a, null, options[i], null, new View.OnClickListener() {
                @Override public void onClick(View v) { if (ref[0] != null) ref[0].dismiss(); on.on(idx); }
            }));
        }
        ref[0] = dialog(a, title, null, list, null, null, "Cancelar", false);
    }

    /** Mostra um texto longo (ex.: código) num diálogo com rolagem própria. */
    public static void showText(Activity a, String title, String text, boolean monospace) {
        TextView t = monospace ? mono(a, text) : body(a, text);
        t.setTextIsSelectable(true);
        LinearLayout box = vbox(a);
        box.setBackground(solid(a, Theme.dark ? 0x55000000 : 0x0F000000, 18));
        int p = dp(a, 14);
        box.setPadding(p, p, p, p);
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(a);
        hs.addView(t);
        box.addView(hs);
        ScrollView sv = scroll(a, box);
        sv.setLayoutParams(lp(MATCH, Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.5f)));
        LinearLayout wrap = vbox(a);
        wrap.addView(sv);
        dialog(a, title, null, wrap, "Fechar", null, null, false);
    }

    // ------------------------------------------------------------ utilidades

    /** Aviso rápido: dentro de uma tela vira o aviso flutuante de vidro; fora, Toast normal. */
    public static void toast(Context c, String msg) {
        if (c instanceof Activity && !((Activity) c).isFinishing()) {
            String m = msg.toLowerCase(Locale.ROOT);
            boolean bad = m.contains("não") || m.contains("inválid") || m.contains("erro") || m.contains("precisa") || m.contains("só ");
            Fx.snack((Activity) c, msg, !bad);
            return;
        }
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    public static void copy(Context c, String label, String text) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(label, text));
        toast(c, "Copiado!");
    }

    /** Abre um link; se estiver vazio mostra "Em breve". */
    public static void open(Context c, String url) {
        if (url == null || url.trim().isEmpty()) { toast(c, "Em breve!"); return; }
        try {
            c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim())));
        } catch (Exception e) {
            toast(c, "Não foi possível abrir o link");
        }
    }

    public static String coins(long v) { return NumberFormat.getIntegerInstance(new Locale("pt", "BR")).format(v); }

    public static String date(long ms) { return new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("pt", "BR")).format(new Date(ms)); }

    public static String day(long ms) { return new SimpleDateFormat("dd/MM/yyyy", new Locale("pt", "BR")).format(new Date(ms)); }

    public static String time(long ms) { return new SimpleDateFormat("HH:mm", new Locale("pt", "BR")).format(new Date(ms)); }

    public static String ago(long ms) {
        long s = (System.currentTimeMillis() - ms) / 1000;
        if (s < 60) return "agora";
        if (s < 3600) return (s / 60) + " min";
        if (s < 86400) return (s / 3600) + " h";
        if (s < 86400 * 7) return (s / 86400) + " d";
        return new SimpleDateFormat("dd/MM", new Locale("pt", "BR")).format(new Date(ms));
    }

    /** Horário estilo WhatsApp: hoje = HH:mm, ontem, ou data. */
    public static String chatTime(long ms) {
        long dayMs = 86400000L;
        long today = System.currentTimeMillis() / dayMs, d = ms / dayMs;
        if (d == today) return time(ms);
        if (d == today - 1) return "Ontem";
        return new SimpleDateFormat("dd/MM", new Locale("pt", "BR")).format(new Date(ms));
    }

    public static int roleColor(String role) {
        if ("admin".equals(role)) return Theme.danger;
        if ("staff".equals(role)) return Theme.info;
        if ("vip".equals(role)) return Theme.warn;
        return Theme.textFaint;
    }

    public static String roleLabel(String role) {
        if ("admin".equals(role)) return "ADMIN";
        if ("staff".equals(role)) return "STAFF";
        if ("vip".equals(role)) return "VIP";
        return "MEMBRO";
    }
}
