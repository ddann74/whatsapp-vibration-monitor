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

/** Posts the daily report and, on Sundays, the weekly one. Both are made on the phone;
  * tapping the notification opens the full digest for that period. */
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
        CatchUpStore store = CatchUpStore.get(context);
        Digest digest = store.digest(store.inPeriod(from, dueAt), weekly);
        String headline = digest.messages == 0 ? "No messages were collected" : DigestText.headline(digest);
        StringBuilder more = new StringBuilder(headline);
        int shown = 0;
        // Coloured squares arrived with Android 10; older phones would show empty boxes.
        boolean squares = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && prefs(context).getBoolean(CatchUpStore.PREF_COLOR_AREAS, true);
        for (DigestText.Line line : DigestText.lines(digest, false)) {
            if (line.kind == DigestText.Kind.NOTE || line.kind == DigestText.Kind.SUBHEADING) continue;
            if (++shown > 8) break;
            more.append('\n');
            if (line.kind == DigestText.Kind.QUOTE) {
                more.append(squares ? DigestColors.square(store.tagNumber(digest.rules, line)) : "\u2022").append(' ');
            }
            more.append(line.text);
        }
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
                    .setContentText(headline)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(more))
                    // The lock screen shows only that a report is ready, not what people wrote.
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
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
