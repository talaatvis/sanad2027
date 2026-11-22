package com.sanad.demo;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;

/** Fires when the dose reminder is due. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent i) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("dose", "Dose reminders", NotificationManager.IMPORTANCE_HIGH));
        Notification n = new Notification.Builder(ctx, "dose")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Time for your medicine")
                .setContentText(i.getStringExtra("msg") + " - scan the package to verify.")
                .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                .setAutoCancel(true).build();
        nm.notify((int) System.currentTimeMillis(), n);
    }
}
