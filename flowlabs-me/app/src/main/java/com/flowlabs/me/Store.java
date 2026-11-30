package com.flowlabs.me;

import android.content.Context;
import android.content.SharedPreferences;

/** Todas as configurações do app e do robô, salvas no celular. */
public class Store {

    public static final String DEFAULT_MODEL = "claude-opus-5-5";

    private static Store instance;
    private final SharedPreferences sp;

    private Store(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("flow_store", Context.MODE_PRIVATE);
        if (sp.getInt("style_v", 0) < 2) {
            // novo visual padrão: olhos estilo Jarvis + boca digital
            sp.edit().putInt("eye_style", 6).putInt("mouth_style", 3).putInt("robot_color", 0xFF8FE3FF)
                    .putInt("style_v", 2).apply();
        }
    }

    public static synchronized Store get(Context c) {
        if (instance == null) instance = new Store(c);
        return instance;
    }

    public String str(String k, String def) { return sp.getString(k, def); }
    public int num(String k, int def) { return sp.getInt(k, def); }
    public long lng(String k, long def) { return sp.getLong(k, def); }
    public boolean flag(String k, boolean def) { return sp.getBoolean(k, def); }

    public void put(String k, String v) { sp.edit().putString(k, v).apply(); }
    public void put(String k, int v) { sp.edit().putInt(k, v).apply(); }
    public void put(String k, long v) { sp.edit().putLong(k, v).apply(); }
    public void put(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); }
    public void remove(String k) { sp.edit().remove(k).apply(); }
    public void clearAll() { sp.edit().clear().apply(); }

    // ---------- robô: aparência ----------
    public String robotName() { String n = str("robot_name", "Flow"); return n.trim().length() == 0 ? "Flow" : n.trim(); }
    public int eyeStyle() { return num("eye_style", 6); }
    public int mouthStyle() { return num("mouth_style", 3); }
    public int robotColor() { return num("robot_color", 0xFF8FE3FF); }
    public boolean moodColors() { return flag("mood_colors", true); }
    public int glow() { return num("glow", 80); }
    public int robotSize() { return num("robot_size", 150); }
    public int cosHead() { return num("cos_head", 0); }
    public int cosFace() { return num("cos_face", 0); }
    public int cosNeck() { return num("cos_neck", 0); }

    // ---------- robô: personalidade ----------
    public String preset() { return str("preset", "flowlabs"); }
    public int humor() { return num("p_humor", 80); }
    public int sarcasm() { return num("p_sarcasm", 60); }
    public int temper() { return num("p_temper", 45); }
    public int prankRate() { return num("p_prank", 45); }
    public int chatty() { return num("p_chatty", 55); }
    public boolean formal() { return flag("p_formal", false); }
    public int voicePitch() { return num("voice_pitch", 125); }
    public int voiceRate() { return num("voice_rate", 108); }

    public void applyPreset(String id) {
        int[] v;
        boolean formal = false;
        if ("mordomo".equals(id)) { v = new int[]{40, 35, 10, 5, 35}; formal = true; }
        else if ("parceira".equals(id)) { v = new int[]{70, 30, 20, 20, 60}; }
        else if ("zen".equals(id)) { v = new int[]{30, 10, 0, 0, 20}; }
        else if ("caotico".equals(id)) { v = new int[]{95, 90, 75, 85, 85}; }
        else { id = "flowlabs"; v = new int[]{80, 60, 45, 45, 55}; }
        sp.edit().putString("preset", id)
                .putInt("p_humor", v[0]).putInt("p_sarcasm", v[1]).putInt("p_temper", v[2])
                .putInt("p_prank", v[3]).putInt("p_chatty", v[4]).putBoolean("p_formal", formal).apply();
    }

    // ---------- comportamento ----------
    public boolean alwaysListen() { return flag("always_listen", false); }
    public boolean wakeWord() { return flag("wake_word", true); }
    public boolean watchScreen() { return flag("watch_screen", true); }
    public boolean lockScreenFace() { return flag("lock_face", false); }
    public boolean bootStart() { return flag("boot_start", true); }
    public boolean pranksOn() { return flag("pranks_on", true); }
    public boolean speakReminders() { return flag("speak_reminders", true); }
    public boolean notifReminders() { return flag("notif_reminders", true); }
    public boolean notifRobot() { return flag("notif_robot", true); }
    public boolean notifTips() { return flag("notif_tips", true); }
    public String blockedApps() {
        return str("blocked_apps", "banco, bank, nubank, itau, bradesco, caixa, santander, inter, picpay, mercado pago, c6, sicoob, sicredi");
    }

    // ---------- IA online ----------
    public String apiKey() { return str("ai_key", "").trim(); }
    public String model() { return str("ai_model", DEFAULT_MODEL); }
    public boolean aiOn() { return flag("ai_on", true) && apiKey().length() > 0; }
    public boolean vision() { return flag("ai_vision", true); }

    // ---------- app ----------
    public boolean amoled() { return flag("amoled", false); }
    public boolean robotEnabled() { return flag("robot_enabled", false); }
}
