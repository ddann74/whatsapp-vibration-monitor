package com.whatsapp.vibrationmonitor;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AcknowledgeReceiver extends BroadcastReceiver {
    public static final String EXTRA_NOTIFICATION_ID = "notification_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        int notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, VibrationController.ALERT_NOTIFICATION_ID);
        if (notificationId == VibrationController.ALERT_NOTIFICATION_ID) {
            VibrationController.acknowledgeAlert(context);
        } else {
            VibrationController.acknowledgeAlarmNotification(context, notificationId);
        }
    }
}
