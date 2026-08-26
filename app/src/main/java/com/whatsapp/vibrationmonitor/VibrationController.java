package com.whatsapp.vibrationmonitor;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.widget.RemoteViews;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class VibrationController {

    public static final String CHANNEL_ID = "vibration_alerts";
    public static final String ACTION_ALERT_EVENT = "com.whatsapp.vibrationmonitor.ALERT_EVENT";
    public static final String EXTRA_LOG_MESSAGE = "log_message";
    public static final String EXTRA_LOG_LEVEL = "log_level";
    public static final String EXTRA_IS_ALERTING = "is_alerting";
    public static final String DEFAULT_PATTERN_STRING = "0,800,400";
    // A deliberately different shape from the message pattern above (which is one
    // steady buzz/pause loop) - two short pulses then a longer gap, so an alarm can
    // be told apart from an incoming message by feel alone, without looking.
    public static final String DEFAULT_ALARM_PATTERN_STRING = "0,400,200,400,1500";
    static final int ALERT_NOTIFICATION_ID = 4242;
    static final int RUN_CHECK_NOTIFICATION_ID = 4243;
    static final int RUN_ESTIMATE_NOTIFICATION_ID = 4244;
    static final int DOWNTIME_NOTIFICATION_ID = 4245;
    static final int RUN_STATUS_NOTIFICATION_ID = 4246;
    static final int DOWNTIME_STATUS_NOTIFICATION_ID = 4247;

    // Separate from CHANNEL_ID (the vibrating alert channel) on purpose - these
    // are ambient, always-there status notifications with a live-ticking timer,
    // not something that should ever vibrate or interrupt.
    public static final String STATUS_CHANNEL_ID = "run_downtime_status";

    private static volatile boolean alertActive = false;

    // See triggerAlert()/acknowledgeAlert() - the last non-empty message thread
    // shown for the CURRENT unacknowledged alert streak, kept so a later update with
    // no MessagingStyle of its own doesn't regress the lock screen to a single line.
    private static volatile ArrayList<ThreadMessage> lastNonEmptyThread = null;

    // Held only for the duration of an active alert (see triggerAlert/
    // acknowledgeAlert) - WAKE_LOCK was already declared in the manifest but never
    // actually used anywhere in this app. Without it, Doze can put the CPU to sleep
    // mid-alert on some devices even with battery-optimization exemption granted,
    // which would cut the vibration loop short. A capped safety timeout (see
    // ALERT_WAKELOCK_TIMEOUT_MILLIS) guarantees this can never be held forever even
    // if acknowledgeAlert is somehow never reached.
    private static PowerManager.WakeLock alertWakeLock;
    private static final long ALERT_WAKELOCK_TIMEOUT_MILLIS = 10 * 60 * 1000L;

    public static boolean isAlertActive() {
        return alertActive;
    }

    public static boolean isMonitoringEnabled(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(MainActivity.PREF_MONITORING_ENABLED, true);
    }

    public static String getTargetGroup(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(MainActivity.PREF_TARGET_GROUP, "");
    }

    public static List<String> getTargetContacts(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        return parseContacts(prefs.getString(MainActivity.PREF_TARGET_CONTACTS, ""));
    }

    /** Parses a comma-separated contact list, dropping case-insensitive duplicates
      * (keeping the first occurrence). This is the single place every caller reads a
      * contacts field through - matching logic, the pickers, and Save Settings - so
      * a duplicate typed by hand or introduced some other way can never surface
      * anywhere, not just wherever it happened to be typed. */
    public static List<String> parseContacts(String raw) {
        List<String> result = new ArrayList<>();
        if (raw == null) return result;
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            boolean alreadyPresent = false;
            for (String existing : result) {
                if (existing.equalsIgnoreCase(trimmed)) { alreadyPresent = true; break; }
            }
            if (!alreadyPresent) result.add(trimmed);
        }
        return result;
    }

    /** String.join(CharSequence, Iterable) needs API 26 - this app's minSdk is 21,
      * so it's built by hand instead of relying on that method. */
    public static String joinWithCommas(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    public static List<String> getExcludedContacts(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        return parseContacts(prefs.getString(MainActivity.PREF_EXCLUDED_CONTACTS, ""));
    }

    /** Records a name seen in a WhatsApp notification (a sender or a chat title) so the
      * in-app "recently seen senders" picker has real names to offer, instead of making
      * the user type and guess exact spelling. Recorded regardless of whether monitoring
      * is paused or any target is configured yet. */
    public static synchronized void recordKnownSender(Context context, String name) {
        if (name == null || name.trim().isEmpty()) return;
        String trimmedName = name.trim();
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> known = new HashSet<>(prefs.getStringSet(MainActivity.PREF_KNOWN_SENDERS, new HashSet<>()));
        for (String existing : known) {
            if (existing.equalsIgnoreCase(trimmedName)) return;
        }
        known.add(trimmedName);
        prefs.edit().putStringSet(MainActivity.PREF_KNOWN_SENDERS, known).apply();
    }

    public static List<String> getKnownSenders(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        List<String> result = new ArrayList<>(prefs.getStringSet(MainActivity.PREF_KNOWN_SENDERS, new HashSet<>()));
        Collections.sort(result, String.CASE_INSENSITIVE_ORDER);
        return result;
    }

    /** Stored as indexed keys (message_template_0, message_template_1, ...) rather
      * than one delimited string, so saved messages can contain commas, newlines, or
      * anything else without any escaping/splitting risk. */
    public static List<String> getMessageTemplates(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(MainActivity.PREF_TEMPLATE_COUNT, 0);
        List<String> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String message = prefs.getString(MainActivity.PREF_TEMPLATE_PREFIX + i, null);
            if (message != null && !message.trim().isEmpty()) result.add(message);
        }
        return result;
    }

    public static synchronized void addMessageTemplate(Context context, String message) {
        if (message == null || message.trim().isEmpty()) return;
        String trimmed = message.trim();
        List<String> existing = getMessageTemplates(context);
        for (String e : existing) {
            if (e.equalsIgnoreCase(trimmed)) return; // already saved
        }
        existing.add(trimmed);
        saveMessageTemplates(context, existing);
    }

    public static synchronized void removeMessageTemplate(Context context, String message) {
        List<String> existing = getMessageTemplates(context);
        existing.remove(message);
        saveMessageTemplates(context, existing);
    }

    private static void saveMessageTemplates(Context context, List<String> templates) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        int oldCount = prefs.getInt(MainActivity.PREF_TEMPLATE_COUNT, 0);
        for (int i = 0; i < oldCount; i++) {
            editor.remove(MainActivity.PREF_TEMPLATE_PREFIX + i);
        }
        for (int i = 0; i < templates.size(); i++) {
            editor.putString(MainActivity.PREF_TEMPLATE_PREFIX + i, templates.get(i));
        }
        editor.putInt(MainActivity.PREF_TEMPLATE_COUNT, templates.size());
        editor.apply();
    }

    /** Caches a name -> phone number mapping learned from a contact picker
      * interaction (target/excluded/recipient), so Quick Reply from an alert can
      * pre-fill a number for a name it's seen before without a background contacts
      * lookup - which would need the READ_CONTACTS permission this app otherwise
      * avoids entirely. */
    public static void rememberContactNumber(Context context, String name, String phone) {
        if (name == null || name.trim().isEmpty() || phone == null || phone.trim().isEmpty()) return;
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(contactNumberKey(name), phone.trim()).apply();
    }

    public static String getRememberedNumber(Context context, String name) {
        if (name == null || name.trim().isEmpty()) return null;
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(contactNumberKey(name), null);
    }

    private static String contactNumberKey(String name) {
        return "contact_number_" + name.trim().toLowerCase();
    }

    public static long[] getVibrationPattern(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        long[] pattern = parseVibrationPattern(prefs.getString(MainActivity.PREF_VIBRATION_PATTERN, DEFAULT_PATTERN_STRING));
        return pattern != null ? pattern : parseVibrationPattern(DEFAULT_PATTERN_STRING);
    }

    public static long[] getAlarmVibrationPattern(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        long[] pattern = parseVibrationPattern(prefs.getString(MainActivity.PREF_ALARM_VIBRATION_PATTERN, DEFAULT_ALARM_PATTERN_STRING));
        return pattern != null ? pattern : parseVibrationPattern(DEFAULT_ALARM_PATTERN_STRING);
    }

    /** Formats a double to one decimal place without String.format: this file's Java
      * source is generated through Python string templates that use their own
      * substitution syntax, so a literal Java decimal-format specifier would collide
      * with that - either crashing the generator or silently shifting every
      * placeholder after it. Rounds via integer arithmetic instead, sidestepping the
      * issue entirely and avoiding floating-point display artifacts. */
    public static String formatOneDecimal(double value) {
        long rounded = Math.round(value * 10);
        long whole = rounded / 10;
        long frac = Math.abs(rounded % 10);
        return whole + "." + frac;
    }

    /** Quantities are reported in whole kilos - fractions of a kilo aren't
      * meaningful on the shop floor, unlike a rate (kg/h) or a duration (h), which
      * keep formatOneDecimal's precision. */
    public static String formatWholeKg(double value) {
        return String.valueOf(Math.round(value));
    }

    /** Same HH:MM:SS shape as MainActivity's live Run/Downtime timers, but static
      * so AlarmReceiver (outside the UI layer) can build alarm text that includes
      * elapsed time without duplicating the formatting logic. */
    public static String formatElapsedTime(long millis) {
        long totalSeconds = Math.max(0, millis) / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return (hours < 10 ? "0" + hours : String.valueOf(hours)) + ":"
                + (minutes < 10 ? "0" + minutes : String.valueOf(minutes)) + ":"
                + (seconds < 10 ? "0" + seconds : String.valueOf(seconds));
    }

    public static String formatDateTime(long millis) {
        return new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    public static String formatDateOnly(long millis) {
        return new SimpleDateFormat("dd MMM", Locale.getDefault()).format(new Date(millis));
    }

    public static String formatHourMinute(long millis) {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    /** String.join needs API 26 too (see joinWithCommas above) - same fix, newline
      * delimiter instead of comma, for rendering history lists. */
    public static String joinWithNewlines(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    // ── Production Run log ───────────────────────────────────────────────────────

    /** Stored as indexed keys per entry (run_log_0_product, run_log_0_start, ...),
      * same reasoning as message templates: arbitrary product text with no escaping
      * risk, and no need to serialize/deserialize a whole list on every write. */
    public static synchronized void appendRunLog(Context context, String product, long start, long end, double qtyKg, double rateKgPerHour) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(MainActivity.PREF_RUN_LOG_COUNT, 0);
        String prefix = MainActivity.PREF_RUN_LOG_PREFIX + count;
        prefs.edit()
                .putString(prefix + "_product", product)
                .putLong(prefix + "_start", start)
                .putLong(prefix + "_end", end)
                .putFloat(prefix + "_qty", (float) qtyKg)
                .putFloat(prefix + "_rate", (float) rateKgPerHour)
                .putInt(MainActivity.PREF_RUN_LOG_COUNT, count + 1)
                .apply();
    }

    /** Column widths for the fixed-width Run History table - runHistoryText renders
      * in monospace, so padding cells to these widths is what makes them actually
      * line up as columns instead of just being comma-separated text. Finish is left
      * unpadded since it's the last column and has nothing after it to align with. */
    private static final int RUN_HISTORY_COL_PRODUCT = 14;
    private static final int RUN_HISTORY_COL_QTY = 5;
    private static final int RUN_HISTORY_COL_RATE = 6;
    private static final int RUN_HISTORY_COL_DATE = 6;
    private static final int RUN_HISTORY_COL_TIME = 5;

    public static List<String> getRunHistoryLines(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(MainActivity.PREF_RUN_LOG_COUNT, 0);
        List<String> lines = new ArrayList<>();
        if (count == 0) return lines;
        lines.add(runHistoryRow("Product", "Qty", "Rate", "Date", "Start", "Finish"));
        for (int i = count - 1; i >= 0; i--) {
            String prefix = MainActivity.PREF_RUN_LOG_PREFIX + i;
            String product = prefs.getString(prefix + "_product", "?");
            float qty = prefs.getFloat(prefix + "_qty", 0);
            float rate = prefs.getFloat(prefix + "_rate", 0);
            long start = prefs.getLong(prefix + "_start", 0);
            long end = prefs.getLong(prefix + "_end", 0);
            lines.add(runHistoryRow(product, formatWholeKg(qty), formatOneDecimal(rate),
                    formatDateOnly(start), formatHourMinute(start), formatHourMinute(end)));
        }
        return lines;
    }

    private static String runHistoryRow(String product, String qty, String rate, String date, String start, String finish) {
        return padRight(truncate(product, RUN_HISTORY_COL_PRODUCT), RUN_HISTORY_COL_PRODUCT) + " "
                + padLeft(qty, RUN_HISTORY_COL_QTY) + " "
                + padLeft(rate, RUN_HISTORY_COL_RATE) + " "
                + padRight(date, RUN_HISTORY_COL_DATE) + " "
                + padRight(start, RUN_HISTORY_COL_TIME) + " "
                + finish;
    }

    private static String truncate(String value, int maxLength) {
        if (value.length() <= maxLength) return value;
        if (maxLength <= 3) return value.substring(0, maxLength);
        return value.substring(0, maxLength - 3) + "...";
    }

    private static String padRight(String value, int width) {
        StringBuilder sb = new StringBuilder(value);
        while (sb.length() < width) sb.append(' ');
        return sb.toString();
    }

    private static String padLeft(String value, int width) {
        StringBuilder sb = new StringBuilder();
        for (int i = value.length(); i < width; i++) sb.append(' ');
        sb.append(value);
        return sb.toString();
    }

    /** Plain mean of historical rates (kg/h) for an exact, case-insensitive product
      * name match. Returns 0 if no past runs of that product exist yet - callers
      * should treat that as "no estimate available", not a real rate of zero. */
    public static double getHistoricalAverageRate(Context context, String product) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(MainActivity.PREF_RUN_LOG_COUNT, 0);
        double sum = 0;
        int matches = 0;
        for (int i = 0; i < count; i++) {
            String prefix = MainActivity.PREF_RUN_LOG_PREFIX + i;
            String loggedProduct = prefs.getString(prefix + "_product", "");
            if (loggedProduct.equalsIgnoreCase(product)) {
                sum += prefs.getFloat(prefix + "_rate", 0);
                matches++;
            }
        }
        return matches > 0 ? sum / matches : 0;
    }

    // ── Downtime log ──────────────────────────────────────────────────────────────

    public static synchronized void appendDowntimeLog(Context context, String category, long start, long end) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(MainActivity.PREF_DOWNTIME_LOG_COUNT, 0);
        String prefix = MainActivity.PREF_DOWNTIME_LOG_PREFIX + count;
        prefs.edit()
                .putString(prefix + "_category", category)
                .putLong(prefix + "_start", start)
                .putLong(prefix + "_end", end)
                .putInt(MainActivity.PREF_DOWNTIME_LOG_COUNT, count + 1)
                .apply();
    }

    public static List<String> getDowntimeHistoryLines(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(MainActivity.PREF_DOWNTIME_LOG_COUNT, 0);
        List<String> lines = new ArrayList<>();
        for (int i = count - 1; i >= 0; i--) {
            String prefix = MainActivity.PREF_DOWNTIME_LOG_PREFIX + i;
            String category = prefs.getString(prefix + "_category", "?");
            long start = prefs.getLong(prefix + "_start", 0);
            long end = prefs.getLong(prefix + "_end", 0);
            double minutes = (end - start) / 60000.0;
            lines.add(category + ": " + formatOneDecimal(minutes) + " min"
                    + " (" + formatDateTime(start) + " to " + formatDateTime(end) + ")");
        }
        return lines;
    }

    // -- Report support (Production Run + Downtime) --------------------------------

    /** Immutable snapshot of one logged production run, used when building report
      * text - avoids re-reading SharedPreferences field-by-field at every call site. */
    public static class RunRecord {
        public final String product;
        public final long start;
        public final long end;
        public final double qtyKg;
        public final double rateKgPerHour;

        public RunRecord(String product, long start, long end, double qtyKg, double rateKgPerHour) {
            this.product = product;
            this.start = start;
            this.end = end;
            this.qtyKg = qtyKg;
            this.rateKgPerHour = rateKgPerHour;
        }
    }

    public static int getRunRecordCount(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(MainActivity.PREF_RUN_LOG_COUNT, 0);
    }

    public static RunRecord getRunRecordAt(Context context, int index) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String prefix = MainActivity.PREF_RUN_LOG_PREFIX + index;
        String product = prefs.getString(prefix + "_product", "?");
        long start = prefs.getLong(prefix + "_start", 0);
        long end = prefs.getLong(prefix + "_end", 0);
        float qty = prefs.getFloat(prefix + "_qty", 0);
        float rate = prefs.getFloat(prefix + "_rate", 0);
        return new RunRecord(product, start, end, qty, rate);
    }

    public static RunRecord getLastRunRecord(Context context) {
        int count = getRunRecordCount(context);
        if (count == 0) return null;
        return getRunRecordAt(context, count - 1);
    }

    /** Runs whose start time falls within today's calendar day (device-local
      * timezone), most recent first - used for the Daily Report. */
    public static List<RunRecord> getRunRecordsForToday(Context context) {
        long[] bounds = todayBounds();
        List<RunRecord> results = new ArrayList<>();
        int count = getRunRecordCount(context);
        for (int i = count - 1; i >= 0; i--) {
            RunRecord record = getRunRecordAt(context, i);
            if (record.start >= bounds[0] && record.start < bounds[1]) {
                results.add(record);
            }
        }
        return results;
    }

    /** Sums the portion of every logged downtime entry that overlaps
      * [windowStart, windowEnd), in whole minutes - used to report "downtime during
      * this run" even though Start/Stop Run and Start/Stop Downtime are tracked
      * independently and can overlap in either direction. */
    public static double getDowntimeDuringWindow(Context context, long windowStart, long windowEnd) {
        SharedPreferences prefs = context.getSharedPreferences(
                MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(MainActivity.PREF_DOWNTIME_LOG_COUNT, 0);
        double totalMinutes = 0;
        for (int i = 0; i < count; i++) {
            String prefix = MainActivity.PREF_DOWNTIME_LOG_PREFIX + i;
            long start = prefs.getLong(prefix + "_start", 0);
            long end = prefs.getLong(prefix + "_end", 0);
            long overlapStart = Math.max(start, windowStart);
            long overlapEnd = Math.min(end, windowEnd);
            if (overlapEnd > overlapStart) {
                totalMinutes += (overlapEnd - overlapStart) / 60000.0;
            }
        }
        return totalMinutes;
    }

    /** getDowntimeDuringWindow only sees downtime that's already been logged
      * (Stop Downtime writes the log entry) - this adds the live portion of a
      * downtime that's still in progress and hasn't been logged yet, so a
      * currently-open downtime counts immediately rather than only after it's
      * stopped. Promoted out of what used to be a MainActivity-only
      * calculation so the lock-screen Run chronometer can use the exact same
      * math as the in-app Actual Run Time readout - one formula, not two. */
    public static double liveDowntimeDuringWindow(Context context, long windowStart, long windowEnd) {
        double minutes = getDowntimeDuringWindow(context, windowStart, windowEnd);
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        if (prefs.getBoolean(MainActivity.PREF_DOWNTIME_ACTIVE, false)) {
            long downtimeStart = prefs.getLong(MainActivity.PREF_DOWNTIME_START_MILLIS, windowEnd);
            long overlapStart = Math.max(downtimeStart, windowStart);
            if (windowEnd > overlapStart) {
                minutes += (windowEnd - overlapStart) / 60000.0;
            }
        }
        return minutes;
    }

    /** Wall-clock time since the run started, minus whatever downtime has
      * happened (or is happening right now) inside that window - this is what
      * actually ticks forward on the lock screen's Run timer. It's provably
      * constant for the entire time a Downtime is active (both the elapsed
      * time and the downtime-so-far grow at the same rate, so their
      * difference doesn't move), which is exactly "pauses during downtime" -
      * no separate pause/resume state to keep in sync, the formula already
      * produces it on its own from whatever the current Downtime state is. */
    public static long currentRunProductionElapsedMillis(Context context, long runStart) {
        long now = System.currentTimeMillis();
        long downtimeMillis = Math.round(liveDowntimeDuringWindow(context, runStart, now) * 60000.0);
        return Math.max(0, (now - runStart) - downtimeMillis);
    }

    public static double getTotalDowntimeForToday(Context context) {
        long[] bounds = todayBounds();
        return getDowntimeDuringWindow(context, bounds[0], bounds[1]);
    }

    private static long[] todayBounds() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        long startOfDay = calendar.getTimeInMillis();
        calendar.add(Calendar.DAY_OF_YEAR, 1);
        long startOfNextDay = calendar.getTimeInMillis();
        return new long[]{startOfDay, startOfNextDay};
    }

    /** Parses a comma-separated list of millisecond durations (alternating off/on,
      * starting with the initial delay) into a vibration pattern. Returns null if
      * the text doesn't parse to at least 2 non-negative values, so callers can
      * fall back to the previous pattern instead of silently accepting garbage. */
    public static long[] parseVibrationPattern(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        String[] parts = raw.trim().split(",");
        if (parts.length < 2) return null;
        long[] pattern = new long[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                long v = Long.parseLong(parts[i].trim());
                if (v < 0) return null;
                pattern[i] = v;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return pattern;
    }

    public static synchronized void triggerAlert(Context context, String sender, String message) {
        triggerAlert(context, sender, message, null, null, null);
    }

    /** Same as the 3-arg triggerAlert, plus the full recent-message thread (with any
      * photos already copied to local storage) and, if WhatsApp's own notification
      * had one, its Reply action - passed through to LockScreenAlertActivity so the
      * lock screen can show more than the single line that triggered the alert and
      * offer Hold to Reply. Either can be null/empty; the lock screen falls back to
      * the single title/text line and Acknowledge-only when they are.
      *
      * Deliberately does NOT bail out early when an alert is already active (unlike
      * before this fix, which returned immediately here for every message after the
      * first unacknowledged one). WhatsApp accumulates every unread message for a
      * chat into one growing MessagingStyle thread until it's actually opened - so
      * [thread] here is always WhatsApp's current full unread list, not just the one
      * message that just arrived. Bailing out meant only the very first message of
      * an unacknowledged streak ever reached the lock screen; every message after it
      * was silently dropped, so a second, third, etc. message never updated what was
      * showing - the opposite of the intended "see every unacknowledged message"
      * behavior. LockScreenAlertActivity is launchMode=singleInstance specifically so
      * re-notifying (same ALERT_NOTIFICATION_ID, same PendingIntent request codes,
      * FLAG_UPDATE_CURRENT) re-delivers through onNewIntent/bindContent() and redraws
      * with the latest full thread rather than spawning a second screen. */
    public static synchronized void triggerAlert(Context context, String sender, String message,
            ArrayList<ThreadMessage> thread, PendingIntent replyPendingIntent, RemoteInput[] replyRemoteInputs) {
        if (thread != null && !thread.isEmpty()) {
            lastNonEmptyThread = thread;
        } else if (alertActive && lastNonEmptyThread != null) {
            // This update's notification carried no MessagingStyle (a collapsed or
            // rate-limited notification, most likely) but an earlier message in this
            // same unacknowledged streak did - keep showing that fuller thread rather
            // than regressing the lock screen back down to a single line. Cleared on
            // acknowledgeAlert() below so a later, genuinely new alert never starts
            // from stale data.
            thread = lastNonEmptyThread;
        }
        alertActive = true;

        acquireAlertWakeLock(context);

        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            long[] pattern = getVibrationPattern(context);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }
        }

        showAlertNotification(context, sender, message, thread, replyPendingIntent, replyRemoteInputs);
        // Thread size logged here on purpose - it's the one number that lets you
        // check, from the in-app Log tab, whether WhatsApp's own notification ever
        // carried more of an unread streak than what's showing on the lock screen
        // (compare against the unread count visible in WhatsApp itself).
        String threadNote = thread != null && !thread.isEmpty() ? " [" + thread.size() + " in thread]" : "";
        broadcastEvent(context, "Alert: " + sender + ": " + message + threadNote, "WARNING", true);
        WhatsAppMonitorWidgetProvider.updateAllWidgets(context);
    }

    /** Text sent by the lock screen's Hold to Reply button - editable from Settings,
      * "On my way" until then. Deliberately a single fixed preset rather than a full
      * compose box: composing on the lock screen would mean either exposing a
      * keyboard over the keyguard or unlocking first, both of which defeat the point
      * of a reply that works without unlocking. */
    public static String getQuickReplyPresetText(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String text = prefs.getString(MainActivity.PREF_QUICK_REPLY_PRESET_TEXT, "").trim();
        return text.isEmpty() ? "On my way" : text;
    }

    public static void setQuickReplyPresetText(Context context, String text) {
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(MainActivity.PREF_QUICK_REPLY_PRESET_TEXT, text.trim()).apply();
    }

    public static synchronized void acknowledgeAlert(Context context) {
        alertActive = false;
        lastNonEmptyThread = null;
        releaseAlertWakeLock();

        // Always attempt to cancel, even if our in-memory "alertActive" flag says
        // there's nothing active - the app process can be killed and restarted
        // (common on some OEMs like Oppo/ColorOS) between the alert firing and
        // the user acknowledging it, which would silently reset this flag while
        // the vibration/notification are still live.
        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null) vibrator.cancel();

        NotificationManagerCompat.from(context).cancel(ALERT_NOTIFICATION_ID);
        broadcastEvent(context, "Alert acknowledged", "INFO", false);
        WhatsAppMonitorWidgetProvider.updateAllWidgets(context);
    }

    private static synchronized void acquireAlertWakeLock(Context context) {
        if (alertWakeLock != null && alertWakeLock.isHeld()) return;
        PowerManager powerManager = (PowerManager) context.getApplicationContext()
                .getSystemService(Context.POWER_SERVICE);
        if (powerManager == null) return;
        alertWakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,
                context.getPackageName() + ":alert_wakelock");
        alertWakeLock.acquire(ALERT_WAKELOCK_TIMEOUT_MILLIS);
    }

    private static synchronized void releaseAlertWakeLock() {
        if (alertWakeLock != null && alertWakeLock.isHeld()) {
            alertWakeLock.release();
        }
        alertWakeLock = null;
    }

    /** Acknowledges a run-check / estimated-completion / downtime-reminder alarm -
      * deliberately separate from acknowledgeAlert() above, since those track their
      * own "is a run/downtime currently active" state via SharedPreferences rather
      * than the single alertActive flag, and stopping one shouldn't touch the other. */
    public static void acknowledgeAlarmNotification(Context context, int notificationId) {
        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null) vibrator.cancel();
        NotificationManagerCompat.from(context).cancel(notificationId);
    }

    /** Vibrates with the alarm pattern (distinct from the message pattern) and shows
      * a high-priority notification with its own Acknowledge action, for the
      * run-check, estimated-completion, and downtime-reminder alarms. */
    public static synchronized void triggerAlarmNotification(Context context, int notificationId, String title, String text) {
        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            long[] pattern = getAlarmVibrationPattern(context);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }
        }

        Intent ackIntent = new Intent(context, AcknowledgeReceiver.class);
        ackIntent.putExtra(AcknowledgeReceiver.EXTRA_NOTIFICATION_ID, notificationId);
        PendingIntent ackPendingIntent = PendingIntent.getBroadcast(
                context, notificationId, ackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // Shows the same title/text plus its own Acknowledge button directly over
        // the lock screen, so the user doesn't have to unlock the phone just to
        // read and dismiss a run-check/downtime alarm.
        Intent fullScreenIntent = new Intent(context, LockScreenAlertActivity.class);
        fullScreenIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        fullScreenIntent.putExtra(LockScreenAlertActivity.EXTRA_TITLE, title);
        fullScreenIntent.putExtra(LockScreenAlertActivity.EXTRA_TEXT, text);
        fullScreenIntent.putExtra(LockScreenAlertActivity.EXTRA_NOTIFICATION_ID, notificationId);
        PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(
                context, notificationId, fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(false)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .addAction(0, "Acknowledge", ackPendingIntent);

        NotificationManagerCompat.from(context).notify(notificationId, builder.build());
        broadcastEvent(context, title + ": " + text, "WARNING", false);
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Vibration Alerts", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Alerts for important WhatsApp messages");
            nm.createNotificationChannel(channel);

            NotificationChannel statusChannel = new NotificationChannel(
                    STATUS_CHANNEL_ID, "Run / Downtime Timers", NotificationManager.IMPORTANCE_LOW);
            statusChannel.setDescription("Live elapsed time while a Production Run or Downtime is active");
            statusChannel.setSound(null, null);
            nm.createNotificationChannel(statusChannel);
        }
    }

    // Same green/red the rest of the app already uses for Start/Stop buttons -
    // production time reads as "go", downtime reads as "stop", at a glance and
    // in the dark, without having to read which word is which.
    private static final int COLOR_RUN_STATUS = 0xFF00C853;
    private static final int COLOR_DOWNTIME_STATUS = 0xFFFF1744;

    /** Posts (or updates) an ongoing, silent notification for the active
      * Production Run, in green - visible on the lock screen the whole time
      * it's running, not just when an alarm fires. Shows the started time as
      * a subtitle since that stays relevant the whole time. Unlike the
      * Downtime version, this one pauses: while a Downtime is active, the
      * timer freezes at the production time banked so far instead of
      * ticking, and resumes from there once Downtime stops - production
      * elapsed and wall-clock elapsed are meant to diverge by exactly however
      * long the line's been down. Call this again whenever Downtime starts or
      * stops (see MainActivity) so the notification actually reflects that. */
    public static void showRunStatusNotification(Context context, String product, long startMillis) {
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        boolean pausedForDowntime = prefs.getBoolean(MainActivity.PREF_DOWNTIME_ACTIVE, false);
        long productionElapsed = currentRunProductionElapsedMillis(context, startMillis);
        long virtualStart = System.currentTimeMillis() - productionElapsed;

        String subtitle = "Started " + formatHourMinute(startMillis) + (pausedForDowntime ? " - paused for downtime" : "");
        postRunningStatusNotification(context, RUN_STATUS_NOTIFICATION_ID, "Run active: " + product, subtitle,
                chronometerBase(virtualStart), !pausedForDowntime, COLOR_RUN_STATUS);
    }

    /** Replaces the ongoing "Run active" notification with a one-shot, dismissible
      * summary showing both the started and stopped times - posted to the same
      * notification ID, so it swaps in place rather than stacking alongside it. */
    public static void showRunFinishedNotification(Context context, String product, long startMillis, long endMillis) {
        String subtitle = "Started " + formatHourMinute(startMillis) + " - Stopped " + formatHourMinute(endMillis)
                + " - " + formatElapsedTime(endMillis - startMillis) + " elapsed";
        postFinishedStatusNotification(context, RUN_STATUS_NOTIFICATION_ID, "Run finished: " + product, subtitle, COLOR_RUN_STATUS);
    }

    /** Same idea as showRunStatusNotification, in red, for the active Downtime
      * category - always just ticks from its own start, no pausing (nothing
      * pauses Downtime itself, only the Run timer pauses for it). */
    public static void showDowntimeStatusNotification(Context context, String category, long startMillis) {
        String subtitle = "Started " + formatHourMinute(startMillis);
        postRunningStatusNotification(context, DOWNTIME_STATUS_NOTIFICATION_ID, "Downtime active: " + category, subtitle,
                chronometerBase(startMillis), true, COLOR_DOWNTIME_STATUS);
    }

    /** Same idea as showRunFinishedNotification, in red, for a Downtime that just ended. */
    public static void showDowntimeFinishedNotification(Context context, String category, long startMillis, long endMillis) {
        String subtitle = "Started " + formatHourMinute(startMillis) + " - Stopped " + formatHourMinute(endMillis)
                + " - " + formatElapsedTime(endMillis - startMillis) + " elapsed";
        postFinishedStatusNotification(context, DOWNTIME_STATUS_NOTIFICATION_ID, "Downtime finished: " + category, subtitle, COLOR_DOWNTIME_STATUS);
    }

    private static void postRunningStatusNotification(Context context, int notificationId, String title, String subtitle, long chronometerBaseValue, boolean running, int color) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.notification_status);
        views.setTextViewText(R.id.statusTitle, title);
        views.setTextColor(R.id.statusTitle, color);
        views.setTextViewText(R.id.statusSubtitle, subtitle);
        views.setViewVisibility(R.id.statusChronometer, View.VISIBLE);
        views.setTextColor(R.id.statusChronometer, color);
        views.setChronometer(R.id.statusChronometer, chronometerBaseValue, null, running);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, STATUS_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .setStyle(new NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(views)
                .setCustomBigContentView(views)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setColor(color);
        NotificationManagerCompat.from(context).notify(notificationId, builder.build());
    }

    /** The stopped counterpart of postRunningStatusNotification - no chronometer
      * (there's nothing left to tick), not ongoing, dismissible, since it's a
      * one-time record of what just happened rather than a live status. */
    private static void postFinishedStatusNotification(Context context, int notificationId, String title, String subtitle, int color) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.notification_status);
        views.setTextViewText(R.id.statusTitle, title);
        views.setTextColor(R.id.statusTitle, color);
        views.setTextViewText(R.id.statusSubtitle, subtitle);
        views.setViewVisibility(R.id.statusChronometer, View.GONE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, STATUS_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .setStyle(new NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(views)
                .setCustomBigContentView(views)
                .setOngoing(false)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setColor(color);
        NotificationManagerCompat.from(context).notify(notificationId, builder.build());
    }

    /** Chronometer (both the raw widget and RemoteViews.setChronometer) reads
      * its base against SystemClock.elapsedRealtime() - "time since boot" - not
      * System.currentTimeMillis() - "time since 1970". Passing a wall-clock
      * start time straight in as the base would make it display nonsense.
      * This converts a wall-clock start time into the elapsedRealtime-based
      * base that actually produces the right ticking display. Public so
      * LockScreenAlertActivity's own Chronometer views can use the same
      * conversion instead of duplicating it. */
    public static long chronometerBase(long startMillisWallClock) {
        long elapsedSinceStart = System.currentTimeMillis() - startMillisWallClock;
        return SystemClock.elapsedRealtime() - elapsedSinceStart;
    }

    private static void showAlertNotification(Context context, String sender, String message,
            ArrayList<ThreadMessage> thread, PendingIntent replyPendingIntentForWhatsApp, RemoteInput[] replyRemoteInputs) {
        Intent ackIntent = new Intent(context, AcknowledgeReceiver.class);
        PendingIntent ackPendingIntent = PendingIntent.getBroadcast(
                context, 0, ackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // Tapping the notification body opens straight into Quick Reply for this
        // sender, rather than just bringing the app to the foreground.
        Intent replyIntent = new Intent(context, MainActivity.class);
        replyIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        replyIntent.putExtra(MainActivity.EXTRA_QUICK_REPLY_SENDER, sender);
        PendingIntent replyPendingIntent = PendingIntent.getActivity(
                context, 1, replyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // Shows the sender/message and its own Acknowledge button directly over the
        // lock screen - the same reasoning as the alarm notifications above, but
        // this is the one people actually asked for: no unlocking just to see who
        // messaged and to stop the vibration.
        Intent fullScreenIntent = new Intent(context, LockScreenAlertActivity.class);
        fullScreenIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        fullScreenIntent.putExtra(LockScreenAlertActivity.EXTRA_TITLE, "Important message from " + sender);
        fullScreenIntent.putExtra(LockScreenAlertActivity.EXTRA_TEXT, message);
        fullScreenIntent.putExtra(LockScreenAlertActivity.EXTRA_NOTIFICATION_ID, ALERT_NOTIFICATION_ID);
        if (thread != null && !thread.isEmpty()) {
            fullScreenIntent.putParcelableArrayListExtra(LockScreenAlertActivity.EXTRA_MESSAGES, thread);
        }
        if (replyPendingIntentForWhatsApp != null && replyRemoteInputs != null) {
            fullScreenIntent.putExtra(LockScreenAlertActivity.EXTRA_REPLY_PENDING_INTENT, replyPendingIntentForWhatsApp);
            fullScreenIntent.putExtra(LockScreenAlertActivity.EXTRA_REPLY_REMOTE_INPUTS, (android.os.Parcelable[]) replyRemoteInputs);
        }
        PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(
                context, 2, fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("Important message from " + sender)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(false)
                .setContentIntent(replyPendingIntent)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .addAction(0, "Acknowledge", ackPendingIntent);

        NotificationManagerCompat.from(context).notify(ALERT_NOTIFICATION_ID, builder.build());
    }

    private static void broadcastEvent(Context context, String message, String level, boolean alerting) {
        Intent intent = new Intent(ACTION_ALERT_EVENT);
        intent.putExtra(EXTRA_LOG_MESSAGE, message);
        intent.putExtra(EXTRA_LOG_LEVEL, level);
        intent.putExtra(EXTRA_IS_ALERTING, alerting);
        LocalBroadcastManager.getInstance(context).sendBroadcast(intent);
    }
}
