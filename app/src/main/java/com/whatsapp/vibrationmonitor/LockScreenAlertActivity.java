package com.whatsapp.vibrationmonitor;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class LockScreenAlertActivity extends AppCompatActivity {

    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_TEXT = "text";
    public static final String EXTRA_NOTIFICATION_ID = "notification_id";

    // Longer than Android's own ~500ms default long-press - a stray fabric/body
    // touch in a pocket is typically a brief, uneven contact, not a full second
    // of steady pressure, so this margin is deliberate, not arbitrary.
    private static final long ACKNOWLEDGE_HOLD_MILLIS = 900;

    private final Handler holdHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingAcknowledge;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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
        ((TextView) findViewById(R.id.lockAlertTitle)).setText(getIntent().getStringExtra(EXTRA_TITLE));
        ((TextView) findViewById(R.id.lockAlertText)).setText(getIntent().getStringExtra(EXTRA_TEXT));
        bindRunDowntimeStatus();

        final int notificationId = getIntent().getIntExtra(EXTRA_NOTIFICATION_ID, VibrationController.ALERT_NOTIFICATION_ID);
        final Button ackButton = findViewById(R.id.lockAlertAcknowledgeButton);
        final String restLabel = ackButton.getText().toString();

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
                    ackButton.setText(restLabel);
                    return true;
                default:
                    return false;
            }
        });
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
