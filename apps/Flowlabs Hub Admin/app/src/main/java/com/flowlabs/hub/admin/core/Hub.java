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

    public static void init(Context c) {
        Prefs.init(c);
        // TROCAR AQUI quando conectar no Supabase: backend = new SupabaseBackend(URL, ANON_KEY);
        backend = new LocalBackend(c);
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
    public static String versionName() { return versionName; }

    public static void logout() {
        user = null;
        Prefs.sessionUserId(null);
    }
}
