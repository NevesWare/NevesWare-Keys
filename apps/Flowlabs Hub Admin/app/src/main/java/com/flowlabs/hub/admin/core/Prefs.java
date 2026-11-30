package com.flowlabs.hub.admin.core;

import android.content.Context;
import android.content.SharedPreferences;

/** Preferências locais do aparelho (aparência, tela, sessão). */
public final class Prefs {
    private Prefs() {}

    public static final String THEME_DARK = "dark", THEME_LIGHT = "light", THEME_AMOLED = "amoled";
    public static final String ORIENT_AUTO = "auto", ORIENT_PORTRAIT = "portrait", ORIENT_LANDSCAPE = "landscape";

    private static SharedPreferences sp;

    public static void init(Context c) { sp = c.getSharedPreferences("flowlabs_prefs", Context.MODE_PRIVATE); }

    public static String theme() { return sp.getString("theme", THEME_DARK); }
    public static void theme(String v) { sp.edit().putString("theme", v).apply(); }

    public static int accent() { return sp.getInt("accent", 0); }
    public static void accent(int v) { sp.edit().putInt("accent", v).apply(); }

    public static boolean glassBlur() { return sp.getBoolean("blur", true); }
    public static void glassBlur(boolean v) { sp.edit().putBoolean("blur", v).apply(); }

    /** Intensidade do vidro 0..100 */
    public static int glassLevel() { return sp.getInt("glass_level", 55); }
    public static void glassLevel(int v) { sp.edit().putInt("glass_level", v).apply(); }

    public static boolean animations() { return sp.getBoolean("anim", true); }
    public static void animations(boolean v) { sp.edit().putBoolean("anim", v).apply(); }

    public static boolean animatedBackground() { return sp.getBoolean("anim_bg", true); }
    public static void animatedBackground(boolean v) { sp.edit().putBoolean("anim_bg", v).apply(); }

    /** Velocidade das animações: 50..200 (%) */
    public static int animSpeed() { return sp.getInt("anim_speed", 100); }
    public static void animSpeed(int v) { sp.edit().putInt("anim_speed", v).apply(); }

    public static String orientation() { return sp.getString("orientation", ORIENT_AUTO); }
    public static void orientation(String v) { sp.edit().putString("orientation", v).apply(); }

    public static boolean desktopMode() { return sp.getBoolean("desktop", false); }
    public static void desktopMode(boolean v) { sp.edit().putBoolean("desktop", v).apply(); }

    public static boolean compactMode() { return sp.getBoolean("compact", false); }
    public static void compactMode(boolean v) { sp.edit().putBoolean("compact", v).apply(); }

    public static String sessionUserId() { return sp.getString("session_uid", null); }
    public static void sessionUserId(String v) { sp.edit().putString("session_uid", v).apply(); }

    public static boolean remember() { return sp.getBoolean("remember", true); }
    public static void remember(boolean v) { sp.edit().putBoolean("remember", v).apply(); }

    public static String lastLogin() { return sp.getString("last_login", ""); }
    public static void lastLogin(String v) { sp.edit().putString("last_login", v).apply(); }

    /** Itens favoritos (salvos no aparelho, por conta). */
    public static java.util.Set<String> favorites(String uid) {
        return new java.util.HashSet<String>(sp.getStringSet("fav_" + uid, new java.util.HashSet<String>()));
    }

    public static boolean toggleFavorite(String uid, String itemId) {
        java.util.Set<String> s = favorites(uid);
        boolean now = !s.contains(itemId);
        if (now) s.add(itemId); else s.remove(itemId);
        sp.edit().putStringSet("fav_" + uid, s).apply();
        return now;
    }

    public static boolean compatChecked() { return sp.getBoolean("compat_checked", false); }
    public static void compatChecked(boolean v) { sp.edit().putBoolean("compat_checked", v).apply(); }
}
