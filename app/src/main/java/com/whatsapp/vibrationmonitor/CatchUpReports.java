package com.whatsapp.vibrationmonitor;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

/** Reminds the user when the daily report, or on Sundays the weekly one, is due. Tapping
  * the notification hands that period's messages to the Claude app. */
public final class CatchUpReports {

    static final String ACTION_REPORT_DUE = "com.whatsapp.vibrationmonitor.action.REPORT_DUE";
    static final String PREF_DAILY = "catchup_daily_report";
    static final String PREF_WEEKLY = "catchup_weekly_report";
    static final String PREF_HOUR = "catchup_report_hour";
    static final String PREF_MINUTE = "catchup_report_minute";
    static final int DEFAULT_HOUR = 7;
    private static final String PREF_LAST = "catchup_report_last";

    private static final String CHANNEL_ID = "catchup_reports";
    private static final int DAILY_NOTIFICATION_ID = 4248;
    private static final int WEEKLY_NOTIFICATION_ID = 4249;
    private static final int ALARM_REQUEST_CODE = 204;

    private CatchUpReports() {}

    /** Posts any report that has come due and sets the alarm for the next one. Safe to
      * call at any time. Android drops alarms on a reboot, so besides the alarm itself
      * this runs whenever the app opens or the notification listener reconnects; a
      * report missed while the phone was off is then posted late rather than lost. */
    public static synchronized void sync(Context context) {
        SharedPreferences prefs = prefs(context);
        int hour = prefs.getInt(PREF_HOUR, DEFAULT_HOUR);
        int minute = prefs.getInt(PREF_MINUTE, 0);
        long now = System.currentTimeMillis();
        long last = prefs.getLong(PREF_LAST, 0);
        if (last > 0) {
            long daily = ReportTimes.lastDaily(now, hour, minute);
            long sunday = ReportTimes.lastSunday(now, hour, minute);
            if (daily > last && prefs.getBoolean(PREF_DAILY, true)) post(context, false, daily);
            if (sunday > last && prefs.getBoolean(PREF_WEEKLY, true)) post(context, true, sunday);
        }
        prefs.edit().putLong(PREF_LAST, now).apply();

        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent alarm = PendingIntent.getBroadcast(context, ALARM_REQUEST_CODE,
                new Intent(context, AlarmReceiver.class).setAction(ACTION_REPORT_DUE),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (prefs.getBoolean(PREF_DAILY, true) || prefs.getBoolean(PREF_WEEKLY, true)) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ReportTimes.next(now, hour, minute), alarm);
        } else {
            am.cancel(alarm);
        }
    }

    public static void setTime(Context context, int hour, int minute) {
        // Restart from now, so moving the time earlier doesn't post a report on the spot.
        prefs(context).edit().putInt(PREF_HOUR, hour).putInt(PREF_MINUTE, minute)
                .putLong(PREF_LAST, System.currentTimeMillis()).apply();
        sync(context);
    }

    private static void post(Context context, boolean weekly, long dueAt) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID, "WhatsApp summary reports", NotificationManager.IMPORTANCE_DEFAULT));
        }
        long from = ReportTimes.daysBefore(dueAt, weekly ? 7 : 1);
        int count = CatchUpStore.get(context).inPeriod(from, dueAt).size();
        int id = weekly ? WEEKLY_NOTIFICATION_ID : DAILY_NOTIFICATION_ID;
        Intent open = new Intent(context, CatchUpActivity.class)
                .putExtra(CatchUpActivity.EXTRA_WEEKLY, weekly)
                .putExtra(CatchUpActivity.EXTRA_FROM, from)
                .putExtra(CatchUpActivity.EXTRA_TO, dueAt)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        String title = weekly ? "Weekly WhatsApp report" : "Daily WhatsApp report";
        try {
            NotificationManagerCompat.from(context).notify(id, new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_menu_agenda)
                    .setContentTitle(title)
                    .setContentText(count == 0 ? "No messages were collected"
                            : count + (count == 1 ? " message" : " messages") + ". Tap to summarise in Claude")
                    .setContentIntent(PendingIntent.getActivity(context, id, open,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE))
                    .setAutoCancel(true)
                    .build());
        } catch (SecurityException e) {
            android.util.Log.w("CatchUp", "Notifications are not allowed", e);
        }
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
    }
}
