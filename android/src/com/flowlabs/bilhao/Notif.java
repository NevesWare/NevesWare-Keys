package com.flowlabs.bilhao;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

/* Lembrete: dispara quando o alarme agendado ao sair do app vence. */
public class Notif extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        SharedPreferences p = c.getSharedPreferences("lembrete", Context.MODE_PRIVATE);
        if (!p.getBoolean("on", false)) return;
        show(c, p.getString("t", "Bilhão: E agora?"), p.getString("m", "Seu dinheiro rendeu. Venha ver!"));
    }

    static void show(Context c, String title, String msg) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel("bilhao", "Rendimentos", NotificationManager.IMPORTANCE_DEFAULT);
                nm.createNotificationChannel(ch);
                b = new Notification.Builder(c, "bilhao");
            } else {
                b = new Notification.Builder(c);
            }
            Intent open = new Intent(c, Main.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, 2, open, 0x04000000 | PendingIntent.FLAG_UPDATE_CURRENT);
            b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(title).setContentText(msg)
                .setStyle(new Notification.BigTextStyle().bigText(msg)).setContentIntent(pi).setAutoCancel(true);
            nm.notify(1, b.build());
        } catch (Throwable t) { }
    }
}
