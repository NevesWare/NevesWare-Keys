package com.flowlabs.hub.admin.core;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;

import com.flowlabs.hub.admin.core.Models.User;

/** Ponto central: backend, sessão e informações do app. */
public final class Hub {
    private Hub() {}

    private static Backend backend;
    private static User user;
    private static int versionCode = 1;
    private static String versionName = "1.0";
    private static String deviceId = "";

    public static void init(Context c) {
        Prefs.init(c);
        // TROCAR AQUI quando conectar no Supabase: backend = new SupabaseBackend(URL, ANON_KEY);
        backend = new LocalBackend(c);
        try {
            String raw = android.provider.Settings.Secure.getString(c.getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(((raw == null ? "" : raw) + ":flowlabs").getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) sb.append(String.format("%02x", h[i]));
            deviceId = sb.toString();
        } catch (Exception e) { deviceId = "desconhecido"; }
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            versionName = pi.versionName;
            versionCode = Build.VERSION.SDK_INT >= 28 ? (int) pi.getLongVersionCode() : pi.versionCode;
        } catch (Exception ignored) {}
    }

    public static Backend api() { return backend; }
    public static User user() { return user; }
    public static void user(User u) { user = u; }
    public static int versionCode() { return versionCode; }
    /** Identificador anônimo do aparelho (hash), usado no limite de aparelhos dos códigos. */
    public static String deviceId() { return deviceId; }
    public static String versionName() { return versionName; }

    public static void logout() {
        user = null;
        Prefs.sessionUserId(null);
    }
}
