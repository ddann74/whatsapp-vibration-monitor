package com.whatsapp.vibrationmonitor;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import java.util.List;

public class WhatsAppNotificationListener extends NotificationListenerService {

    private static final String[] WHATSAPP_PACKAGES = {
            "com.whatsapp", "com.whatsapp.w4b"
    };

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(getApplicationContext()));
        }
        VibrationController.ensureChannel(getApplicationContext());
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        super.onNotificationPosted(sbn);

        String pkg = sbn.getPackageName();
        boolean isWhatsApp = false;
        for (String w : WHATSAPP_PACKAGES) {
            if (w.equals(pkg)) { isWhatsApp = true; break; }
        }
        if (!isWhatsApp) return;

        Notification notification = sbn.getNotification();
        if (notification == null) return;
        Bundle extras = notification.extras;
        if (extras == null) return;

        CharSequence titleCs = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence textCs = extras.getCharSequence(Notification.EXTRA_TEXT);
        String groupName = titleCs != null ? titleCs.toString().trim() : "";
        String text = textCs != null ? textCs.toString() : null;

        // Summary/group-summary notifications often carry no text - ignore those.
        if (text == null || text.trim().isEmpty()) return;

        String sender = extractSenderFromGroupText(text);

        // Record who's messaging regardless of pause state or target config, so the
        // in-app "recently seen senders" picker has real names to offer - not just
        // whichever chats happen to already be configured as targets.
        VibrationController.recordKnownSender(getApplicationContext(), groupName);
        if (sender != null) {
            VibrationController.recordKnownSender(getApplicationContext(), sender);
        }

        if (!VibrationController.isMonitoringEnabled(getApplicationContext())) return;

        String targetGroup = VibrationController.getTargetGroup(getApplicationContext()).trim();
        List<String> targetContacts = VibrationController.getTargetContacts(getApplicationContext());
        List<String> excludedContacts = VibrationController.getExcludedContacts(getApplicationContext());
        if (targetGroup.isEmpty() && targetContacts.isEmpty()) return; // nothing configured yet

        String effectiveSender = sender != null ? sender : groupName;
        String messageBody = sender != null ? text.substring(text.indexOf(": ") + 2) : text;
        if (matchesAnyContact(effectiveSender, excludedContacts) || matchesAnyContact(groupName, excludedContacts)
                || messageContainsAnyContact(messageBody, excludedContacts)) {
            return; // explicitly excluded - sender, chat, or a mention in the message itself
        }

        // The target group matches on every (non-excluded) message in that chat.
        // Individual contacts match either as the chat title itself (a direct 1:1 chat
        // with them) or as the "SenderName: " prefix WhatsApp adds to group notifications
        // (so specific people inside ANY group, including one other than the target
        // group, can trigger an alert too).
        boolean isTargetGroup = !targetGroup.isEmpty() && groupName.equalsIgnoreCase(targetGroup);
        boolean isDirectContactMatch = matchesAnyContact(groupName, targetContacts);
        boolean isGroupSenderMatch = sender != null && matchesAnyContact(sender, targetContacts);

        if (isTargetGroup || isDirectContactMatch || isGroupSenderMatch) {
            String alertSender = isGroupSenderMatch && !isTargetGroup ? sender + " (" + groupName + ")" : groupName;
            VibrationController.triggerAlert(getApplicationContext(), alertSender, text);
        }
    }

    private static boolean matchesAnyContact(String name, List<String> contacts) {
        if (name == null || name.isEmpty()) return false;
        for (String contact : contacts) {
            if (name.equalsIgnoreCase(contact)) return true;
        }
        return false;
    }

    /** Checks the message body (not the sender/chat name - those are matched
      * separately) for a plain, case-insensitive substring match on any excluded
      * contact's name. This is what lets an otherwise-matching message get
      * suppressed just because it mentions a blocked contact by name, e.g. an
      * accepted contact posting "hey John, check this out" where John is blocked.
      * Being a substring match, a short/common blocked name (e.g. "Will") can
      * occasionally over-match ordinary words containing it. */
    private static boolean messageContainsAnyContact(String text, List<String> contacts) {
        if (text == null || text.isEmpty()) return false;
        String lowerText = text.toLowerCase();
        for (String contact : contacts) {
            if (contact != null && !contact.trim().isEmpty() && lowerText.contains(contact.trim().toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    /** WhatsApp group notifications prefix the message text with "SenderName: " -
      * direct chats don't. This is the only signal available (from the notification
      * alone) about who sent a message inside a group. */
    private static String extractSenderFromGroupText(String text) {
        int idx = text.indexOf(": ");
        if (idx <= 0) return null;
        return text.substring(0, idx).trim();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        super.onNotificationRemoved(sbn);
        // If the user swipes away / clears our own alert notification, treat that
        // the same as tapping Acknowledge - the vibration should stop either way.
        if (getPackageName().equals(sbn.getPackageName())
                && sbn.getId() == VibrationController.ALERT_NOTIFICATION_ID) {
            VibrationController.acknowledgeAlert(getApplicationContext());
        }
    }
}
