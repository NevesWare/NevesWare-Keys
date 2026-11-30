package com.flowlabs.me;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Estilo visual do app: minimalista, escuro, "vidro" (glass).
 * Todas as telas usam estas peças para ficar tudo com a mesma cara.
 */
public final class Ui {
    private Ui() {}

    public static final int WHITE = 0xFFFFFFFF;
    public static final int MUTED = 0xFF9A9AA2;
    public static final int FAINT = 0xFF6E6E76;
    public static final int GLASS = 0x12FFFFFF;
    public static final int GLASS_EDGE = 0x1CFFFFFF;
    public static final int DANGER = 0xFFFF6B6B;
    public static final int OK = 0xFF7CF5B5;

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    /** Fundo escuro com brilho suave no canto, como no FlowLabs Studio. */
    public static Drawable background(Context c) {
        boolean amoled = Store.get(c).amoled();
        GradientDrawable g = new GradientDrawable();
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientCenter(0.15f, 0.1f);
        g.setGradientRadius(c.getResources().getDisplayMetrics().heightPixels * 0.75f);
        g.setColors(amoled ? new int[]{0xFF141416, 0xFF050506, 0xFF000000} : new int[]{0xFF2C2C30, 0xFF161618, 0xFF0C0C0D});
        return g;
    }

    public static void setupWindow(Activity a) {
        Window w = a.getWindow();
        w.getDecorView().setBackground(background(a));
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Store.get(a).amoled() ? 0xFF000000 : 0xFF0C0C0D);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
    }

    public static GradientDrawable glass(Context c, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0x17FFFFFF, 0x0AFFFFFF});
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(Math.max(1, dp(c, 1)), GLASS_EDGE);
        return g;
    }

    public static Drawable ripple(Drawable content) {
        return new RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), content, null);
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    public static TextView title(Context c, String s) {
        TextView t = text(c, s, 32, WHITE, true);
        t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        t.setLetterSpacing(-0.01f);
        return t;
    }

    public static TextView subtitle(Context c, String s) {
        return text(c, s, 15, MUTED, false);
    }

    public static TextView section(Context c, String s) {
        TextView t = text(c, s.toUpperCase(), 12, FAINT, true);
        t.setLetterSpacing(0.16f);
        t.setPadding(dp(c, 6), dp(c, 24), 0, dp(c, 10));
        return t;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = column(c);
        l.setBackground(glass(c, 26));
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams matchWrap(Context c, int topDp) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        l.topMargin = dp(c, topDp);
        return l;
    }

    public static EditText input(Context c, String hint, boolean password) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setTextColor(WHITE);
        e.setHintTextColor(FAINT);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setBackground(glass(c, 22));
        int p = dp(c, 18);
        e.setPadding(p, 0, p, 0);
        e.setMinHeight(dp(c, 56));
        if (password) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            e.setTransformationMethod(PasswordTransformationMethod.getInstance());
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT);
        }
        return e;
    }

    public static TextView fieldLabel(Context c, String s) {
        TextView t = text(c, s, 14, MUTED, false);
        t.setPadding(dp(c, 6), dp(c, 14), 0, dp(c, 8));
        return t;
    }

    /** Botão principal: pílula branca com degradê, texto preto (igual ao "Entrar" do FlowLabs Studio). */
    public static TextView primary(Context c, String s, View.OnClickListener l) {
        TextView b = text(c, s, 17, 0xFF0E0E10, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFFFFFFFF, 0xFFD6D6DA});
        g.setCornerRadius(dp(c, 100));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), g, null));
        b.setMinHeight(dp(c, 56));
        b.setOnClickListener(l);
        b.setElevation(dp(c, 2));
        return b;
    }

    /** Botão secundário de vidro. */
    public static TextView ghost(Context c, String s, View.OnClickListener l) {
        TextView b = text(c, s, 15, WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(ripple(glass(c, 100)));
        b.setMinHeight(dp(c, 48));
        int p = dp(c, 18);
        b.setPadding(p, 0, p, 0);
        b.setOnClickListener(l);
        return b;
    }

    /** Pílula pequena com ícone (Discord, Site...). */
    public static LinearLayout pill(Context c, String icon, String s, View.OnClickListener l) {
        LinearLayout r = row(c);
        r.setBackground(ripple(glass(c, 100)));
        int p = dp(c, 14);
        r.setPadding(p, dp(c, 9), p + dp(c, 2), dp(c, 9));
        ImageView iv = new ImageView(c);
        iv.setImageDrawable(new Icon(icon, 0xFFD0D0D6, dp(c, 18)));
        r.addView(iv, lp(dp(c, 18), dp(c, 18)));
        TextView t = text(c, s, 13, 0xFFD0D0D6, true);
        t.setPadding(dp(c, 8), 0, 0, 0);
        r.addView(t);
        r.setOnClickListener(l);
        return r;
    }

    public static FrameLayout iconButton(Context c, String icon, int sizeDp, View.OnClickListener l) {
        FrameLayout f = new FrameLayout(c);
        GradientDrawable g = glass(c, sizeDp / 2f);
        f.setBackground(ripple(g));
        ImageView iv = new ImageView(c);
        iv.setImageDrawable(new Icon(icon, WHITE, dp(c, 22)));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(c, 22), dp(c, 22), Gravity.CENTER);
        f.addView(iv, p);
        f.setOnClickListener(l);
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return f;
    }

    public static TextView chip(Context c, String s, boolean selected, View.OnClickListener l) {
        TextView t = text(c, s, 14, selected ? 0xFF0E0E10 : WHITE, true);
        GradientDrawable g;
        if (selected) {
            g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFFFFFFFF, 0xFFDADADF});
            g.setCornerRadius(dp(c, 100));
        } else {
            g = glass(c, 100);
        }
        t.setBackground(ripple(g));
        t.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
        t.setOnClickListener(l);
        return t;
    }

    /** Linha de lista: ícone, título, subtítulo e seta. */
    public static LinearLayout listRow(Context c, String icon, int iconColor, String title, String sub, View.OnClickListener l) {
        LinearLayout r = row(c);
        r.setPadding(dp(c, 4), dp(c, 12), dp(c, 4), dp(c, 12));
        if (l != null) {
            r.setBackground(new RippleDrawable(ColorStateList.valueOf(0x18FFFFFF), null, new GradientDrawable()));
            r.setOnClickListener(l);
        }
        if (icon != null) {
            ImageView iv = new ImageView(c);
            iv.setImageDrawable(new Icon(icon, iconColor, dp(c, 24)));
            LinearLayout.LayoutParams ip = lp(dp(c, 24), dp(c, 24));
            ip.rightMargin = dp(c, 16);
            ip.leftMargin = dp(c, 4);
            r.addView(iv, ip);
        }
        LinearLayout col = column(c);
        col.addView(text(c, title, 16, iconColor == DANGER ? DANGER : WHITE, false));
        if (sub != null && sub.length() > 0) {
            TextView st = text(c, sub, 13, MUTED, false);
            st.setPadding(0, dp(c, 2), 0, 0);
            col.addView(st);
        }
        r.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (l != null) {
            ImageView ch = new ImageView(c);
            ch.setImageDrawable(new Icon("chevron", FAINT, dp(c, 18)));
            r.addView(ch, lp(dp(c, 18), dp(c, 18)));
        }
        return r;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(0x14FFFFFF);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f)));
        p.leftMargin = dp(c, 44);
        v.setLayoutParams(p);
        return v;
    }

    public static Switch styledSwitch(Context c, boolean checked) {
        Switch s = new Switch(c);
        s.setChecked(checked);
        int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
        s.setThumbTintList(new ColorStateList(states, new int[]{0xFF0E0E10, 0xFF9A9AA2}));
        s.setTrackTintList(new ColorStateList(states, new int[]{0xFFFFFFFF, 0x33FFFFFF}));
        return s;
    }

    public interface OnToggle { void toggled(boolean on); }

    public static LinearLayout switchRow(Context c, String title, String sub, boolean checked, final OnToggle t) {
        LinearLayout r = row(c);
        r.setPadding(dp(c, 4), dp(c, 10), 0, dp(c, 10));
        LinearLayout col = column(c);
        col.addView(text(c, title, 16, WHITE, false));
        if (sub != null) {
            TextView st = text(c, sub, 13, MUTED, false);
            st.setPadding(0, dp(c, 2), dp(c, 8), 0);
            col.addView(st);
        }
        r.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final Switch s = styledSwitch(c, checked);
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, boolean on) { t.toggled(on); }
        });
        r.addView(s);
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { s.toggle(); }
        });
        return r;
    }

    public interface OnValue { void value(int v); }

    public static LinearLayout seekRow(Context c, String title, int value, int max, final String suffix, final OnValue cb) {
        LinearLayout col = column(c);
        col.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 4));
        LinearLayout head = row(c);
        head.addView(text(c, title, 15, WHITE, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView val = text(c, value + suffix, 14, MUTED, false);
        head.addView(val);
        col.addView(head);
        SeekBar sb = new SeekBar(c);
        sb.setMax(max);
        sb.setProgress(value);
        sb.setProgressTintList(ColorStateList.valueOf(WHITE));
        sb.setThumbTintList(ColorStateList.valueOf(WHITE));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(0x44FFFFFF));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                val.setText(p + suffix);
                if (user) cb.value(p);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        col.addView(sb, matchWrap(c, 4));
        return col;
    }

    public static void toast(Context c, String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    public static AlertDialog.Builder dialog(Context c) {
        return new AlertDialog.Builder(c, android.R.style.Theme_DeviceDefault_Dialog_Alert);
    }

    public interface OnText { void text(String s); }

    /** Caixa de diálogo com um campo de texto. */
    public static void prompt(Context c, String title, String hint, String value, boolean password, int inputType, final OnText cb) {
        final EditText e = input(c, hint, password);
        if (inputType != 0) e.setInputType(inputType);
        if (value != null) e.setText(value);
        FrameLayout f = new FrameLayout(c);
        int p = dp(c, 20);
        f.setPadding(p, dp(c, 8), p, 0);
        f.addView(e);
        dialog(c).setTitle(title).setView(f)
                .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { cb.text(e.getText().toString()); }
                })
                .setNegativeButton("Cancelar", null).show();
    }

    public static void confirm(Context c, String title, String msg, String yes, final Runnable onYes) {
        dialog(c).setTitle(title).setMessage(msg)
                .setPositiveButton(yes, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { onYes.run(); }
                })
                .setNegativeButton("Cancelar", null).show();
    }

    public static TextView footer(Context c) {
        TextView t = text(c, "© 2026 FlowLabs Studio. Todos os direitos reservados.", 12, FAINT, false);
        t.setGravity(Gravity.CENTER);
        return t;
    }
}
