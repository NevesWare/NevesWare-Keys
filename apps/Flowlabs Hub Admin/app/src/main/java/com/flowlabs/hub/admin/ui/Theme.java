package com.flowlabs.hub.admin.ui;

import android.graphics.Color;

import com.flowlabs.hub.admin.core.Prefs;

/**
 * Paleta atual. Padrão: estilo FlowLabs Studio — monocromático (preto/grafite com
 * botões brancos no escuro, e o inverso no claro). As cores de destaque são opcionais.
 */
public final class Theme {
    private Theme() {}

    /** 0 = Mono (branco no escuro / preto no claro). Os demais são cores de destaque. */
    public static final int[] ACCENTS = {
            0, 0xFF7C5CFF, 0xFF22D3EE, 0xFF3B82F6, 0xFFF472B6, 0xFF34D399, 0xFFFB923C, 0xFFEF4444, 0xFFEAB308
    };
    public static final String[] ACCENT_NAMES = {"Mono", "Violeta", "Ciano", "Azul", "Rosa", "Verde", "Laranja", "Vermelho", "Dourado"};

    public static boolean dark, mono;
    public static int bg, bg2, glow, text, textDim, textFaint, glass, glassStrong, stroke, accent, accent2, onAccent, field;
    public static int danger = 0xFFEF4444, success = 0xFF22C55E, warn = 0xFFF59E0B, info = 0xFF38BDF8;

    public static void load() {
        String t = Prefs.theme();
        int level = Prefs.glassLevel(); // 0..100
        int idx = Math.max(0, Math.min(ACCENTS.length - 1, Prefs.accent()));
        mono = idx == 0;
        switch (t) {
            case Prefs.THEME_LIGHT:
                dark = false;
                bg = 0xFFF3F3F5; bg2 = 0xFFE3E3E8; glow = 0xFFFFFFFF;
                text = 0xFF111113; textDim = 0xFF55555C; textFaint = 0xFF8E8E95;
                glass = Color.argb(120 + level, 255, 255, 255);
                glassStrong = Color.argb(Math.min(255, 200 + level), 255, 255, 255);
                stroke = Color.argb(22, 0, 0, 0);
                field = Color.argb(14, 0, 0, 0);
                break;
            case Prefs.THEME_AMOLED:
                dark = true;
                bg = 0xFF000000; bg2 = 0xFF050506; glow = 0xFF1C1C1F;
                text = 0xFFF5F5F7; textDim = 0xFFA1A1A6; textFaint = 0xFF6E6E73;
                glass = Color.argb(8 + level / 6, 255, 255, 255);
                glassStrong = Color.argb(18 + level / 5, 255, 255, 255);
                stroke = Color.argb(26, 255, 255, 255);
                field = Color.argb(12, 255, 255, 255);
                break;
            default:
                dark = true;
                bg = 0xFF0C0C0D; bg2 = 0xFF19191B; glow = 0xFF34343A;
                text = 0xFFF5F5F7; textDim = 0xFFA1A1A6; textFaint = 0xFF6E6E73;
                glass = Color.argb(10 + level / 6, 255, 255, 255);
                glassStrong = Color.argb(22 + level / 5, 255, 255, 255);
                stroke = Color.argb(28, 255, 255, 255);
                field = Color.argb(14, 255, 255, 255);
        }
        if (mono) {
            accent = dark ? 0xFFF7F7F8 : 0xFF141416;
            accent2 = dark ? 0xFFCFCFD4 : 0xFF3A3A40;
        } else {
            accent = ACCENTS[idx];
            accent2 = shiftHue(accent, 38f);
        }
        onAccent = luminance(accent) > 0.6 ? 0xFF0C0C0D : 0xFFFFFFFF;
    }

    /** Cor de ícones/realces: no mono é o próprio texto. */
    public static int highlight() { return mono ? text : accent; }

    public static double luminance(int c) {
        return (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0;
    }

    public static int alpha(int color, float a) {
        return Color.argb(Math.round(255 * a), Color.red(color), Color.green(color), Color.blue(color));
    }

    public static int shiftHue(int color, float deg) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[0] = (hsv[0] + deg) % 360f;
        return Color.HSVToColor(Color.alpha(color), hsv);
    }

    /** Duração de animação ajustada pela preferência do usuário (0 se desativadas). */
    public static long dur(long base) {
        if (!Prefs.animations()) return 0;
        return Math.round(base * 100.0 / Math.max(50, Prefs.animSpeed()));
    }
}
