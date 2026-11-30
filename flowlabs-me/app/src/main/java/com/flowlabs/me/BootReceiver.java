package com.flowlabs.me;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/** Liga o robô sozinho quando o celular reinicia. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        ReminderReceiver.restoreAll(c);
        Store s = Store.get(c);
        if (s.bootStart() && s.robotEnabled() && Accounts.get(c).current() != null && Settings.canDrawOverlays(c)) {
            RobotService.start(c);
        }
    }
}
