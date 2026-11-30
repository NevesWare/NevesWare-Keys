package com.flowlabs.me;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Lembretes ("me lembra de beber água em 10 minutos"). */
public class ReminderReceiver extends BroadcastReceiver {

    public static final String CHANNEL = "lembretes";

    public static void schedule(Context c, String text, long at) {
        Store s = Store.get(c);
        int id = s.num("rem_next_id", 100) + 1;
        s.put("rem_next_id", id);
        try {
            JSONArray a = new JSONArray(s.str("reminders", "[]"));
            a.put(new JSONObject().put("id", id).put("text", text).put("at", at));
            s.put("reminders", a.toString());
        } catch (Exception ignored) {}
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(c, id, text));
    }

    private static PendingIntent pending(Context c, int id, String text) {
        Intent i = new Intent(c, ReminderReceiver.class).putExtra("id", id).putExtra("text", text);
        return PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** {id, texto, quando} dos lembretes pendentes. */
    public static List<String[]> list(Context c) {
        List<String[]> out = new ArrayList<String[]>();
        try {
            JSONArray a = new JSONArray(Store.get(c).str("reminders", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                if (o.optLong("at") > System.currentTimeMillis() - 60000)
                    out.add(new String[]{String.valueOf(o.optInt("id")), o.optString("text"), String.valueOf(o.optLong("at"))});
            }
        } catch (Exception ignored) {}
        return out;
    }

    public static void cancel(Context c, int id) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pending(c, id, ""));
        removeStored(c, id);
    }

    private static void removeStored(Context c, int id) {
        Store s = Store.get(c);
        try {
            JSONArray a = new JSONArray(s.str("reminders", "[]"));
            JSONArray b = new JSONArray();
            for (int i = 0; i < a.length(); i++) if (a.getJSONObject(i).optInt("id") != id) b.put(a.get(i));
            s.put("reminders", b.toString());
        } catch (Exception ignored) {}
    }

    /** Recoloca os alarmes depois de reiniciar o celular. */
    public static void restoreAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (String[] r : list(c)) {
            long at = Math.max(Long.parseLong(r[2]), System.currentTimeMillis() + 5000);
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(c, Integer.parseInt(r[0]), r[1]));
        }
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        int id = intent.getIntExtra("id", 0);
        String text = intent.getStringExtra("text");
        removeStored(c, id);
        Store s = Store.get(c);
        if (s.notifReminders()) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Lembretes", NotificationManager.IMPORTANCE_HIGH));
            PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, SplashActivity.class), PendingIntent.FLAG_IMMUTABLE);
            Notification n = new Notification.Builder(c, CHANNEL)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(s.robotName() + " lembrando você")
                    .setContentText(Text.cap(text))
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build();
            nm.notify(id, n);
        }
        if (s.speakReminders() && RobotService.instance != null) {
            RobotService.instance.sayFromOutside("Ei, " + new Persona(c).creator() + "! Lembrete: " + text + ".", FaceView.Mood.SURPRISED);
        }
    }
}
