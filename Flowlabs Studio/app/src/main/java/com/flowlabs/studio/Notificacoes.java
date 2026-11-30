package com.flowlabs.studio;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Notificacoes locais (sem internet): APK pronto, erro ao compilar, lembrete de backup. */
public class Notificacoes {

    static final String CANAL = "flowlabs";

    public static boolean ligado(Context c, String chave) {
        android.content.SharedPreferences p = Ui.prefs(c);
        return p.getBoolean("notificacoes", true) && p.getBoolean(chave, true);
    }

    public static void mostrar(Context c, int id, String titulo, String texto, Intent abrir) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CANAL, "FlowLabs Studio", NotificationManager.IMPORTANCE_DEFAULT);
                ch.setDescription("Compilacao de APK e lembretes");
                if (!Ui.prefs(c).getBoolean("notifSom", true)) ch.setSound(null, null);
                nm.createNotificationChannel(ch);
                b = new Notification.Builder(c, CANAL);
            } else {
                b = new Notification.Builder(c);
                if (Ui.prefs(c).getBoolean("notifSom", true)) b.setDefaults(Notification.DEFAULT_SOUND | Notification.DEFAULT_VIBRATE);
            }
            b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(titulo).setContentText(texto).setAutoCancel(true);
            if (abrir != null) {
                int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? 0x04000000 : 0); // FLAG_IMMUTABLE
                b.setContentIntent(PendingIntent.getActivity(c, id, abrir, fl));
            }
            nm.notify(id, b.build());
        } catch (Throwable t) { }
    }

    /** Lembra de fazer backup a cada N dias (mostra uma vez por dia, ao abrir o app). */
    public static void lembreteBackup(Context c) {
        android.content.SharedPreferences p = Ui.prefs(c);
        if (!ligado(c, "lembreteBackup")) return;
        long agora = System.currentTimeMillis(), ult = p.getLong("ultimoBackup", 0), aviso = p.getLong("ultimoLembrete", 0);
        if (ult == 0) { p.edit().putLong("ultimoBackup", agora).apply(); return; }
        int dias = p.getInt("diasBackup", 7);
        if (agora - ult > dias * 86400000L && agora - aviso > 86400000L) {
            p.edit().putLong("ultimoLembrete", agora).apply();
            Intent i = new Intent(c, AjustesActivity.class);
            i.putExtra("pagina", "armazenamento");
            mostrar(c, 3, "Hora de fazer backup", "Seus projetos ficam so neste celular. Toque para salvar um zip de tudo.", i);
        }
    }
}
