package com.whatsapp.vibrationmonitor;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.net.Uri;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import androidx.core.app.NotificationCompat;
import androidx.core.app.Person;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public class WhatsAppNotificationListener extends NotificationListenerService {

    private static final String[] WHATSAPP_PACKAGES = {
            "com.whatsapp", "com.whatsapp.w4b"
    };

    // Defensive cap on how many messages ride along as Parcelable Intent extras -
    // this rarely matters (a ThreadMessage is a few short strings + a long + a file
    // path, not raw image bytes) but a pathologically long thread could in principle
    // push the full-screen PendingIntent's extras past the Binder transaction limit,
    // which fails CLOSED (the whole lock-screen launch silently doesn't happen) -
    // worse than just trimming to the most recent messages, which is what a user
    // mid-unread-streak actually wants to see first anyway.
    private static final int MAX_THREAD_MESSAGES = 60;

    private static final AtomicLong photoDirCounter = new AtomicLong();
    // Subdirectories older than this are safe to prune - generous enough that any
    // in-flight LockScreenAlertActivity render from that subdirectory has long since
    // finished, so pruning never races a still-reading decode call.
    private static final long PHOTO_DIR_PRUNE_AGE_MILLIS = 5 * 60 * 1000;

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(getApplicationContext()));
        }
        VibrationController.ensureChannel(getApplicationContext());
        CatchUpReports.sync(getApplicationContext());
        // One-time sweep on (re)connect - covers photo subdirectories left behind by
        // a process death mid-alert, which the per-alert pruning below wouldn't
        // otherwise ever revisit.
        deleteRecursively(new File(getCacheDir(), "lock_alert_photos"));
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

        collectForCatchUp(sbn);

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

        // Requirement change (2026-08-30, docs/blocked_contacts_thread_inclusion/PRD.md):
        // this used to also suppress on a plain substring match of an excluded
        // name against the message BODY, regardless of who actually sent it -
        // e.g. an accepted contact's "hey John, check this out" got silently
        // dropped just because John was excluded, even though John never sent
        // it. Per explicit driver request ("I only want to be notified if
        // they are not blocked" / "see all of them in full even if they are
        // blocked"), exclusion is now based purely on who sent the message or
        // which chat it's in - never on what the message happens to say.
        String effectiveSender = sender != null ? sender : groupName;
        if (matchesAnyContact(effectiveSender, excludedContacts) || matchesAnyContact(groupName, excludedContacts)) {
            return; // explicitly excluded - the sender themselves, or the chat/group itself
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
            ArrayList<ThreadMessage> thread = extractThreadMessages(notification, alertSender);
            // If this update carried no MessagingStyle, triggerAlert() falls back to
            // whatever fuller thread was last shown for this same unacknowledged
            // streak, rather than regressing the lock screen to a single line - see
            // VibrationController.triggerAlert.
            Notification.Action replyAction = findReplyAction(notification);
            VibrationController.triggerAlert(getApplicationContext(), alertSender, text, thread,
                    replyAction != null ? replyAction.actionIntent : null,
                    replyAction != null ? replyAction.getRemoteInputs() : null);
        }
    }

    /** Keeps a copy for the Catch Up screen. Runs before any of the alert rules, so chats
      * that never vibrate are summarised too, and a failure here must never stop an
      * alert. A chat ticked for clearing is dismissed once saved, unless it is one that
      * can raise an alert. */
    private void collectForCatchUp(StatusBarNotification sbn) {
        try {
            CatchUpStore store = CatchUpStore.get(this);
            String chat = store.record(sbn);
            if (chat == null || !store.clearedChats().contains(chat)) return;
            boolean canAlert = chat.equalsIgnoreCase(VibrationController.getTargetGroup(this).trim())
                    || matchesAnyContact(chat, VibrationController.getTargetContacts(this));
            if (!canAlert) cancelNotification(sbn.getKey());
        } catch (RuntimeException e) {
            android.util.Log.w("CatchUp", "Could not collect a message", e);
        }
    }

    /** Reads the notification's MessagingStyle history (sender, text, timestamp per
      * message) if WhatsApp attached one - it does for both 1:1 and group chats once
      * more than a single message is queued. Any photo attached to a message is
      * copied into this app's own cache dir immediately, because the message's
      * content:// Uri is only readable for as long as the source notification is
      * still posted - by the time the lock screen activity would try to load it
      * directly, WhatsApp may already have replaced or cleared that notification.
      * Returns an empty list (not null) if there's no MessagingStyle to read, so
      * LockScreenAlertActivity can fall back to the single title/text line. */
    private ArrayList<ThreadMessage> extractThreadMessages(Notification notification, String fallbackSender) {
        ArrayList<ThreadMessage> result = new ArrayList<>();
        NotificationCompat.MessagingStyle style =
                NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification);
        if (style == null) return result;

        // A UNIQUE subdirectory per extraction, not a shared one cleared-and-reused
        // each call. Two messages arriving close together used to race: the second
        // call's clearDirectory() could delete (or overwrite the same "photo_0.jpg"
        // filename under) files the first call's still-rendering LockScreenAlertActivity
        // hadn't finished decoding yet, silently losing or mixing up a photo. Root
        // photoDir is swept once per listener connect (see onListenerConnected) and
        // stale per-alert subdirectories are pruned by age below - never by "is
        // anything currently reading this", which is the thing that was racy.
        File photoRoot = new File(getCacheDir(), "lock_alert_photos");
        File photoDir = new File(photoRoot, "t" + photoDirCounter.incrementAndGet());
        pruneOldPhotoDirs(photoRoot, photoDir);

        List<NotificationCompat.MessagingStyle.Message> messages = style.getMessages();
        // Keep the MOST RECENT messages if WhatsApp's own history exceeds the cap -
        // those are what a user mid-unread-streak most needs to see, and this is a
        // last-resort safety net, not the expected path (see MAX_THREAD_MESSAGES).
        int fromIndex = Math.max(0, messages.size() - MAX_THREAD_MESSAGES);
        int photoIndex = 0;
        for (NotificationCompat.MessagingStyle.Message message : messages.subList(fromIndex, messages.size())) {
            Person person = message.getPerson();
            String sender = person != null && person.getName() != null
                    ? person.getName().toString() : fallbackSender;
            String localPhotoPath = null;
            Uri dataUri = message.getDataUri();
            String mimeType = message.getDataMimeType();
            if (dataUri != null && mimeType != null && mimeType.startsWith("image/")) {
                localPhotoPath = copyPhotoToCache(dataUri, photoDir, photoIndex++);
            }
            result.add(new ThreadMessage(sender, message.getText() != null ? message.getText().toString() : "",
                    message.getTimestamp(), localPhotoPath));
        }
        return result;
    }

    /** Deletes sibling per-alert photo subdirectories under photoRoot older than
      * PHOTO_DIR_PRUNE_AGE_MILLIS - never the one just created for this call. Bounds
      * cache growth across a long session without ever competing with whatever a
      * still-open LockScreenAlertActivity might currently be decoding from a recent
      * one. */
    private void pruneOldPhotoDirs(File photoRoot, File currentDir) {
        File[] children = photoRoot.listFiles();
        if (children == null) return;
        long cutoff = System.currentTimeMillis() - PHOTO_DIR_PRUNE_AGE_MILLIS;
        for (File child : children) {
            if (!child.equals(currentDir) && child.lastModified() < cutoff) {
                deleteRecursively(child);
            }
        }
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) deleteRecursively(child);
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    /** Copies one message's attached photo into this app's cache dir so it survives
      * past the source notification's own lifetime. Returns null (rather than
      * throwing) on any failure - a missing thumbnail shouldn't stop the rest of the
      * thread, or the alert itself, from showing. */
    private String copyPhotoToCache(Uri sourceUri, File photoDir, int index) {
        if (!photoDir.exists() && !photoDir.mkdirs()) return null;
        File outFile = new File(photoDir, "photo_" + index + ".jpg");
        try (InputStream in = getContentResolver().openInputStream(sourceUri);
             FileOutputStream out = new FileOutputStream(outFile)) {
            if (in == null) return null;
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return outFile.getAbsolutePath();
        } catch (IOException | SecurityException e) {
            return null;
        }
    }

    /** WhatsApp's own notification carries a "Reply" action with a RemoteInput
      * attached - the exact same action the system's own expanded-notification quick
      * reply UI uses. Finding and firing it (see LockScreenAlertActivity's Hold to
      * Reply button) sends a real message through WhatsApp itself, the same as if
      * the user had typed into that quick reply field - this never fabricates a
      * WhatsApp API call of its own. Matched by "has a RemoteInput" rather than by
      * the action's title text, since that's the actual signal Android uses and
      * isn't affected by locale/wording. */
    private Notification.Action findReplyAction(Notification notification) {
        if (notification.actions == null) return null;
        for (Notification.Action action : notification.actions) {
            if (action.getRemoteInputs() != null && action.getRemoteInputs().length > 0) {
                return action;
            }
        }
        return null;
    }

    private static boolean matchesAnyContact(String name, List<String> contacts) {
        if (name == null || name.isEmpty()) return false;
        for (String contact : contacts) {
            if (name.equalsIgnoreCase(contact)) return true;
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
