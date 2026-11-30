package com.flowlabs.studio;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Kit de interface "glass" (vidro fosco) do Studio, tudo feito em codigo.
 * Fundo escuro com gradiente roxo/azul, paineis translucidos com borda fina,
 * cantos arredondados, folhas de baixo (bottom sheets) e icones desenhados.
 */
public class Ui {

    // ---------- Paleta (muda com o tema: preto, branco ou roxo) ----------
    public static int FUNDO_1 = 0xFF050505;
    public static int FUNDO_2 = 0xFF111111;
    public static int FUNDO_3 = 0xFF0A0A0A;
    public static int ROXO = 0xFF8B7CFF;
    public static int AZUL = 0xFF4FC3F7;
    public static int ROSA = 0xFFFF6FB5;
    public static int VERDE = 0xFF5BE3A5;
    public static int AMARELO = 0xFFFFC857;
    public static int VERMELHO = 0xFFFF5C7A;
    public static int TEXTO = 0xFFF5F5F5;
    public static int TEXTO_2 = 0xFFA8A8A8;
    public static int TEXTO_3 = 0xFF6A6A6A;
    public static int VIDRO = 0x14FFFFFF;
    public static int VIDRO_FORTE = 0x26FFFFFF;
    public static int VIDRO_ESCURO = 0xD9101010;
    public static int BORDA = 0x24FFFFFF;
    /** Cor principal dos botoes (gradiente DESTAQUE -> DESTAQUE_2) e do texto em cima deles. */
    public static int DESTAQUE = 0xFFFFFFFF;
    public static int DESTAQUE_2 = 0xFFD9D9D9;
    public static int TEXTO_BOTAO = 0xFF000000;
    public static int FOLHA_1 = 0xF51A1A1A, FOLHA_2 = 0xF70E0E0E;
    public static int[] MANCHAS = {0x30FFFFFF, 0x1EFFFFFF, 0x18FFFFFF};
    public static boolean CLARO = false;
    public static String TEMA = "preto";
    public static boolean EFEITOS = true;
    /** Acessibilidade e aparencia (Configuracoes): escala do texto, animacoes, vibrar ao tocar, alto contraste. */
    public static float ESCALA = 1f;
    public static boolean ANIMAR = true, VIBRAR_TOQUE = false, ALTO_CONTRASTE = false, SEGURO = false;

    /** Le o tema escolhido em Ajustes e ajusta a paleta. Chamado em cada tela. */
    public static void aplicarTema(Context c) {
        android.content.SharedPreferences p = c.getSharedPreferences("studio", Context.MODE_PRIVATE);
        String t = p.getString("tema", "preto");
        EFEITOS = p.getBoolean("efeitos", true);
        ESCALA = p.getFloat("escalaTexto", 1f);
        Projeto.PREFIXO = p.getString("prefixoPacote", "com.flowlabs");
        ANIMAR = p.getBoolean("animacoes", true);
        VIBRAR_TOQUE = p.getBoolean("vibrarToque", false);
        ALTO_CONTRASTE = p.getBoolean("altoContraste", false);
        SEGURO = p.getBoolean("bloquearCaptura", false);
        TEMA = t;
        if (t.equals("branco")) {
            CLARO = true;
            FUNDO_1 = 0xFFF4F4F4; FUNDO_2 = 0xFFFFFFFF; FUNDO_3 = 0xFFE9E9E9;
            TEXTO = 0xFF111111; TEXTO_2 = 0xFF5C5C5C; TEXTO_3 = 0xFF9A9A9A;
            VIDRO = 0x0D000000; VIDRO_FORTE = 0x1A000000; VIDRO_ESCURO = 0xE6FFFFFF; BORDA = 0x1F000000;
            DESTAQUE = 0xFF111111; DESTAQUE_2 = 0xFF3A3A3A; TEXTO_BOTAO = 0xFFFFFFFF;
            FOLHA_1 = 0xF7FFFFFF; FOLHA_2 = 0xF7F2F2F2;
            MANCHAS = new int[]{0x14000000, 0x0C000000, 0x0A000000};
            ROXO = 0xFF6C5CE7; AZUL = 0xFF1E88E5; VERDE = 0xFF0FA36B; AMARELO = 0xFFD99100; ROSA = 0xFFD63384; VERMELHO = 0xFFE0314B;
        } else if (t.equals("roxo")) {
            CLARO = false;
            FUNDO_1 = 0xFF0B0820; FUNDO_2 = 0xFF151038; FUNDO_3 = 0xFF0A1A3A;
            TEXTO = 0xFFF3F1FF; TEXTO_2 = 0xFFA9A3CC; TEXTO_3 = 0xFF6E6894;
            VIDRO = 0x1AFFFFFF; VIDRO_FORTE = 0x2BFFFFFF; VIDRO_ESCURO = 0xCC120E2E; BORDA = 0x26FFFFFF;
            DESTAQUE = 0xFF8B7CFF; DESTAQUE_2 = 0xFF5C7CFF; TEXTO_BOTAO = 0xFFFFFFFF;
            FOLHA_1 = 0xF01E1846; FOLHA_2 = 0xF2110D2A;
            MANCHAS = new int[]{0x667C5CFF, 0x553A8DFF, 0x44C04BFF};
            ROXO = 0xFF8B7CFF; AZUL = 0xFF4FC3F7; VERDE = 0xFF5BE3A5; AMARELO = 0xFFFFC857; ROSA = 0xFFFF6FB5; VERMELHO = 0xFFFF5C7A;
        } else {
            TEMA = "preto";
            CLARO = false;
            FUNDO_1 = 0xFF050505; FUNDO_2 = 0xFF141414; FUNDO_3 = 0xFF0A0A0A;
            TEXTO = 0xFFF5F5F5; TEXTO_2 = 0xFFA8A8A8; TEXTO_3 = 0xFF6A6A6A;
            VIDRO = 0x14FFFFFF; VIDRO_FORTE = 0x26FFFFFF; VIDRO_ESCURO = 0xD9121212; BORDA = 0x24FFFFFF;
            DESTAQUE = 0xFFFFFFFF; DESTAQUE_2 = 0xFFD6D6D6; TEXTO_BOTAO = 0xFF000000;
            FOLHA_1 = 0xF51C1C1C; FOLHA_2 = 0xF70E0E0E;
            MANCHAS = new int[]{0x2EFFFFFF, 0x1CFFFFFF, 0x16FFFFFF};
            ROXO = 0xFFB9B2FF; AZUL = 0xFF7FD3FF; VERDE = 0xFF7DEBB8; AMARELO = 0xFFFFD27A; ROSA = 0xFFFF8CC6; VERMELHO = 0xFFFF6B85;
        }
        if (ALTO_CONTRASTE) {
            TEXTO = CLARO ? 0xFF000000 : 0xFFFFFFFF;
            TEXTO_2 = CLARO ? 0xFF262626 : 0xFFE0E0E0;
            TEXTO_3 = CLARO ? 0xFF4A4A4A : 0xFFB8B8B8;
            BORDA = CLARO ? 0x66000000 : 0x80FFFFFF;
            VIDRO_FORTE = CLARO ? 0x2E000000 : 0x40FFFFFF;
        }
    }

    public static android.content.SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("studio", Context.MODE_PRIVATE);
    }

    public static Typeface FONTE = Typeface.create("sans-serif", Typeface.NORMAL);
    public static Typeface FONTE_MEDIA = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static Typeface FONTE_LEVE = Typeface.create("sans-serif-light", Typeface.NORMAL);

    public interface Texto { void ok(String valor); }
    public interface Escolha { void ok(int indice); }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    public static int alfa(int cor, int a) {
        return (cor & 0x00FFFFFF) | ((a & 0xFF) << 24);
    }

    // ---------- Janela e fundo ----------

    /** Prepara a janela (barras transparentes) e devolve a raiz com o fundo animado. */
    public static FrameLayout janela(Activity a) {
        aplicarTema(a);
        Window w = a.getWindow();
        int f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
        if (CLARO && Build.VERSION.SDK_INT >= 23) f |= 0x00002000; // barra de status com icones escuros
        if (CLARO && Build.VERSION.SDK_INT >= 26) f |= 0x00000010; // barra de navegacao clara
        w.getDecorView().setSystemUiVisibility(f);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(FUNDO_1);
        if (SEGURO) w.addFlags(WindowManager.LayoutParams.FLAG_SECURE); else w.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        FrameLayout raiz = new FrameLayout(a);
        raiz.setBackgroundColor(FUNDO_1);
        Fundo fundo = new Fundo(a);
        raiz.addView(fundo, new FrameLayout.LayoutParams(-1, -1));
        if (EFEITOS) desfocar(fundo, 60);
        return raiz;
    }

    public static int alturaStatus(Context c) {
        int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(c, 24);
    }

    /** Desfoque real (RenderEffect, Android 12+) via reflexao, porque o compileSdk e 29. */
    public static boolean desfocar(View v, float raio) {
        if (Build.VERSION.SDK_INT < 31) return false;
        try {
            Class<?> re = Class.forName("android.graphics.RenderEffect");
            Method cria = re.getMethod("createBlurEffect", float.class, float.class, Shader.TileMode.class);
            Object efeito = cria.invoke(null, raio, raio, Shader.TileMode.CLAMP);
            Method set = View.class.getMethod("setRenderEffect", re);
            set.invoke(v, efeito);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Desfoque do que esta atras de um dialogo (Android 12+). */
    public static void desfocarAtras(Window w, int raio) {
        if (Build.VERSION.SDK_INT < 31) return;
        try {
            w.addFlags(0x00000004); // FLAG_BLUR_BEHIND
            WindowManager.LayoutParams lp = w.getAttributes();
            Method m = WindowManager.LayoutParams.class.getMethod("setBlurBehindRadius", int.class);
            m.invoke(lp, raio);
            w.setAttributes(lp);
        } catch (Throwable t) { }
    }

    /** Fundo: gradiente escuro + manchas de luz roxa/azul que se movem devagar. */
    public static class Fundo extends View {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        long t0 = System.currentTimeMillis();
        boolean animar = true;

        public Fundo(Context c) { super(c); }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) return;
            p.setShader(new LinearGradient(0, 0, w * 0.3f, h, new int[]{FUNDO_2, FUNDO_1, FUNDO_3}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            float t = (System.currentTimeMillis() - t0) / 9000f;
            mancha(c, w * (0.15f + 0.08f * (float) Math.sin(t)), h * (0.12f + 0.05f * (float) Math.cos(t * 0.7)), w * 0.75f, MANCHAS[0]);
            mancha(c, w * (0.95f + 0.06f * (float) Math.cos(t * 0.8)), h * (0.45f + 0.06f * (float) Math.sin(t * 0.6)), w * 0.7f, MANCHAS[1]);
            mancha(c, w * (0.30f + 0.07f * (float) Math.sin(t * 0.5)), h * (0.92f + 0.03f * (float) Math.cos(t)), w * 0.8f, MANCHAS[2]);
            p.setShader(null);
            if (animar && EFEITOS) postInvalidateDelayed(110);
        }

        void mancha(Canvas c, float x, float y, float r, int cor) {
            p.setShader(new RadialGradient(x, y, r, cor, cor & 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r, p);
        }

        @Override
        protected void onDetachedFromWindow() { animar = false; super.onDetachedFromWindow(); }
    }

    // ---------- Fundos de vidro ----------

    public static GradientDrawable vidro(Context c, int raioDp) {
        return vidro(c, raioDp, VIDRO, BORDA);
    }

    public static GradientDrawable vidro(Context c, int raioDp, int cor, int borda) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{cor, alfa(cor, Math.max(0, Color.alpha(cor) - 14))});
        g.setCornerRadius(dp(c, raioDp));
        if (borda != 0) g.setStroke(Math.max(1, dp(c, 1)), borda);
        return g;
    }

    public static Drawable toque(Context c, Drawable base, int raioDp) {
        GradientDrawable mascara = new GradientDrawable();
        mascara.setColor(0xFFFFFFFF);
        mascara.setCornerRadius(dp(c, raioDp));
        return new RippleDrawable(ColorStateList.valueOf(alfa(TEXTO, 0x26)), base, mascara);
    }

    public static GradientDrawable gradiente(Context c, int raioDp, int a, int b) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{a, b});
        g.setCornerRadius(dp(c, raioDp));
        return g;
    }

    /** Painel de vidro (LinearLayout vertical). */
    public static LinearLayout painel(Context c, int raioDp, int padDp) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(vidro(c, raioDp));
        int p = dp(c, padDp);
        l.setPadding(p, p, p, p);
        l.setElevation(dp(c, 2));
        return l;
    }

    // ---------- Textos ----------

    public static TextView texto(Context c, String s, float sp, int cor) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp * ESCALA);
        t.setTextColor(cor);
        t.setTypeface(FONTE);
        t.setIncludeFontPadding(true);
        return t;
    }

    public static TextView titulo(Context c, String s, float sp) {
        TextView t = texto(c, s, sp, TEXTO);
        t.setTypeface(FONTE_MEDIA);
        t.setLetterSpacing(0.01f);
        return t;
    }

    public static TextView chip(Context c, String s, int cor) {
        TextView t = texto(c, s, 10, cor);
        t.setTypeface(FONTE_MEDIA);
        t.setLetterSpacing(0.08f);
        t.setPadding(dp(c, 8), dp(c, 2), dp(c, 8), dp(c, 2));
        t.setBackground(vidro(c, 20, alfa(cor, 0x22), alfa(cor, 0x55)));
        return t;
    }

    // ---------- Botoes ----------

    public static TextView botao(Context c, String s, View.OnClickListener ok) {
        TextView b = texto(c, s, 15, TEXTO_BOTAO);
        b.setTypeface(FONTE_MEDIA);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 22), dp(c, 13), dp(c, 22), dp(c, 13));
        b.setBackground(toque(c, gradiente(c, 24, DESTAQUE, DESTAQUE_2), 24));
        b.setElevation(dp(c, 4));
        b.setOnClickListener(ok);
        pressionar(b);
        return b;
    }

    public static TextView botaoVidro(Context c, String s, View.OnClickListener ok) {
        TextView b = texto(c, s, 14, TEXTO);
        b.setTypeface(FONTE_MEDIA);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 18), dp(c, 11), dp(c, 18), dp(c, 11));
        b.setBackground(toque(c, vidro(c, 22), 22));
        b.setOnClickListener(ok);
        pressionar(b);
        return b;
    }

    /** Botao redondo com icone. */
    public static ImageView icone(Context c, String nome, int tamDp, View.OnClickListener ok) {
        ImageView v = new ImageView(c);
        v.setImageDrawable(new Icone(nome, TEXTO));
        int p = dp(c, tamDp * 0.27f);
        v.setPadding(p, p, p, p);
        v.setBackground(toque(c, vidro(c, tamDp / 2, VIDRO, BORDA), tamDp / 2));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, tamDp), dp(c, tamDp)));
        v.setOnClickListener(ok);
        v.setContentDescription(nome);
        pressionar(v);
        return v;
    }

    /** Botao flutuante principal (gradiente). */
    public static ImageView fab(Context c, String nome, View.OnClickListener ok) {
        ImageView v = new ImageView(c);
        v.setImageDrawable(new Icone(nome, TEXTO_BOTAO));
        int p = dp(c, 16);
        v.setPadding(p, p, p, p);
        v.setBackground(toque(c, gradiente(c, 30, DESTAQUE, DESTAQUE_2), 30));
        v.setElevation(dp(c, 10));
        v.setOnClickListener(ok);
        pressionar(v);
        return v;
    }

    /** Animacao curta ao tocar (encolhe um pouco). */
    public static void pressionar(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View view, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    if (VIBRAR_TOQUE) view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                    if (ANIMAR) view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90).start();
                } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                }
                return false;
            }
        });
    }

    public static void entrar(View v, int ordem) {
        if (!ANIMAR) return;
        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 14));
        v.animate().alpha(1f).translationY(0).setStartDelay(Math.min(ordem, 12) * 35L).setDuration(260)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    // ---------- Barra de topo ----------

    /** Barra superior minimalista: [voltar] titulo/subtitulo ... [acoes] */
    public static LinearLayout barraTopo(final Activity a, String titulo, String sub, boolean voltar) {
        LinearLayout barra = new LinearLayout(a);
        barra.setOrientation(LinearLayout.HORIZONTAL);
        barra.setGravity(Gravity.CENTER_VERTICAL);
        barra.setPadding(dp(a, 14), alturaStatus(a) + dp(a, 8), dp(a, 10), dp(a, 8));
        if (voltar) {
            ImageView v = icone(a, "voltar", 40, new View.OnClickListener() {
                public void onClick(View x) { a.onBackPressed(); }
            });
            barra.addView(v);
            espaco(barra, 10);
        }
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView t = titulo(a, titulo, voltar ? 18 : 26);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setTag("titulo");
        tx.addView(t);
        if (sub != null) {
            TextView s = texto(a, sub, 12, TEXTO_2);
            s.setSingleLine(true);
            s.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            s.setTag("sub");
            tx.addView(s);
        }
        barra.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        return barra;
    }

    public static void espaco(LinearLayout l, int dp) {
        View v = new View(l.getContext());
        if (l.getOrientation() == LinearLayout.HORIZONTAL) l.addView(v, new LinearLayout.LayoutParams(dp(l.getContext(), dp), 1));
        else l.addView(v, new LinearLayout.LayoutParams(1, dp(l.getContext(), dp)));
    }

    // ---------- Avisos ----------

    public static void aviso(Context c, String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    // ---------- Folha de baixo (bottom sheet) ----------

    public static class Folha {
        public final Dialog dialogo;
        public final LinearLayout corpo;
        final LinearLayout caixa;
        final Context c;

        public Folha(Context c, String titulo) {
            this.c = c;
            dialogo = new Dialog(c, android.R.style.Theme_Material_NoActionBar_Fullscreen);
            dialogo.requestWindowFeature(Window.FEATURE_NO_TITLE);
            FrameLayout fora = new FrameLayout(c);
            fora.setBackgroundColor(CLARO ? 0x33000000 : 0x66000000);
            fora.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { fechar(); }
            });
            caixa = new LinearLayout(c);
            caixa.setOrientation(LinearLayout.VERTICAL);
            caixa.setBackground(vidroFolha(c));
            caixa.setClickable(true);
            caixa.setPadding(dp(c, 8), dp(c, 10), dp(c, 8), dp(c, 18));
            View pega = new View(c);
            pega.setBackground(gradiente(c, 3, alfa(TEXTO, 0x55), alfa(TEXTO, 0x55)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, 38), dp(c, 4));
            lp.gravity = Gravity.CENTER_HORIZONTAL;
            lp.bottomMargin = dp(c, 10);
            caixa.addView(pega, lp);
            if (titulo != null) {
                TextView t = titulo(c, titulo, 16);
                t.setGravity(Gravity.CENTER);
                t.setPadding(dp(c, 14), dp(c, 2), dp(c, 14), dp(c, 10));
                caixa.addView(t, new LinearLayout.LayoutParams(-1, -2));
            }
            ScrollView sv = new ScrollView(c);
            sv.setVerticalScrollBarEnabled(false);
            corpo = new LinearLayout(c);
            corpo.setOrientation(LinearLayout.VERTICAL);
            sv.addView(corpo);
            caixa.addView(sv, new LinearLayout.LayoutParams(-1, -2));
            FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
            fl.leftMargin = dp(c, 8);
            fl.rightMargin = dp(c, 8);
            fl.bottomMargin = dp(c, 8);
            fora.addView(caixa, fl);
            dialogo.setContentView(fora);
            Window w = dialogo.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                w.setLayout(-1, -1);
                w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
                desfocarAtras(w, 40);
            }
        }

        public Folha item(String icone, String texto, final Runnable acao) {
            return item(icone, texto, null, acao);
        }

        public Folha item(String icone, String texto, String detalhe, final Runnable acao) {
            LinearLayout l = new LinearLayout(c);
            l.setOrientation(LinearLayout.HORIZONTAL);
            l.setGravity(Gravity.CENTER_VERTICAL);
            l.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
            l.setBackground(toque(c, new ColorDrawable(0), 16));
            if (icone != null) {
                ImageView iv = new ImageView(c);
                iv.setImageDrawable(new Icone(icone, icone.equals("lixeira") ? VERMELHO : TEXTO));
                l.addView(iv, new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));
                espaco(l, 16);
            }
            LinearLayout tx = new LinearLayout(c);
            tx.setOrientation(LinearLayout.VERTICAL);
            TextView t = texto(c, texto, 15, "lixeira".equals(icone) ? VERMELHO : TEXTO);
            tx.addView(t);
            if (detalhe != null) tx.addView(texto(c, detalhe, 12, TEXTO_2));
            l.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            l.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    fechar();
                    if (acao != null) acao.run();
                }
            });
            corpo.addView(l);
            return this;
        }

        public Folha separador() {
            View v = new View(c);
            v.setBackgroundColor(alfa(TEXTO, 0x14));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
            lp.setMargins(dp(c, 14), dp(c, 6), dp(c, 14), dp(c, 6));
            corpo.addView(v, lp);
            return this;
        }

        public Folha view(View v) {
            corpo.addView(v);
            return this;
        }

        public void mostrar() {
            dialogo.show();
            caixa.setTranslationY(dp(c, 260));
            caixa.setAlpha(0f);
            caixa.animate().translationY(0).alpha(1f).setDuration(240).setInterpolator(new DecelerateInterpolator(2f)).start();
        }

        public void fechar() {
            caixa.animate().translationY(dp(c, 120)).alpha(0f).setDuration(150).withEndAction(new Runnable() {
                public void run() {
                    try { dialogo.dismiss(); } catch (Throwable t) { }
                }
            }).start();
        }
    }

    static Drawable vidroFolha(Context c) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{FOLHA_1, FOLHA_2});
        g.setCornerRadius(dp(c, 26));
        g.setStroke(Math.max(1, dp(c, 1)), BORDA);
        return g;
    }

    // ---------- Dialogos ----------

    public static EditText campo(Context c, String dica, String valor) {
        EditText e = new EditText(c);
        e.setHint(dica);
        e.setText(valor == null ? "" : valor);
        e.setTextColor(TEXTO);
        e.setHintTextColor(TEXTO_3);
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setTypeface(FONTE);
        e.setBackground(vidro(c, 14, VIDRO, BORDA));
        e.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        if (valor != null) e.setSelection(e.getText().length());
        return e;
    }

    public static void pedirTexto(final Context c, String titulo, String dica, String valor, final Texto ok) {
        final Folha f = new Folha(c, titulo);
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        final EditText e = campo(c, dica, valor);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        l.addView(e);
        espaco(l, 14);
        LinearLayout bts = new LinearLayout(c);
        bts.setGravity(Gravity.END);
        bts.addView(botaoVidro(c, "Cancelar", new View.OnClickListener() {
            public void onClick(View v) { f.fechar(); }
        }));
        espaco(bts, 10);
        bts.addView(botao(c, "OK", new View.OnClickListener() {
            public void onClick(View v) {
                String s = e.getText().toString().trim();
                esconderTeclado(e);
                f.fechar();
                if (s.length() > 0) ok.ok(s);
            }
        }));
        l.addView(bts);
        f.view(l);
        f.mostrar();
        e.requestFocus();
        e.postDelayed(new Runnable() {
            public void run() {
                InputMethodManager im = (InputMethodManager) c.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (im != null) im.showSoftInput(e, 0);
            }
        }, 250);
    }

    public static void confirmar(Context c, String titulo, String msg, String sim, final Runnable ok) {
        final Folha f = new Folha(c, titulo);
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, 14), 0, dp(c, 14), 0);
        if (msg != null) {
            TextView t = texto(c, msg, 14, TEXTO_2);
            l.addView(t);
            espaco(l, 16);
        }
        LinearLayout bts = new LinearLayout(c);
        bts.setGravity(Gravity.END);
        bts.addView(botaoVidro(c, "Cancelar", new View.OnClickListener() {
            public void onClick(View v) { f.fechar(); }
        }));
        espaco(bts, 10);
        TextView b = botao(c, sim, new View.OnClickListener() {
            public void onClick(View v) { f.fechar(); ok.run(); }
        });
        if (sim.toLowerCase().startsWith("apagar") || sim.toLowerCase().startsWith("substituir")) {
            b.setBackground(toque(c, gradiente(c, 24, VERMELHO, 0xFFD94B8C), 24));
            b.setTextColor(0xFFFFFFFF);
        }
        bts.addView(b);
        l.addView(bts);
        f.view(l);
        f.mostrar();
    }

    public static void escolher(Context c, String titulo, String[] opcoes, final Escolha ok) {
        Folha f = new Folha(c, titulo);
        for (int i = 0; i < opcoes.length; i++) {
            final int k = i;
            f.item(null, opcoes[i], new Runnable() {
                public void run() { ok.ok(k); }
            });
        }
        f.mostrar();
    }

    public static void esconderTeclado(View v) {
        InputMethodManager im = (InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (im != null) im.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    /** Barra de ferramentas inferior (pilula de vidro com icones e rotulos). */
    public static LinearLayout barraInferior(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(dp(c, 6), dp(c, 4), dp(c, 6), dp(c, 4));
        l.setBackground(vidro(c, 28, VIDRO_ESCURO, BORDA));
        l.setElevation(dp(c, 8));
        return l;
    }

    public static LinearLayout ferramenta(Context c, String icone, String rotulo, View.OnClickListener ok) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 6));
        l.setBackground(toque(c, new ColorDrawable(0), 22));
        l.setContentDescription(rotulo);
        ImageView iv = new ImageView(c);
        iv.setImageDrawable(new Icone(icone, TEXTO));
        l.addView(iv, new LinearLayout.LayoutParams(dp(c, 21), dp(c, 21)));
        TextView t = texto(c, rotulo, 10, TEXTO_2);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(c, 3), 0, 0);
        t.setSingleLine(true);
        l.addView(t);
        l.setOnClickListener(ok);
        l.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        pressionar(l);
        return l;
    }

    /** Mensagem centralizada (lista vazia, dicas). Padrao do app: texto no centro. */
    public static TextView vazio(Context c, String s) {
        TextView v = texto(c, s, 13, TEXTO_3);
        v.setGravity(Gravity.CENTER);
        v.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        v.setPadding(dp(c, 24), dp(c, 24), dp(c, 24), dp(c, 24));
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return v;
    }

    /** TextView centralizado ocupando a largura (titulos de tela de abertura, login...). */
    public static TextView centro(TextView t) {
        t.setGravity(Gravity.CENTER);
        t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    /** Item da barra de navegacao: so icone; o escolhido vira uma pilula com icone + nome. */
    public static LinearLayout itemNav(Context c, String icone, String rotulo, boolean on, View.OnClickListener ok) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER);
        LinearLayout pilula = new LinearLayout(c);
        pilula.setGravity(Gravity.CENTER);
        pilula.setPadding(dp(c, on ? 14 : 10), dp(c, 9), dp(c, on ? 16 : 10), dp(c, 9));
        if (on) pilula.setBackground(gradiente(c, 20, DESTAQUE, DESTAQUE_2));
        ImageView iv = new ImageView(c);
        iv.setImageDrawable(new Icone(icone, on ? TEXTO_BOTAO : TEXTO_2));
        pilula.addView(iv, new LinearLayout.LayoutParams(dp(c, 21), dp(c, 21)));
        if (on) {
            TextView t = texto(c, rotulo, 13, TEXTO_BOTAO);
            t.setTypeface(FONTE_MEDIA);
            t.setSingleLine(true);
            t.setPadding(dp(c, 7), 0, 0, 0);
            pilula.addView(t);
        }
        l.addView(pilula);
        l.setContentDescription(rotulo);
        l.setOnClickListener(ok);
        l.setLayoutParams(new LinearLayout.LayoutParams(0, dp(c, 50), on ? 1.6f : 1f));
        pressionar(l);
        return l;
    }

    public static HorizontalScrollView rolagemH(Context c, View v) {
        HorizontalScrollView h = new HorizontalScrollView(c);
        h.setHorizontalScrollBarEnabled(false);
        h.addView(v);
        return h;
    }

    // ---------- Icones desenhados (traco simples) ----------

    public static class Icone extends Drawable {
        final String nome;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();

        public Icone(String nome, int cor) {
            this.nome = nome;
            p.setColor(cor);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        public void draw(Canvas c) {
            android.graphics.Rect b = getBounds();
            float s = Math.min(b.width(), b.height());
            float ox = b.left + (b.width() - s) / 2f, oy = b.top + (b.height() - s) / 2f;
            c.save();
            c.translate(ox, oy);
            c.scale(s / 24f, s / 24f);
            p.setStrokeWidth(1.9f);
            p.setStyle(Paint.Style.STROKE);
            desenhar(c);
            c.restore();
        }

        void linha(Canvas c, float x1, float y1, float x2, float y2) { c.drawLine(x1, y1, x2, y2, p); }

        void ret(Canvas c, float l, float t, float r, float b, float raio) { c.drawRoundRect(new RectF(l, t, r, b), raio, raio, p); }

        /** Brilho de 4 pontas (icone de IA). */
        void estrela4(Canvas c, float x, float y, float r) {
            Path q = new Path();
            q.moveTo(x, y - r); q.quadTo(x, y, x + r, y); q.quadTo(x, y, x, y + r); q.quadTo(x, y, x - r, y); q.quadTo(x, y, x, y - r); q.close();
            c.drawPath(q, p);
        }

        void cheio(boolean sim) { p.setStyle(sim ? Paint.Style.FILL : Paint.Style.STROKE); }

        void desenhar(Canvas c) {
            String n = nome;
            path.reset();
            if (n.equals("mais")) { linha(c, 12, 5, 12, 19); linha(c, 5, 12, 19, 12); }
            else if (n.equals("voltar")) { linha(c, 15, 5, 8, 12); linha(c, 8, 12, 15, 19); }
            else if (n.equals("frente")) { linha(c, 9, 5, 16, 12); linha(c, 16, 12, 9, 19); }
            else if (n.equals("fechar")) { linha(c, 6, 6, 18, 18); linha(c, 18, 6, 6, 18); }
            else if (n.equals("check")) { linha(c, 5, 12.5f, 10, 17.5f); linha(c, 10, 17.5f, 19, 7); }
            else if (n.equals("menu")) { cheio(true); c.drawCircle(12, 5.5f, 1.7f, p); c.drawCircle(12, 12, 1.7f, p); c.drawCircle(12, 18.5f, 1.7f, p); }
            else if (n.equals("play")) { cheio(true); path.moveTo(8, 5); path.lineTo(19, 12); path.lineTo(8, 19); path.close(); c.drawPath(path, p); }
            else if (n.equals("pasta")) { path.moveTo(3, 7); path.lineTo(3, 18); path.lineTo(21, 18); path.lineTo(21, 9); path.lineTo(11.5f, 9); path.lineTo(9.5f, 6); path.lineTo(3, 6); path.close(); c.drawPath(path, p); }
            else if (n.equals("arquivo") || n.equals("codigo") || n.equals("json")) {
                path.moveTo(6, 3); path.lineTo(14, 3); path.lineTo(19, 8); path.lineTo(19, 21); path.lineTo(6, 21); path.close(); c.drawPath(path, p);
                linha(c, 14, 3, 14, 8); linha(c, 14, 8, 19, 8);
                if (n.equals("codigo")) { linha(c, 10.5f, 12, 8.5f, 14.5f); linha(c, 8.5f, 14.5f, 10.5f, 17); linha(c, 14, 12, 16, 14.5f); linha(c, 16, 14.5f, 14, 17); }
                if (n.equals("json")) { linha(c, 9, 13, 16, 13); linha(c, 9, 16.5f, 14, 16.5f); }
            }
            else if (n.equals("imagem")) { ret(c, 3, 5, 21, 19, 3); c.drawCircle(8.5f, 10, 1.6f, p); path.moveTo(4, 18); path.lineTo(10, 13); path.lineTo(14, 16); path.lineTo(17, 13.5f); path.lineTo(21, 17); c.drawPath(path, p); }
            else if (n.equals("som")) { path.moveTo(4, 9.5f); path.lineTo(8, 9.5f); path.lineTo(13, 5); path.lineTo(13, 19); path.lineTo(8, 14.5f); path.lineTo(4, 14.5f); path.close(); c.drawPath(path, p); c.drawArc(new RectF(12, 8, 18, 16), -60, 120, false, p); }
            else if (n.equals("config")) { c.drawCircle(12, 12, 3, p); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; linha(c, 12 + (float) Math.cos(a) * 6.5f, 12 + (float) Math.sin(a) * 6.5f, 12 + (float) Math.cos(a) * 9, 12 + (float) Math.sin(a) * 9); } c.drawCircle(12, 12, 6.5f, p); }
            else if (n.equals("zip")) { ret(c, 4, 3, 20, 21, 3); linha(c, 12, 3, 12, 5); linha(c, 12, 7, 12, 9); linha(c, 12, 11, 12, 13); ret(c, 10, 14, 14, 18, 1); }
            else if (n.equals("apk") || n.equals("compilar")) { ret(c, 6, 3, 18, 21, 3); linha(c, 10, 18, 14, 18); if (n.equals("compilar")) { linha(c, 12, 7, 12, 14); linha(c, 9, 11, 12, 14); linha(c, 15, 11, 12, 14); } }
            else if (n.equals("lixeira")) { linha(c, 4, 7, 20, 7); linha(c, 10, 4, 14, 4); path.moveTo(6, 7); path.lineTo(7, 20); path.lineTo(17, 20); path.lineTo(18, 7); c.drawPath(path, p); linha(c, 10, 11, 10, 16); linha(c, 14, 11, 14, 16); }
            else if (n.equals("copiar")) { ret(c, 8, 8, 20, 20, 3); path.moveTo(16, 4); path.lineTo(4, 4); path.lineTo(4, 16); c.drawPath(path, p); }
            else if (n.equals("editar")) { path.moveTo(4, 20); path.lineTo(5, 15); path.lineTo(16, 4); path.lineTo(20, 8); path.lineTo(9, 19); path.close(); c.drawPath(path, p); linha(c, 13.5f, 6.5f, 17.5f, 10.5f); }
            else if (n.equals("camadas") || n.equals("arvore")) { path.moveTo(12, 3); path.lineTo(21, 8); path.lineTo(12, 13); path.lineTo(3, 8); path.close(); c.drawPath(path, p); path.reset(); path.moveTo(3, 12.5f); path.lineTo(12, 17.5f); path.lineTo(21, 12.5f); c.drawPath(path, p); path.reset(); path.moveTo(3, 16.5f); path.lineTo(12, 21.5f); path.lineTo(21, 16.5f); c.drawPath(path, p); }
            else if (n.equals("blocos")) { ret(c, 3, 4, 14, 10, 2); ret(c, 7, 11, 21, 17, 2); ret(c, 3, 18, 12, 22, 2); }
            else if (n.equals("nos")) { c.drawCircle(5, 6, 2.5f, p); c.drawCircle(19, 12, 2.5f, p); c.drawCircle(5, 18, 2.5f, p); path.moveTo(7.5f, 6); path.cubicTo(13, 6, 11, 12, 16.5f, 12); c.drawPath(path, p); path.reset(); path.moveTo(7.5f, 18); path.cubicTo(13, 18, 11, 12, 16.5f, 12); c.drawPath(path, p); }
            else if (n.equals("cena")) { ret(c, 3, 4, 21, 20, 3); path.moveTo(3, 16); path.lineTo(9, 10); path.lineTo(13, 14); path.lineTo(16, 11); path.lineTo(21, 16); c.drawPath(path, p); }
            else if (n.equals("tela") || n.equals("designer")) { ret(c, 6, 2.5f, 18, 21.5f, 3); linha(c, 9, 7, 15, 7); ret(c, 9, 10, 15, 14, 1); linha(c, 9, 17, 13, 17); }
            else if (n.equals("desfazer")) { path.moveTo(9, 5); path.lineTo(4, 10); path.lineTo(9, 15); c.drawPath(path, p); path.reset(); path.moveTo(4, 10); path.lineTo(14, 10); path.cubicTo(18, 10, 20, 13, 20, 15.5f); path.cubicTo(20, 18, 18, 20, 14, 20); path.lineTo(10, 20); c.drawPath(path, p); }
            else if (n.equals("refazer")) { path.moveTo(15, 5); path.lineTo(20, 10); path.lineTo(15, 15); c.drawPath(path, p); path.reset(); path.moveTo(20, 10); path.lineTo(10, 10); path.cubicTo(6, 10, 4, 13, 4, 15.5f); path.cubicTo(4, 18, 6, 20, 10, 20); path.lineTo(14, 20); c.drawPath(path, p); }
            else if (n.equals("salvar")) { path.moveTo(5, 4); path.lineTo(16, 4); path.lineTo(20, 8); path.lineTo(20, 20); path.lineTo(5, 20); path.close(); c.drawPath(path, p); ret(c, 8, 13, 17, 20, 1); linha(c, 8, 4, 8, 9); linha(c, 8, 9, 14, 9); }
            else if (n.equals("buscar")) { c.drawCircle(10.5f, 10.5f, 6, p); linha(c, 15, 15, 20, 20); }
            else if (n.equals("recarregar")) { c.drawArc(new RectF(5, 5, 19, 19), -60, 290, false, p); path.moveTo(19, 4); path.lineTo(19, 9); path.lineTo(14, 9); c.drawPath(path, p); }
            else if (n.equals("console")) { ret(c, 3, 4, 21, 20, 3); linha(c, 7, 9, 10, 12); linha(c, 10, 12, 7, 15); linha(c, 12, 15, 17, 15); }
            else if (n.equals("compartilhar")) { c.drawCircle(18, 5.5f, 2.5f, p); c.drawCircle(6, 12, 2.5f, p); c.drawCircle(18, 18.5f, 2.5f, p); linha(c, 8.2f, 10.8f, 15.8f, 6.7f); linha(c, 8.2f, 13.2f, 15.8f, 17.3f); }
            else if (n.equals("instalar") || n.equals("baixar")) { linha(c, 12, 3, 12, 15); linha(c, 7, 10, 12, 15); linha(c, 17, 10, 12, 15); linha(c, 4, 20, 20, 20); }
            else if (n.equals("importar")) { linha(c, 12, 15, 12, 3); linha(c, 7, 8, 12, 3); linha(c, 17, 8, 12, 3); path.moveTo(4, 14); path.lineTo(4, 20); path.lineTo(20, 20); path.lineTo(20, 14); c.drawPath(path, p); }
            else if (n.equals("exportar")) { linha(c, 12, 3, 12, 15); linha(c, 7, 10, 12, 15); linha(c, 17, 10, 12, 15); path.moveTo(4, 14); path.lineTo(4, 20); path.lineTo(20, 20); path.lineTo(20, 14); c.drawPath(path, p); }
            else if (n.equals("app")) { ret(c, 4, 4, 10.5f, 10.5f, 2); ret(c, 13.5f, 4, 20, 10.5f, 2); ret(c, 4, 13.5f, 10.5f, 20, 2); ret(c, 13.5f, 13.5f, 20, 20, 2); }
            else if (n.equals("jogo")) { ret(c, 2.5f, 7, 21.5f, 18, 5.5f); linha(c, 7, 10.5f, 7, 14.5f); linha(c, 5, 12.5f, 9, 12.5f); cheio(true); c.drawCircle(15.5f, 11, 1.3f, p); c.drawCircle(18, 14, 1.3f, p); }
            else if (n.equals("texto")) { linha(c, 5, 6, 19, 6); linha(c, 12, 6, 12, 19); }
            else if (n.equals("renomear")) { linha(c, 4, 19, 20, 19); path.moveTo(6, 15); path.lineTo(15, 6); path.lineTo(18, 9); path.lineTo(9, 18); path.lineTo(6, 18); path.close(); c.drawPath(path, p); }
            else if (n.equals("info")) { c.drawCircle(12, 12, 9, p); linha(c, 12, 11, 12, 17); cheio(true); c.drawCircle(12, 7.5f, 1.2f, p); }
            else if (n.equals("fonte")) { linha(c, 4, 19, 9, 5); linha(c, 9, 5, 14, 19); linha(c, 6, 14, 12, 14); linha(c, 15, 19, 18, 11); linha(c, 18, 11, 21, 19); }
            else if (n.equals("quebra")) { linha(c, 4, 6, 20, 6); path.moveTo(4, 12); path.lineTo(17, 12); path.cubicTo(21, 12, 21, 18, 17, 18); path.lineTo(12, 18); c.drawPath(path, p); linha(c, 14, 16, 12, 18); linha(c, 14, 20, 12, 18); linha(c, 4, 18, 8, 18); }
            else if (n.equals("olho")) { path.moveTo(2, 12); path.quadTo(12, 2, 22, 12); path.quadTo(12, 22, 2, 12); path.close(); c.drawPath(path, p); c.drawCircle(12, 12, 3, p); }
            else if (n.equals("discord")) { path.moveTo(5, 6); path.quadTo(12, 3, 19, 6); path.lineTo(21, 16); path.quadTo(17, 19.5f, 15, 18); path.lineTo(14, 16.5f); path.lineTo(10, 16.5f); path.lineTo(9, 18); path.quadTo(7, 19.5f, 3, 16); path.close(); c.drawPath(path, p); cheio(true); c.drawCircle(9, 11.5f, 1.5f, p); c.drawCircle(15, 11.5f, 1.5f, p); }
            else if (n.equals("site")) { c.drawCircle(12, 12, 9, p); c.drawOval(new RectF(8, 3, 16, 21), p); linha(c, 3, 12, 21, 12); }
            else if (n.equals("usuario")) { c.drawCircle(12, 8, 4, p); path.moveTo(4, 21); path.quadTo(4, 13.5f, 12, 13.5f); path.quadTo(20, 13.5f, 20, 21); c.drawPath(path, p); }
            else if (n.equals("casa")) { path.moveTo(3, 11); path.lineTo(12, 3.5f); path.lineTo(21, 11); c.drawPath(path, p); path.reset(); path.moveTo(5.5f, 9.5f); path.lineTo(5.5f, 20); path.lineTo(18.5f, 20); path.lineTo(18.5f, 9.5f); c.drawPath(path, p); }
            else if (n.equals("sair")) { path.moveTo(10, 4); path.lineTo(4, 4); path.lineTo(4, 20); path.lineTo(10, 20); c.drawPath(path, p); linha(c, 9, 12, 20, 12); linha(c, 16, 8, 20, 12); linha(c, 16, 16, 20, 12); }
            else if (n.equals("cubo") || n.equals("jogo3d")) { path.moveTo(12, 2.5f); path.lineTo(20.5f, 7); path.lineTo(20.5f, 17); path.lineTo(12, 21.5f); path.lineTo(3.5f, 17); path.lineTo(3.5f, 7); path.close(); c.drawPath(path, p); path.reset(); path.moveTo(3.5f, 7); path.lineTo(12, 11.5f); path.lineTo(20.5f, 7); c.drawPath(path, p); linha(c, 12, 11.5f, 12, 21.5f); }
            else if (n.equals("colar")) { ret(c, 5, 5, 19, 21, 2.5f); ret(c, 9, 3, 15, 7, 1.5f); linha(c, 9, 12, 15, 12); linha(c, 9, 16, 13, 16); }
            else if (n.equals("estrela")) { path.moveTo(12, 3); path.lineTo(14.6f, 9); path.lineTo(21, 9.5f); path.lineTo(16, 13.6f); path.lineTo(17.6f, 20); path.lineTo(12, 16.6f); path.lineTo(6.4f, 20); path.lineTo(8, 13.6f); path.lineTo(3, 9.5f); path.lineTo(9.4f, 9); path.close(); c.drawPath(path, p); }
            else if (n.equals("ordenar")) { linha(c, 4, 7, 20, 7); linha(c, 4, 12, 15, 12); linha(c, 4, 17, 10, 17); }
            else if (n.equals("web")) { ret(c, 3, 4, 21, 20, 3); linha(c, 3, 8.5f, 21, 8.5f); cheio(true); c.drawCircle(6, 6.3f, 0.9f, p); c.drawCircle(8.8f, 6.3f, 0.9f, p); }
            else if (n.equals("selecionar")) { p.setPathEffect(new android.graphics.DashPathEffect(new float[]{2.5f, 2.5f}, 0)); ret(c, 4, 4, 20, 20, 2); p.setPathEffect(null); }
            else if (n.equals("ia")) { estrela4(c, 11, 12, 7.5f); estrela4(c, 18.5f, 5.5f, 2.8f); estrela4(c, 18.5f, 18.5f, 2.2f); }
            else if (n.equals("mapa")) { ret(c, 9, 3, 15, 8, 1.5f); ret(c, 2.5f, 16, 8.5f, 21, 1.5f); ret(c, 15.5f, 16, 21.5f, 21, 1.5f); linha(c, 12, 8, 12, 12); linha(c, 5.5f, 12, 18.5f, 12); linha(c, 5.5f, 12, 5.5f, 16); linha(c, 18.5f, 12, 18.5f, 16); }
            else if (n.equals("android")) { c.drawArc(new RectF(5, 6, 19, 19), 180, 180, false, p); linha(c, 5, 12.5f, 19, 12.5f); linha(c, 8, 6.5f, 6.5f, 4); linha(c, 16, 6.5f, 17.5f, 4); cheio(true); c.drawCircle(9.5f, 10, 1f, p); c.drawCircle(14.5f, 10, 1f, p); cheio(false); ret(c, 5, 12.5f, 19, 19.5f, 2); }
            else if (n.equals("ajustes")) { linha(c, 4, 7, 20, 7); linha(c, 4, 12, 20, 12); linha(c, 4, 17, 20, 17); cheio(true); c.drawCircle(15, 7, 2.3f, p); c.drawCircle(8, 12, 2.3f, p); c.drawCircle(13, 17, 2.3f, p); }
            else if (n.equals("escudo")) { path.moveTo(12, 3); path.lineTo(19.5f, 6); path.lineTo(19.5f, 11.5f); path.cubicTo(19.5f, 16, 16, 19.5f, 12, 21); path.cubicTo(8, 19.5f, 4.5f, 16, 4.5f, 11.5f); path.lineTo(4.5f, 6); path.close(); c.drawPath(path, p); linha(c, 8.5f, 12, 11, 14.5f); linha(c, 11, 14.5f, 15.5f, 9.5f); }
            else if (n.equals("acessibilidade")) { c.drawCircle(12, 4.5f, 1.8f, p); linha(c, 5, 8.5f, 19, 8.5f); linha(c, 12, 8.5f, 12, 14); linha(c, 12, 14, 8.5f, 20.5f); linha(c, 12, 14, 15.5f, 20.5f); }
            else if (n.equals("sino")) { path.moveTo(6, 16.5f); path.lineTo(6, 11); path.cubicTo(6, 7.5f, 8.5f, 5, 12, 5); path.cubicTo(15.5f, 5, 18, 7.5f, 18, 11); path.lineTo(18, 16.5f); path.lineTo(19.5f, 18); path.lineTo(4.5f, 18); path.close(); c.drawPath(path, p); linha(c, 12, 3, 12, 5); c.drawArc(new RectF(10, 18.5f, 14, 22), 0, 180, false, p); }
            else if (n.equals("paleta")) { path.moveTo(12, 3); path.cubicTo(6.5f, 3, 3, 7, 3, 12); path.cubicTo(3, 17, 7, 21, 11.5f, 21); path.cubicTo(13, 21, 13.5f, 19.8f, 12.8f, 18.6f); path.cubicTo(12, 17.2f, 13, 15.8f, 14.6f, 15.8f); path.lineTo(17, 15.8f); path.cubicTo(19.3f, 15.8f, 21, 14, 21, 11.6f); path.cubicTo(21, 6.8f, 17, 3, 12, 3); c.drawPath(path, p); cheio(true); c.drawCircle(7.5f, 11, 1.2f, p); c.drawCircle(10, 7, 1.2f, p); c.drawCircle(15, 7.5f, 1.2f, p); }
            else if (n.equals("disco")) { c.drawOval(new RectF(4, 3, 20, 8), p); linha(c, 4, 5.5f, 4, 18.5f); linha(c, 20, 5.5f, 20, 18.5f); c.drawArc(new RectF(4, 9, 20, 14), 0, 180, false, p); c.drawArc(new RectF(4, 16, 20, 21), 0, 180, false, p); }
            else if (n.equals("cadeado")) { ret(c, 5, 10.5f, 19, 21, 3); c.drawArc(new RectF(8, 3, 16, 13), 180, 180, false, p); linha(c, 8, 8, 8, 10.5f); linha(c, 16, 8, 16, 10.5f); linha(c, 12, 14.5f, 12, 17); }
            else if (n.equals("pessoas")) { c.drawCircle(9, 8, 3.2f, p); path.moveTo(3, 20); path.quadTo(3, 13.5f, 9, 13.5f); path.quadTo(15, 13.5f, 15, 20); c.drawPath(path, p); c.drawArc(new RectF(14, 5, 20, 11), -100, 240, false, p); path.reset(); path.moveTo(17, 13.6f); path.quadTo(21, 14.5f, 21, 20); c.drawPath(path, p); }
            else if (n.equals("pixel")) { ret(c, 4, 4, 10, 10, 1); ret(c, 10, 10, 14, 14, 1); ret(c, 14, 14, 20, 20, 1); ret(c, 14, 4, 20, 10, 1); ret(c, 4, 14, 10, 20, 1); }
            else if (n.equals("celular")) { ret(c, 6.5f, 2.5f, 17.5f, 21.5f, 3); linha(c, 10.5f, 18.5f, 13.5f, 18.5f); }
            else { c.drawCircle(12, 12, 7, p); }
            cheio(false);
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter cf) { p.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override public int getIntrinsicWidth() { return 48; }
        @Override public int getIntrinsicHeight() { return 48; }
    }

    // ---------- area de transferencia ----------

    public static void copiar(Context c, String t) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("FlowLabs", t));
        } catch (Throwable e) { }
    }

    public static String colar(Context c) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            android.content.ClipData d = cm.getPrimaryClip();
            if (d == null || d.getItemCount() == 0) return null;
            CharSequence t = d.getItemAt(0).coerceToText(c);
            return t == null ? null : t.toString();
        } catch (Throwable e) { return null; }
    }

    /** Botao pequeno com icone e texto (barra de acoes do editor). */
    public static TextView acao(Context c, String icone, String texto, View.OnClickListener ok) {
        TextView t = texto(c, texto, 13, TEXTO);
        t.setTypeface(FONTE_MEDIA);
        t.setGravity(Gravity.CENTER_VERTICAL);
        Icone ic = new Icone(icone, TEXTO);
        ic.setBounds(0, 0, dp(c, 17), dp(c, 17));
        t.setCompoundDrawables(ic, null, null, null);
        t.setCompoundDrawablePadding(dp(c, 7));
        t.setPadding(dp(c, 12), dp(c, 9), dp(c, 14), dp(c, 9));
        t.setBackground(toque(c, vidro(c, 16), 16));
        t.setOnClickListener(ok);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = dp(c, 8);
        t.setLayoutParams(lp);
        return t;
    }

    /** Lista simples de Strings para montar menus. */
    public static List<String> lista(String... s) {
        List<String> l = new ArrayList<String>();
        for (String x : s) l.add(x);
        return l;
    }

    /** Remove a view do pai, se tiver. */
    public static void soltar(View v) {
        if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
    }
}
