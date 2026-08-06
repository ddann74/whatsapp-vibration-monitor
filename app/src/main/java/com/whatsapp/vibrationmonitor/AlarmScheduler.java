package com.whatsapp.vibrationmonitor;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

public final class AlarmScheduler {

    private AlarmScheduler() {}

    static final String ACTION_RUN_CHECK = "com.whatsapp.vibrationmonitor.action.RUN_CHECK";
    static final String ACTION_RUN_ESTIMATED_COMPLETE = "com.whatsapp.vibrationmonitor.action.RUN_ESTIMATED_COMPLETE";
    static final String ACTION_DOWNTIME_REMINDER = "com.whatsapp.vibrationmonitor.action.DOWNTIME_REMINDER";

    private static final long RUN_CHECK_DELAY_MS = 10 * 60 * 1000L;
    private static final long DOWNTIME_REMINDER_INTERVAL_MS = 10 * 60 * 1000L;

    public static void scheduleRunCheck(Context context) {
        schedule(context, ACTION_RUN_CHECK, 201, RUN_CHECK_DELAY_MS);
    }

    public static void cancelRunCheck(Context context) {
        cancel(context, ACTION_RUN_CHECK, 201);
    }

    public static void scheduleEstimatedCompletion(Context context, long delayMillis) {
        schedule(context, ACTION_RUN_ESTIMATED_COMPLETE, 202, delayMillis);
    }

    public static void cancelEstimatedCompletion(Context context) {
        cancel(context, ACTION_RUN_ESTIMATED_COMPLETE, 202);
    }

    public static void scheduleDowntimeReminder(Context context) {
        schedule(context, ACTION_DOWNTIME_REMINDER, 203, DOWNTIME_REMINDER_INTERVAL_MS);
    }

    public static void cancelDowntimeReminder(Context context) {
        cancel(context, ACTION_DOWNTIME_REMINDER, 203);
    }

    private static void schedule(Context context, String action, int requestCode, long delayMillis) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long triggerAt = SystemClock.elapsedRealtime() + delayMillis;
        am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pendingIntent(context, action, requestCode));
    }

    private static void cancel(Context context, String action, int requestCode) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pendingIntent(context, action, requestCode));
    }

    private static PendingIntent pendingIntent(Context context, String action, int requestCode) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction(action);
        return PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
