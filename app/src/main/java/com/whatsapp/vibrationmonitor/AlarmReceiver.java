package com.whatsapp.vibrationmonitor;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null) return;
        if (CatchUpReports.ACTION_REPORT_DUE.equals(action)) {
            CatchUpReports.sync(context);
            return;
        }
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);

        if (AlarmScheduler.ACTION_RUN_CHECK.equals(action)) {
            if (!prefs.getBoolean(MainActivity.PREF_RUN_ACTIVE, false)) return;
            String product = prefs.getString(MainActivity.PREF_RUN_PRODUCT, "");
            long start = prefs.getLong(MainActivity.PREF_RUN_START_MILLIS, System.currentTimeMillis());
            long elapsed = System.currentTimeMillis() - start;
            VibrationController.triggerAlarmNotification(context, VibrationController.RUN_CHECK_NOTIFICATION_ID,
                    "Run check due", "\"" + product + "\" - started " + VibrationController.formatHourMinute(start)
                            + " - elapsed " + VibrationController.formatElapsedTime(elapsed) + " - do the check");

        } else if (AlarmScheduler.ACTION_RUN_ESTIMATED_COMPLETE.equals(action)) {
            if (!prefs.getBoolean(MainActivity.PREF_RUN_ACTIVE, false)) return;
            String product = prefs.getString(MainActivity.PREF_RUN_PRODUCT, "");
            long start = prefs.getLong(MainActivity.PREF_RUN_START_MILLIS, System.currentTimeMillis());
            long elapsed = System.currentTimeMillis() - start;
            VibrationController.triggerAlarmNotification(context, VibrationController.RUN_ESTIMATE_NOTIFICATION_ID,
                    "Estimated completion reached", "\"" + product + "\" - started " + VibrationController.formatHourMinute(start)
                            + " - elapsed " + VibrationController.formatElapsedTime(elapsed) + " - should be finishing around now");

        } else if (AlarmScheduler.ACTION_DOWNTIME_REMINDER.equals(action)) {
            if (!prefs.getBoolean(MainActivity.PREF_DOWNTIME_ACTIVE, false)) return;
            String category = prefs.getString(MainActivity.PREF_DOWNTIME_CATEGORY, "");
            long start = prefs.getLong(MainActivity.PREF_DOWNTIME_START_MILLIS, System.currentTimeMillis());
            long minutes = (System.currentTimeMillis() - start) / 60000;
            VibrationController.triggerAlarmNotification(context, VibrationController.DOWNTIME_NOTIFICATION_ID,
                    "Downtime still running", category + " - " + minutes + " min elapsed");
            AlarmScheduler.scheduleDowntimeReminder(context);
        }
    }
}
