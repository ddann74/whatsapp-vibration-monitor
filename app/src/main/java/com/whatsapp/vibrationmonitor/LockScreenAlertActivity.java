package com.whatsapp.vibrationmonitor;

import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LockScreenAlertActivity extends AppCompatActivity {

    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_TEXT = "text";
    public static final String EXTRA_NOTIFICATION_ID = "notification_id";
    public static final String EXTRA_MESSAGES = "messages";
    public static final String EXTRA_REPLY_PENDING_INTENT = "reply_pending_intent";
    public static final String EXTRA_REPLY_REMOTE_INPUTS = "reply_remote_inputs";

    // Longer than Android's own ~500ms default long-press - a stray fabric/body
    // touch in a pocket is typically a brief, uneven contact, not a full second
    // of steady pressure, so this margin is deliberate, not arbitrary.
    private static final long ACKNOWLEDGE_HOLD_MILLIS = 900;

    private final Handler holdHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingAcknowledge;
    private Runnable pendingReply;
    private final SimpleDateFormat messageTimeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());

    // Requirement change (2026-08-30, docs/lock_screen_hold_reveal/PRD.md):
    // hold-anywhere-on-screen gesture that reveals lockAlertButtonRow (see
    // dispatchTouchEvent below). Tracked as raw down-point + elapsed time
    // rather than a per-view OnTouchListener, since the whole point is
    // "anywhere on screen" including the scrollable thread area above the
    // buttons - a per-view listener on one control couldn't cover that, and
    // dispatchTouchEvent lets this OBSERVE every touch before it's delivered
    // to whatever view actually handles it (a ScrollView's own drag-to-pause,
    // or a button's own hold-to-confirm once revealed) without ever
    // consuming the event itself, so nothing underneath is affected.
    private Runnable pendingReveal;
    private float revealDownX;
    private float revealDownY;
    // Set in onCreate(), not as a field initializer - ViewConfiguration.get()
    // needs this Activity's Resources, which aren't attached yet at
    // construction time.
    private int touchSlopPx;
    // Cached after setContentView() rather than re-resolved via findViewById
    // on every touch event - dispatchTouchEvent below fires for every
    // ACTION_MOVE during a drag, so that would mean a tree walk per pixel of
    // finger movement for no reason.
    private View buttonRow;

    // Auto-scroll for the message area (single text or full thread) - a locked
    // phone on a factory floor isn't always free to swipe by hand, so long content
    // scrolls itself: down at a steady pace, a longer dwell at the bottom (the
    // newest content), back to the top, a short dwell there, then repeat for as
    // long as this alert is on screen. Untested on a real device (no emulator/SDK
    // available to build this against) - the pace below is a reasonable-looking
    // guess, not something actually watched scrolling on a phone.
    private final Handler autoScrollHandler = new Handler(Looper.getMainLooper());
    private Runnable autoScrollRunnable;
    private static final long AUTO_SCROLL_STEP_MILLIS = 40;
    private static final int AUTO_SCROLL_STEP_PIXELS = 2;
    private static final long AUTO_SCROLL_TOP_PAUSE_MILLIS = 1500;
    private static final long AUTO_SCROLL_BOTTOM_PAUSE_MILLIS = 4000;
    private static final long AUTO_SCROLL_TOUCH_PAUSE_MILLIS = 3000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        touchSlopPx = ViewConfiguration.get(this).getScaledTouchSlop();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                            | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemBars();

        setContentView(R.layout.activity_lock_screen_alert);
        buttonRow = findViewById(R.id.lockAlertButtonRow);
        bindContent();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        bindContent();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        // The legacy immersive flags (pre-API 30) get cleared by the system on
        // focus changes - e.g. after a swipe-down peek at the notification shade
        // and back - so they need reapplying each time focus returns, or the
        // status bar would stay revealed instead of going back to hidden.
        if (hasFocus) hideSystemBars();
    }

    /** Requirement change (2026-08-30, docs/lock_screen_hold_reveal/PRD.md):
      * a sustained hold anywhere on the alert screen reveals
      * lockAlertButtonRow (Acknowledge + Reply, both hidden until this
      * fires). This overrides dispatchTouchEvent rather than attaching an
      * OnTouchListener to any one view, specifically so it observes every
      * touch delivered to this Activity - including ones landing on the
      * scrollable message thread above the buttons - before that view gets
      * to handle it. Every path through this method ends by returning
      * super.dispatchTouchEvent(ev), so the event is NEVER consumed here -
      * whatever's underneath (a ScrollView's own drag-to-pause, or a
      * button's own hold-to-confirm once revealed) still receives it and
      * behaves exactly as if this override didn't exist. Once the row is
      * already revealed, this is a no-op pass-through immediately - no
      * re-hide, per explicit driver request, so there's nothing left to
      * arm for the rest of this alert's lifetime. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (buttonRow == null || buttonRow.getVisibility() == View.VISIBLE) {
            return super.dispatchTouchEvent(ev);
        }
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                revealDownX = ev.getRawX();
                revealDownY = ev.getRawY();
                pendingReveal = () -> buttonRow.setVisibility(View.VISIBLE);
                holdHandler.postDelayed(pendingReveal, ACKNOWLEDGE_HOLD_MILLIS);
                break;
            case MotionEvent.ACTION_MOVE:
                // A real drag (e.g. starting to scroll the thread) isn't a
                // hold - cancel rather than let an in-progress scroll
                // gesture also silently reveal the buttons underneath it.
                float dx = ev.getRawX() - revealDownX;
                float dy = ev.getRawY() - revealDownY;
                if (Math.hypot(dx, dy) > touchSlopPx) {
                    cancelPendingReveal();
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                cancelPendingReveal();
                break;
            default:
                break;
        }
        return super.dispatchTouchEvent(ev);
    }

    private void cancelPendingReveal() {
        if (pendingReveal != null) {
            holdHandler.removeCallbacks(pendingReveal);
            pendingReveal = null;
        }
    }

    /** Hides the status bar so this alert is the only thing on screen - no peek
      * of other apps' notification icons up top. It's still just a swipe away:
      * pulling down from the top edge reveals the system bars (and the full
      * notification shade behind this activity) exactly like normal, it's only
      * hidden by default rather than gone.
      *
      * Deliberately uses the single, universally-available API 14+
      * setSystemUiVisibility/SYSTEM_UI_FLAG_* path on every Android version,
      * not just pre-R as a fallback - two different real build attempts, on
      * two completely unrelated API-30+ symbols (the raw platform
      * Window.setDecorFitsSystemWindow, then AndroidX's own
      * WindowCompat.setDecorFitsSystemWindow), both failed with "cannot find
      * symbol" against a build declaring compileSdk 34 that should have
      * covered either one. That points at something about that specific
      * build environment (a stale dependency cache, or the Android 14
      * platform not actually being installed under SDK Manager despite
      * being declared) rather than either API call being wrong - avoiding
      * every API-30+ symbol here entirely sidesteps the whole class of
      * failure regardless of which it actually was. Functionally, this is
      * the same deprecated-but-still-working immersive-sticky behavior on
      * every version, including the newest ones - it's marked deprecated
      * as of API 30, not removed. */
    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelPendingAcknowledge();
        cancelPendingReply();
        cancelPendingReveal();
        cancelAutoScroll();
        Chronometer runChronometer = findViewById(R.id.lockAlertRunChronometer);
        if (runChronometer != null) runChronometer.stop();
        Chronometer downtimeChronometer = findViewById(R.id.lockAlertDowntimeChronometer);
        if (downtimeChronometer != null) downtimeChronometer.stop();
    }

    private void bindContent() {
        // A second alert can arrive (onNewIntent) while a hold from the first
        // one is still in flight - drop it rather than let a stale callback
        // fire against whatever's bound by the time it would have completed.
        cancelPendingAcknowledge();
        cancelPendingReply();
        cancelPendingReveal();
        // Re-hide for the new alert - a hold from a PREVIOUS alert on this
        // same reused Activity instance must not leave the row already
        // revealed for one the driver hasn't actually held for yet.
        buttonRow.setVisibility(View.GONE);
        ((TextView) findViewById(R.id.lockAlertTitle)).setText(getIntent().getStringExtra(EXTRA_TITLE));
        bindMessageThread();
        bindRunDowntimeStatus();

        final int notificationId = getIntent().getIntExtra(EXTRA_NOTIFICATION_ID, VibrationController.ALERT_NOTIFICATION_ID);
        final Button ackButton = findViewById(R.id.lockAlertAcknowledgeButton);
        final String ackRestLabel = ackButton.getText().toString();

        // A plain tap isn't enough here on purpose - while the phone is locked
        // this button is effectively the entire touch target, exactly what a
        // pocket press lands on, and tapping it silently kills the alert with
        // no way to tell it happened. Requiring a sustained hold makes that
        // essentially impossible by accident while barely slowing down a
        // deliberate dismiss.
        ackButton.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    ackButton.setText("Keep holding...");
                    pendingAcknowledge = () -> {
                        if (notificationId == VibrationController.ALERT_NOTIFICATION_ID) {
                            VibrationController.acknowledgeAlert(this);
                        } else {
                            VibrationController.acknowledgeAlarmNotification(this, notificationId);
                        }
                        finish();
                    };
                    holdHandler.postDelayed(pendingAcknowledge, ACKNOWLEDGE_HOLD_MILLIS);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    cancelPendingAcknowledge();
                    ackButton.setText(ackRestLabel);
                    return true;
                default:
                    return false;
            }
        });

        bindReplyButton(notificationId);
    }

    /** Shows the full recent-message thread (sender, time, text, any photo) in place
      * of the single lockAlertTextScroll view when the triggering notification
      * carried a MessagingStyle history - see
      * WhatsAppNotificationListener.extractThreadMessages. Falls back to the
      * single-message view (unchanged content, now also auto-scrolling - see
      * setupAutoScroll) for alarm/reminder alerts and any plain message
      * notification that had no thread to read. */
    private void bindMessageThread() {
        List<ThreadMessage> messages = getIntent().getParcelableArrayListExtra(EXTRA_MESSAGES);
        ScrollView textScroll = findViewById(R.id.lockAlertTextScroll);
        TextView fallbackText = findViewById(R.id.lockAlertText);
        ScrollView messageScroll = findViewById(R.id.lockAlertMessageScroll);
        LinearLayout messageList = findViewById(R.id.lockAlertMessageList);

        cancelAutoScroll();

        if (messages == null || messages.isEmpty()) {
            textScroll.setVisibility(View.VISIBLE);
            fallbackText.setText(getIntent().getStringExtra(EXTRA_TEXT));
            messageScroll.setVisibility(View.GONE);
            setupAutoScroll(textScroll, fallbackText);
            return;
        }

        textScroll.setVisibility(View.GONE);
        messageScroll.setVisibility(View.VISIBLE);
        messageList.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(this);
        for (ThreadMessage message : messages) {
            View row = inflater.inflate(R.layout.item_lock_alert_message, messageList, false);
            ((TextView) row.findViewById(R.id.msgItemSender)).setText(message.sender);
            ((TextView) row.findViewById(R.id.msgItemTime)).setText(
                    messageTimeFormat.format(new Date(message.timestampMillis)));
            ((TextView) row.findViewById(R.id.msgItemText)).setText(message.text);

            ImageView photo = row.findViewById(R.id.msgItemPhoto);
            if (message.localPhotoPath != null) {
                Bitmap bitmap = decodeBitmapSafely(message.localPhotoPath);
                if (bitmap != null) {
                    photo.setImageBitmap(bitmap);
                    photo.setVisibility(View.VISIBLE);
                }
            }
            messageList.addView(row);
        }

        setupAutoScroll(messageScroll, messageList);
    }

    // Caps the in-memory size of any one thumbnail - a full-resolution WhatsApp
    // photo can be several thousand pixels wide. Requirement change
    // (2026-08-30, docs/full_size_photos/PRD.md): previously capped at 720px
    // specifically because the ImageView was a fixed 92dp-tall centerCrop
    // thumbnail -- now that it's wrap_content/fitCenter (see
    // item_lock_alert_message.xml), showing the photo genuinely full-size is
    // the point. Raised well above WhatsApp's own typical compression
    // ceiling (its sent photos are rarely much past ~1600px on the long
    // edge) so a real WhatsApp photo is, in practice, essentially never
    // downscaled by this cap -- it still exists, and still matters, only to
    // bound decode memory against a genuinely pathological or corrupt
    // source file, the same crash-safety role it always had (see
    // decodeBitmapSafely's try/catch below, unchanged).
    private static final int MAX_PHOTO_DECODE_DIMENSION_PX = 2000;

    /** Decodes one message's photo with bounded memory use, and never lets a bad or
      * unusually large file take the rest of the thread down with it. Previously a
      * plain BitmapFactory.decodeFile() here, uncaught: one photo throwing
      * OutOfMemoryError mid-loop crashed bindMessageThread() entirely, silently
      * dropping every message still left to add after it - a real, direct way for
      * the lock screen to show less than the full thread despite the data itself
      * being intact. Returns null (never throws) on any failure, same contract as
      * before - the caller already treats null as "no photo for this message". */
    private Bitmap decodeBitmapSafely(String path) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            int inSampleSize = 1;
            while (bounds.outWidth / inSampleSize > MAX_PHOTO_DECODE_DIMENSION_PX
                    || bounds.outHeight / inSampleSize > MAX_PHOTO_DECODE_DIMENSION_PX) {
                inSampleSize *= 2;
            }

            BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
            decodeOptions.inSampleSize = inSampleSize;
            return BitmapFactory.decodeFile(path, decodeOptions);
        } catch (OutOfMemoryError | RuntimeException e) {
            return null;
        }
    }

    /** Starts the auto-scroll loop for one of the two message containers (the
      * single-text ScrollView or the full-thread ScrollView - only one is ever
      * visible at a time). Cancels whatever loop was running first, since
      * onNewIntent can rebind this activity to a second alert while a loop from
      * the first is still going. Does nothing if the content already fits on
      * screen - there's nothing to scroll in that case. A touch on the scroll area
      * pauses the loop rather than fighting the user's own drag, and resumes it a
      * few seconds after they let go (see the OnTouchListener below); returning
      * false from it lets ScrollView's own touch handling still run, so manual
      * scrolling during that pause works normally. */
    private void setupAutoScroll(ScrollView scrollView, View content) {
        cancelAutoScroll();
        scrollView.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    cancelAutoScroll();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    autoScrollRunnable = () -> runAutoScrollStep(scrollView, content);
                    autoScrollHandler.postDelayed(autoScrollRunnable, AUTO_SCROLL_TOUCH_PAUSE_MILLIS);
                    break;
                default:
                    break;
            }
            return false;
        });
        // Deferred to .post() because content.getHeight() is still 0 until this
        // layout pass actually runs - same reason the old jump-to-bottom used it.
        scrollView.post(() -> {
            scrollView.scrollTo(0, 0);
            autoScrollRunnable = () -> runAutoScrollStep(scrollView, content);
            autoScrollHandler.postDelayed(autoScrollRunnable, AUTO_SCROLL_TOP_PAUSE_MILLIS);
        });
    }

    /** One tick of the auto-scroll loop: nudge down a few pixels, or - once at the
      * bottom - pause on the newest content, jump back to the top, pause briefly,
      * then start scrolling down again. Re-reads content.getHeight() each call
      * rather than caching it, since a photo can finish decoding and grow the
      * thread's height after the loop already started. */
    private void runAutoScrollStep(ScrollView scrollView, View content) {
        int maxScroll = content.getHeight() - scrollView.getHeight();
        if (maxScroll <= 0) return; // fits on screen - nothing to scroll

        if (scrollView.getScrollY() >= maxScroll) {
            autoScrollRunnable = () -> {
                scrollView.scrollTo(0, 0);
                autoScrollRunnable = () -> runAutoScrollStep(scrollView, content);
                autoScrollHandler.postDelayed(autoScrollRunnable, AUTO_SCROLL_TOP_PAUSE_MILLIS);
            };
            autoScrollHandler.postDelayed(autoScrollRunnable, AUTO_SCROLL_BOTTOM_PAUSE_MILLIS);
            return;
        }

        scrollView.scrollBy(0, AUTO_SCROLL_STEP_PIXELS);
        autoScrollRunnable = () -> runAutoScrollStep(scrollView, content);
        autoScrollHandler.postDelayed(autoScrollRunnable, AUTO_SCROLL_STEP_MILLIS);
    }

    private void cancelAutoScroll() {
        if (autoScrollRunnable != null) {
            autoScrollHandler.removeCallbacks(autoScrollRunnable);
            autoScrollRunnable = null;
        }
    }

    /** Wires the second lock screen button, Hold to Reply, only when the source
      * notification actually carried a Reply action (see EXTRA_REPLY_PENDING_INTENT/
      * EXTRA_REPLY_REMOTE_INPUTS) - otherwise there's nothing to send to and the
      * button stays hidden (its XML default). Uses the same hold-then-fire pattern
      * as Acknowledge, for the same reason: this button sits where a pocket press
      * would land on the locked screen. On a successful hold this fires WhatsApp's
      * own reply action with the configured preset text - the same action Android's
      * built-in notification quick-reply would fire - then acknowledges the alert
      * the same as tapping Acknowledge, since the message has now been answered. */
    private void bindReplyButton(int notificationId) {
        Button replyButton = findViewById(R.id.lockAlertReplyButton);
        PendingIntent replyPendingIntent = getIntent().getParcelableExtra(EXTRA_REPLY_PENDING_INTENT);
        Parcelable[] rawRemoteInputs = getIntent().getParcelableArrayExtra(EXTRA_REPLY_REMOTE_INPUTS);

        if (replyPendingIntent == null || rawRemoteInputs == null || rawRemoteInputs.length == 0) {
            replyButton.setVisibility(View.GONE);
            return;
        }

        final RemoteInput[] remoteInputs = new RemoteInput[rawRemoteInputs.length];
        for (int i = 0; i < rawRemoteInputs.length; i++) {
            remoteInputs[i] = (RemoteInput) rawRemoteInputs[i];
        }

        replyButton.setVisibility(View.VISIBLE);
        final String replyRestLabel = replyButton.getText().toString();

        replyButton.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    replyButton.setText("Keep holding...");
                    pendingReply = () -> {
                        sendQuickReply(replyPendingIntent, remoteInputs);
                        if (notificationId == VibrationController.ALERT_NOTIFICATION_ID) {
                            VibrationController.acknowledgeAlert(this);
                        } else {
                            VibrationController.acknowledgeAlarmNotification(this, notificationId);
                        }
                        finish();
                    };
                    holdHandler.postDelayed(pendingReply, ACKNOWLEDGE_HOLD_MILLIS);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    cancelPendingReply();
                    replyButton.setText(replyRestLabel);
                    return true;
                default:
                    return false;
            }
        });
    }

    private void sendQuickReply(PendingIntent replyPendingIntent, RemoteInput[] remoteInputs) {
        String presetText = VibrationController.getQuickReplyPresetText(this);
        Intent resultIntent = new Intent();
        Bundle resultsBundle = new Bundle();
        for (RemoteInput remoteInput : remoteInputs) {
            resultsBundle.putCharSequence(remoteInput.getResultKey(), presetText);
        }
        RemoteInput.addResultsToIntent(remoteInputs, resultIntent, resultsBundle);
        try {
            replyPendingIntent.send(this, 0, resultIntent);
        } catch (PendingIntent.CanceledException e) {
            // The source notification (and its reply action) is gone by the time the
            // hold completed - nothing to send to any more; the Acknowledge that
            // follows this call still clears the alert either way.
        }
    }

    private void cancelPendingReply() {
        if (pendingReply != null) {
            holdHandler.removeCallbacks(pendingReply);
            pendingReply = null;
        }
    }

    private void cancelPendingAcknowledge() {
        if (pendingAcknowledge != null) {
            holdHandler.removeCallbacks(pendingAcknowledge);
            pendingAcknowledge = null;
        }
    }

    /** Shows whichever of Run / Downtime is currently active alongside the
      * alert that fired, so nothing about shop-floor state is hidden behind
      * this screen - the same green/red and the same live chronometer as the
      * lock screen's own ongoing status notifications. Reads the same
      * SharedPreferences MainActivity itself writes to, so this always
      * reflects the true current state rather than a stale copy. */
    private void bindRunDowntimeStatus() {
        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);

        View runRow = findViewById(R.id.lockAlertRunRow);
        if (prefs.getBoolean(MainActivity.PREF_RUN_ACTIVE, false)) {
            String product = prefs.getString(MainActivity.PREF_RUN_PRODUCT, "");
            long start = prefs.getLong(MainActivity.PREF_RUN_START_MILLIS, System.currentTimeMillis());
            boolean pausedForDowntime = prefs.getBoolean(MainActivity.PREF_DOWNTIME_ACTIVE, false);
            long productionElapsed = VibrationController.currentRunProductionElapsedMillis(this, start);
            long virtualStart = System.currentTimeMillis() - productionElapsed;

            ((TextView) findViewById(R.id.lockAlertRunLabel)).setText(
                    "Run: " + product + " - started " + VibrationController.formatHourMinute(start)
                            + (pausedForDowntime ? " - paused for downtime" : ""));
            Chronometer runChronometer = findViewById(R.id.lockAlertRunChronometer);
            runChronometer.setBase(VibrationController.chronometerBase(virtualStart));
            if (pausedForDowntime) {
                runChronometer.stop();
            } else {
                runChronometer.start();
            }
            runRow.setVisibility(View.VISIBLE);
        } else {
            ((Chronometer) findViewById(R.id.lockAlertRunChronometer)).stop();
            runRow.setVisibility(View.GONE);
        }

        View downtimeRow = findViewById(R.id.lockAlertDowntimeRow);
        if (prefs.getBoolean(MainActivity.PREF_DOWNTIME_ACTIVE, false)) {
            String category = prefs.getString(MainActivity.PREF_DOWNTIME_CATEGORY, "");
            long start = prefs.getLong(MainActivity.PREF_DOWNTIME_START_MILLIS, System.currentTimeMillis());
            ((TextView) findViewById(R.id.lockAlertDowntimeLabel)).setText(
                    "Downtime: " + category + " - started " + VibrationController.formatHourMinute(start));
            Chronometer downtimeChronometer = findViewById(R.id.lockAlertDowntimeChronometer);
            downtimeChronometer.setBase(VibrationController.chronometerBase(start));
            downtimeChronometer.start();
            downtimeRow.setVisibility(View.VISIBLE);
        } else {
            ((Chronometer) findViewById(R.id.lockAlertDowntimeChronometer)).stop();
            downtimeRow.setVisibility(View.GONE);
        }
    }
}
