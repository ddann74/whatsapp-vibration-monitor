package com.whatsapp.vibrationmonitor;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.RemoteViews;
import java.util.List;

public class WhatsAppMonitorWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            updateWidget(context, appWidgetManager, id);
        }
    }

    public static void updateAllWidgets(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        ComponentName thisWidget = new ComponentName(context, WhatsAppMonitorWidgetProvider.class);
        int[] ids = mgr.getAppWidgetIds(thisWidget);
        for (int id : ids) {
            updateWidget(context, mgr, id);
        }
    }

    private static void updateWidget(Context context, AppWidgetManager mgr, int widgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_status);

        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        boolean monitoring = prefs.getBoolean(MainActivity.PREF_MONITORING_ENABLED, true);
        String group = prefs.getString(MainActivity.PREF_TARGET_GROUP, "");
        List<String> contacts = VibrationController.getTargetContacts(context);
        boolean alerting = VibrationController.isAlertActive();

        String statusLabel;
        if (alerting) {
            statusLabel = "\uD83D\uDD34 ALERT ACTIVE";
        } else if (!monitoring) {
            statusLabel = "\u23F8 Paused";
        } else if (group.trim().isEmpty() && contacts.isEmpty()) {
            statusLabel = "\u26A0 Nothing configured";
        } else {
            statusLabel = "\uD83D\uDFE2 Listening";
        }
        views.setTextViewText(R.id.widgetStatusText, statusLabel);
        views.setTextViewText(R.id.widgetGroupText,
                group.trim().isEmpty() ? "Group: (none)" : "Group: " + group);
        views.setTextViewText(R.id.widgetContactsText,
                contacts.isEmpty() ? "Contacts: (none)" : "Contacts: " + VibrationController.joinWithCommas(contacts));

        if (alerting) {
            views.setViewVisibility(R.id.widgetAckButton, View.VISIBLE);
            Intent ackIntent = new Intent(context, AcknowledgeReceiver.class);
            PendingIntent ackPendingIntent = PendingIntent.getBroadcast(
                    context, 0, ackIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.widgetAckButton, ackPendingIntent);
        } else {
            views.setViewVisibility(R.id.widgetAckButton, View.GONE);
        }

        // Tapping the widget body opens the app, for the occasional times you need to.
        Intent openIntent = new Intent(context, MainActivity.class);
        PendingIntent openPendingIntent = PendingIntent.getActivity(
                context, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widgetRoot, openPendingIntent);

        mgr.updateAppWidget(widgetId, views);
    }
}
