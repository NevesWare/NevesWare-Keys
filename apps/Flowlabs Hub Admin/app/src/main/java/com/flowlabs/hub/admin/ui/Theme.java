package com.flowlabs.hub.admin.ui;

import android.graphics.Color;

import com.flowlabs.hub.admin.core.Prefs;

/** Paleta atual (tema + cor de destaque), recalculada sempre que a aparência muda. */
public final class Theme {
    private Theme() {}

    public static final int[] ACCENTS = {
            0xFF7C5CFF, 0xFF22D3EE, 0xFF3B82F6, 0xFFF472B6, 0xFF34D399, 0xFFFB923C, 0xFFEF4444, 0xFFEAB308
    };
    public static final String[] ACCENT_NAMES = {"Violeta", "Ciano", "Azul", "Rosa", "Verde", "Laranja", "Vermelho", "Dourado"};

    public static boolean dark;
    public static int bg, bg2, text, textDim, textFaint, glass, glassStrong, stroke, accent, accent2, onAccent;
    public static int danger = 0xFFEF4444, success = 0xFF22C55E, warn = 0xFFF59E0B, info = 0xFF38BDF8;

    public static void load() {
        String t = Prefs.theme();
        int level = Prefs.glassLevel(); // 0..100
        accent = ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, Prefs.accent()))];
        accent2 = shiftHue(accent, 38f);
        onAccent = Color.WHITE;
        switch (t) {
            case Prefs.THEME_LIGHT:
                dark = false;
                bg = 0xFFEEF0F7; bg2 = 0xFFE2E6F3;
                text = 0xFF0F1222; textDim = 0xFF4B5068; textFaint = 0xFF8A8FA8;
                glass = Color.argb(110 + level, 255, 255, 255);
                glassStrong = Color.argb(200 + level / 2, 255, 255, 255);
                stroke = Color.argb(30, 15, 18, 34);
                break;
            case Prefs.THEME_AMOLED:
                dark = true;
                bg = 0xFF000000; bg2 = 0xFF05050A;
                text = 0xFFF5F6FA; textDim = 0xFFA6A9BC; textFaint = 0xFF6B6F85;
                glass = Color.argb(10 + level / 4, 255, 255, 255);
                glassStrong = Color.argb(30 + level / 3, 255, 255, 255);
                stroke = Color.argb(34, 255, 255, 255);
                break;
            default:
                dark = true;
                bg = 0xFF0A0B14; bg2 = 0xFF121428;
                text = 0xFFF5F6FA; textDim = 0xFFA6A9BC; textFaint = 0xFF6B6F85;
                glass = Color.argb(14 + level / 4, 255, 255, 255);
                glassStrong = Color.argb(36 + level / 3, 255, 255, 255);
                stroke = Color.argb(36, 255, 255, 255);
        }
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
