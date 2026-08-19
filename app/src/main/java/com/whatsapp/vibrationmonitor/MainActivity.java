package com.whatsapp.vibrationmonitor;

import android.Manifest;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "vibration_monitor_prefs";
    public static final String PREF_MONITORING_ENABLED = "monitoring_enabled";
    public static final String PREF_TARGET_GROUP = "target_group_name";
    public static final String PREF_TARGET_CONTACTS = "target_contacts";
    public static final String PREF_EXCLUDED_CONTACTS = "excluded_contacts";
    public static final String PREF_VIBRATION_PATTERN = "vibration_pattern";
    public static final String PREF_KNOWN_SENDERS = "known_senders";
    public static final String PREF_TEMPLATE_COUNT = "message_template_count";
    public static final String PREF_TEMPLATE_PREFIX = "message_template_";
    public static final String EXTRA_QUICK_REPLY_SENDER = "quick_reply_sender";
    public static final String PREF_ALARM_VIBRATION_PATTERN = "alarm_vibration_pattern";
    public static final String PREF_QUICK_REPLY_PRESET_TEXT = "quick_reply_preset_text";

    public static final String PREF_RUN_ACTIVE = "run_active";
    public static final String PREF_RUN_PRODUCT = "run_product";
    public static final String PREF_RUN_START_MILLIS = "run_start_millis";
    public static final String PREF_RUN_LOG_COUNT = "run_log_count";
    public static final String PREF_RUN_LOG_PREFIX = "run_log_";

    public static final String PREF_DOWNTIME_ACTIVE = "downtime_active";
    public static final String PREF_DOWNTIME_CATEGORY = "downtime_category";
    public static final String PREF_DOWNTIME_START_MILLIS = "downtime_start_millis";
    public static final String PREF_DOWNTIME_CATEGORIES = "downtime_categories";
    public static final String PREF_DOWNTIME_LOG_COUNT = "downtime_log_count";
    public static final String PREF_DOWNTIME_LOG_PREFIX = "downtime_log_";

    public static final String PREF_REPORT_RECIPIENTS = "report_recipients";

    private static final int REQUEST_PICK_TARGET_CONTACT = 201;
    private static final int REQUEST_PICK_EXCLUDED_CONTACT = 202;
    private static final int REQUEST_PICK_RECIPIENT_PHONE = 203;

    private TextView statusText;
    private TextView logText;
    private Button startButton;
    private Button stopButton;
    private Button acknowledgeButton;
    private Button clearLogButton;
    private Button shareLogButton;
    private Button notificationAccessButton;
    private Button batteryOptimizationButton;
    private Button saveSettingsButton;
    private Button pickTargetContactButton;
    private Button recentTargetSendersButton;
    private Button pickExcludedContactButton;
    private Button recentExcludedSendersButton;
    private Button pickRecipientButton;
    private Button sendMessageButton;
    private Button saveTemplateButton;
    private Button useTemplateButton;
    private Button manageTemplatesButton;
    private EditText targetGroupInput;
    private Spinner targetContactsSpinner;
    private Spinner excludedContactsSpinner;
    private boolean suppressTargetSpinnerCallback = false;
    private boolean suppressExcludedSpinnerCallback = false;
    private EditText vibrationPatternInput;
    private EditText alarmVibrationPatternInput;
    private EditText quickReplyPresetInput;
    private EditText messageComposeInput;
    private TextView recipientText;
    private ScrollView scrollView;

    private ScrollView panelMonitor;
    private ScrollView panelSetup;
    private ScrollView panelRun;
    private ScrollView panelDowntime;
    private ScrollView panelLog;
    private TextView navMonitorButton;
    private TextView navSetupButton;
    private TextView navRunButton;
    private TextView navDowntimeButton;
    private TextView navMessageButton;
    private TextView navLogButton;
    private TextView monitorMessagingSummaryText;
    private TextView monitorProductionSummaryText;

    private TextView runStatusText;
    private EditText runProductInput;
    private EditText runTargetQtyInput;
    private EditText runEstimatedHoursInput;
    private EditText runFinalQtyInput;
    private Button startRunButton;
    private Button stopRunButton;
    private TextView runHistoryText;
    private TextView actualRunTimeText;

    private TextView downtimeStatusText;
    private Spinner downtimeCategoriesSpinner;
    private boolean suppressCategorySpinnerCallback = false;
    private EditText downtimeCategoryAddInput;
    private Button addDowntimeCategoryButton;
    private Button startDowntimeButton;
    private Button stopDowntimeButton;
    private TextView downtimeHistoryText;

    private Button chooseReportRecipientsButton;
    private TextView reportRecipientsText;
    private EditText reportCommentsInput;
    private Button sendRunReportButton;
    private Button sendPastRunReportButton;
    private Button sendDailyReportButton;
    private Button continueSendingReportButton;
    private TextView reportQueueStatusText;
    private List<String> logs = new ArrayList<>();
    private SharedPreferences prefs;
    private String recipientName = "";
    private String recipientPhone = "";
    private List<String> pendingReportQueue = new ArrayList<>();
    private String pendingReportText = "";

    /** Ticks refreshRunUI/refreshDowntimeUI every second while the app is in the
      * foreground, so the elapsed-time readouts (HH:MM:SS) move like a live timer
      * instead of only updating on the next button tap. Only runs between
      * onResume/onPause - the underlying start/active-flag data in SharedPreferences
      * is what actually matters and survives regardless, this is purely a visual
      * refresh. */
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerTick = new Runnable() {
        @Override
        public void run() {
            refreshRunUI();
            refreshDowntimeUI();
            refreshMonitorSummary();
            timerHandler.postDelayed(this, 1000);
        }
    };

    private final BroadcastReceiver logReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String message = intent.getStringExtra(VibrationController.EXTRA_LOG_MESSAGE);
            String level = intent.getStringExtra(VibrationController.EXTRA_LOG_LEVEL);
            boolean alerting = intent.getBooleanExtra(VibrationController.EXTRA_IS_ALERTING, false);
            if (message != null) addLog(message, level != null ? level : "INFO");
            updateStatus(alerting ? "ALERT ACTIVE - tap Acknowledge" : "Listening");
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        logText = findViewById(R.id.logText);
        startButton = findViewById(R.id.startButton);
        stopButton = findViewById(R.id.stopButton);
        acknowledgeButton = findViewById(R.id.acknowledgeButton);
        clearLogButton = findViewById(R.id.clearLogButton);
        shareLogButton = findViewById(R.id.shareLogButton);
        notificationAccessButton = findViewById(R.id.notificationAccessButton);
        batteryOptimizationButton = findViewById(R.id.batteryOptimizationButton);
        saveSettingsButton = findViewById(R.id.saveSettingsButton);
        pickTargetContactButton = findViewById(R.id.pickTargetContactButton);
        recentTargetSendersButton = findViewById(R.id.recentTargetSendersButton);
        pickExcludedContactButton = findViewById(R.id.pickExcludedContactButton);
        recentExcludedSendersButton = findViewById(R.id.recentExcludedSendersButton);
        pickRecipientButton = findViewById(R.id.pickRecipientButton);
        sendMessageButton = findViewById(R.id.sendMessageButton);
        saveTemplateButton = findViewById(R.id.saveTemplateButton);
        useTemplateButton = findViewById(R.id.useTemplateButton);
        manageTemplatesButton = findViewById(R.id.manageTemplatesButton);
        targetGroupInput = findViewById(R.id.targetGroupInput);
        targetContactsSpinner = findViewById(R.id.targetContactsSpinner);
        excludedContactsSpinner = findViewById(R.id.excludedContactsSpinner);
        vibrationPatternInput = findViewById(R.id.vibrationPatternInput);
        alarmVibrationPatternInput = findViewById(R.id.alarmVibrationPatternInput);
        quickReplyPresetInput = findViewById(R.id.quickReplyPresetInput);
        messageComposeInput = findViewById(R.id.messageComposeInput);
        recipientText = findViewById(R.id.recipientText);
        scrollView = findViewById(R.id.scrollView);

        panelMonitor = findViewById(R.id.panelMonitor);
        panelSetup = findViewById(R.id.panelSetup);
        panelRun = findViewById(R.id.panelRun);
        panelDowntime = findViewById(R.id.panelDowntime);
        panelLog = findViewById(R.id.panelLog);
        navMonitorButton = findViewById(R.id.navMonitorButton);
        navSetupButton = findViewById(R.id.navSetupButton);
        navRunButton = findViewById(R.id.navRunButton);
        navDowntimeButton = findViewById(R.id.navDowntimeButton);
        navMessageButton = findViewById(R.id.navMessageButton);
        navLogButton = findViewById(R.id.navLogButton);
        monitorMessagingSummaryText = findViewById(R.id.monitorMessagingSummaryText);
        monitorProductionSummaryText = findViewById(R.id.monitorProductionSummaryText);

        runStatusText = findViewById(R.id.runStatusText);
        runProductInput = findViewById(R.id.runProductInput);
        runTargetQtyInput = findViewById(R.id.runTargetQtyInput);
        runEstimatedHoursInput = findViewById(R.id.runEstimatedHoursInput);
        runFinalQtyInput = findViewById(R.id.runFinalQtyInput);
        startRunButton = findViewById(R.id.startRunButton);
        stopRunButton = findViewById(R.id.stopRunButton);
        runHistoryText = findViewById(R.id.runHistoryText);
        actualRunTimeText = findViewById(R.id.actualRunTimeText);

        downtimeStatusText = findViewById(R.id.downtimeStatusText);
        downtimeCategoriesSpinner = findViewById(R.id.downtimeCategoriesSpinner);
        downtimeCategoryAddInput = findViewById(R.id.downtimeCategoryAddInput);
        addDowntimeCategoryButton = findViewById(R.id.addDowntimeCategoryButton);
        startDowntimeButton = findViewById(R.id.startDowntimeButton);
        stopDowntimeButton = findViewById(R.id.stopDowntimeButton);
        downtimeHistoryText = findViewById(R.id.downtimeHistoryText);

        chooseReportRecipientsButton = findViewById(R.id.chooseReportRecipientsButton);
        reportRecipientsText = findViewById(R.id.reportRecipientsText);
        reportCommentsInput = findViewById(R.id.reportCommentsInput);
        sendRunReportButton = findViewById(R.id.sendRunReportButton);
        sendPastRunReportButton = findViewById(R.id.sendPastRunReportButton);
        sendDailyReportButton = findViewById(R.id.sendDailyReportButton);
        continueSendingReportButton = findViewById(R.id.continueSendingReportButton);
        reportQueueStatusText = findViewById(R.id.reportQueueStatusText);

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        targetGroupInput.setText(prefs.getString(PREF_TARGET_GROUP, ""));
        vibrationPatternInput.setText(prefs.getString(PREF_VIBRATION_PATTERN, VibrationController.DEFAULT_PATTERN_STRING));
        alarmVibrationPatternInput.setText(prefs.getString(PREF_ALARM_VIBRATION_PATTERN, VibrationController.DEFAULT_ALARM_PATTERN_STRING));
        quickReplyPresetInput.setText(VibrationController.getQuickReplyPresetText(this));

        requestPermissions();
        initializePython();
        setupListeners();
        addLog("App started", "INFO");
        refreshMonitoringButtons();
        updateNotificationAccessStatus();
        updateBatteryOptimizationStatus();
        refreshTargetContactsSpinner();
        refreshExcludedContactsSpinner();
        refreshDowntimeCategoriesSpinner();
        refreshRunUI();
        renderRunHistory();
        refreshDowntimeUI();
        renderDowntimeHistory();
        resyncStatusNotifications();
        renderReportRecipientsSummary();
        updateReportQueueUI();
        warnIfNoTargetGroup();
        switchTab("monitor");
        handleQuickReplyIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleQuickReplyIntent(intent);
    }

    /** Tapping the alert notification body lands here with the sender's name attached,
      * so a reply can be composed immediately instead of just opening to the home
      * screen. If that name was previously seen through one of the contact pickers
      * (target/excluded/recipient), its phone number is already cached and gets
      * filled in automatically; otherwise the name is shown but you still need to
      * tap Pick Recipient once to attach a number before Send will work. */
    private void handleQuickReplyIntent(Intent intent) {
        if (intent == null) return;
        String sender = intent.getStringExtra(EXTRA_QUICK_REPLY_SENDER);
        if (sender == null || sender.trim().isEmpty()) return;
        intent.removeExtra(EXTRA_QUICK_REPLY_SENDER);

        VibrationController.acknowledgeAlert(this);

        String knownNumber = VibrationController.getRememberedNumber(this, sender);
        recipientName = sender;
        if (knownNumber != null && !knownNumber.trim().isEmpty()) {
            recipientPhone = knownNumber;
            recipientText.setText("Recipient: " + sender);
            addLog("Quick reply: recipient set to " + sender, "INFO");
        } else {
            recipientPhone = "";
            recipientText.setText("Recipient: " + sender + " (tap Pick Recipient to attach a number)");
            addLog("Quick reply from " + sender + " - no saved number yet, tap Pick Recipient to send", "WARNING");
        }

        switchTab("message");
        messageComposeInput.requestFocus();
        scrollView.post(() -> scrollView.smoothScrollTo(0, messageComposeInput.getBottom()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        LocalBroadcastManager.getInstance(this).registerReceiver(
                logReceiver, new IntentFilter(VibrationController.ACTION_ALERT_EVENT));
        updateNotificationAccessStatus();
        updateBatteryOptimizationStatus();
        timerHandler.post(timerTick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(logReceiver);
        timerHandler.removeCallbacks(timerTick);
    }

    private void requestPermissions() {
        List<String> perms = new ArrayList<>();
        perms.add(Manifest.permission.VIBRATE);
        if (Build.VERSION.SDK_INT >= 33) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        List<String> toRequest = new ArrayList<>();
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                toRequest.add(p);
            }
        }
        if (!toRequest.isEmpty()) {
            ActivityCompat.requestPermissions(this, toRequest.toArray(new String[0]), 100);
        }
    }

    private void initializePython() {
        try {
            if (!Python.isStarted()) {
                Python.start(new AndroidPlatform(this));
            }
            addLog("Python initialized", "INFO");
        } catch (Exception e) {
            addLog("Python init error: " + e.getMessage(), "ERROR");
        }
    }

    private void setupListeners() {
        startButton.setOnClickListener(v -> setMonitoringEnabled(true));
        stopButton.setOnClickListener(v -> setMonitoringEnabled(false));
        acknowledgeButton.setOnClickListener(v -> VibrationController.acknowledgeAlert(this));
        clearLogButton.setOnClickListener(v -> clearLogs());
        shareLogButton.setOnClickListener(v -> shareLogs());
        notificationAccessButton.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        batteryOptimizationButton.setOnClickListener(v -> {
            android.os.PowerManager powerManager =
                    (android.os.PowerManager) getSystemService(POWER_SERVICE);
            if (powerManager != null && powerManager.isIgnoringBatteryOptimizations(getPackageName())) {
                addLog("Already exempt from battery optimization.", "INFO");
                return;
            }
            // Directly to THIS app's own exemption prompt (not the general battery
            // settings screen) - one tap, one system confirm dialog, done.
            Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        });
        saveSettingsButton.setOnClickListener(v -> saveSettings());
        pickTargetContactButton.setOnClickListener(v -> launchContactPicker(REQUEST_PICK_TARGET_CONTACT));
        pickExcludedContactButton.setOnClickListener(v -> launchContactPicker(REQUEST_PICK_EXCLUDED_CONTACT));
        recentTargetSendersButton.setOnClickListener(v ->
                showRecentSendersPicker(PREF_TARGET_CONTACTS, PREF_EXCLUDED_CONTACTS,
                        "Individual Contacts", "Excluded Contacts", this::refreshTargetContactsSpinner));
        recentExcludedSendersButton.setOnClickListener(v ->
                showRecentSendersPicker(PREF_EXCLUDED_CONTACTS, PREF_TARGET_CONTACTS,
                        "Excluded Contacts", "Individual Contacts", this::refreshExcludedContactsSpinner));
        pickRecipientButton.setOnClickListener(v -> launchRecipientPicker());
        sendMessageButton.setOnClickListener(v -> sendComposedMessage());
        saveTemplateButton.setOnClickListener(v -> saveCurrentAsTemplate());
        useTemplateButton.setOnClickListener(v -> showUseTemplateDialog());
        manageTemplatesButton.setOnClickListener(v -> showManageTemplatesDialog());
        startRunButton.setOnClickListener(v -> startRun());
        stopRunButton.setOnClickListener(v -> stopRun());
        addDowntimeCategoryButton.setOnClickListener(v -> addDowntimeCategory());
        startDowntimeButton.setOnClickListener(v -> showStartDowntimeDialog());
        stopDowntimeButton.setOnClickListener(v -> stopDowntime());
        chooseReportRecipientsButton.setOnClickListener(v -> showChooseReportRecipientsDialog());
        sendRunReportButton.setOnClickListener(v -> sendRunReport());
        sendPastRunReportButton.setOnClickListener(v -> showSendPastRunReportDialog());
        sendDailyReportButton.setOnClickListener(v -> sendDailyReport());
        continueSendingReportButton.setOnClickListener(v -> continueSendingQueue());
        navMonitorButton.setOnClickListener(v -> switchTab("monitor"));
        navSetupButton.setOnClickListener(v -> switchTab("setup"));
        navRunButton.setOnClickListener(v -> switchTab("run"));
        navDowntimeButton.setOnClickListener(v -> switchTab("downtime"));
        navMessageButton.setOnClickListener(v -> switchTab("message"));
        navLogButton.setOnClickListener(v -> switchTab("log"));

        targetContactsSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressTargetSpinnerCallback) return;
                confirmRemoveFromList(position, PREF_TARGET_CONTACTS, "Individual Contacts", MainActivity.this::refreshTargetContactsSpinner);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        excludedContactsSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressExcludedSpinnerCallback) return;
                confirmRemoveFromList(position, PREF_EXCLUDED_CONTACTS, "Excluded Contacts", MainActivity.this::refreshExcludedContactsSpinner);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        downtimeCategoriesSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressCategorySpinnerCallback) return;
                confirmRemoveFromList(position, PREF_DOWNTIME_CATEGORIES, "Downtime Categories", MainActivity.this::refreshDowntimeCategoriesSpinner);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    /** Shows exactly one of the six panels at a time and tints the matching nav
      * button green - the other five panels stay GONE (not INVISIBLE) so they take
      * no layout space and their scroll position is preserved for next time. */
    private void switchTab(String tab) {
        panelMonitor.setVisibility("monitor".equals(tab) ? View.VISIBLE : View.GONE);
        panelSetup.setVisibility("setup".equals(tab) ? View.VISIBLE : View.GONE);
        scrollView.setVisibility("message".equals(tab) ? View.VISIBLE : View.GONE);
        panelRun.setVisibility("run".equals(tab) ? View.VISIBLE : View.GONE);
        panelDowntime.setVisibility("downtime".equals(tab) ? View.VISIBLE : View.GONE);
        panelLog.setVisibility("log".equals(tab) ? View.VISIBLE : View.GONE);

        navMonitorButton.setTextColor(tabColor("monitor", tab));
        navSetupButton.setTextColor(tabColor("setup", tab));
        navRunButton.setTextColor(tabColor("run", tab));
        navDowntimeButton.setTextColor(tabColor("downtime", tab));
        navMessageButton.setTextColor(tabColor("message", tab));
        navLogButton.setTextColor(tabColor("log", tab));

        if ("monitor".equals(tab)) refreshMonitorSummary();
    }

    private int tabColor(String tabName, String currentTab) {
        return Color.parseColor(tabName.equals(currentTab) ? "#00c853" : "#777777");
    }

    /** Opens the system contact picker scoped to phone numbers specifically (rather
      * than the general contact picker used for target/excluded names), since sending
      * a message via WhatsApp's click-to-chat link requires a phone number, not just
      * a display name. */
    private void launchRecipientPicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
        startActivityForResult(intent, REQUEST_PICK_RECIPIENT_PHONE);
    }

    private void applyPickedRecipient(Uri phoneUri) {
        Cursor cursor = getContentResolver().query(phoneUri,
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER},
                null, null, null);
        if (cursor == null) {
            addLog("Could not read the selected contact's number", "WARNING");
            return;
        }
        try {
            if (!cursor.moveToFirst()) return;
            String name = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
            String number = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER));
            if (number == null || number.trim().isEmpty()) {
                addLog("Selected contact has no phone number on file", "WARNING");
                return;
            }
            recipientName = name != null ? name : "";
            recipientPhone = number;
            String label = recipientName.isEmpty() ? recipientPhone : recipientName;
            recipientText.setText("Recipient: " + label);
            addLog("Recipient set to " + label, "INFO");
            if (!recipientName.isEmpty()) {
                VibrationController.rememberContactNumber(this, recipientName, recipientPhone);
            }
        } finally {
            cursor.close();
        }
    }

    /** Opens WhatsApp to a chat with the picked recipient, with the composed message
      * pre-filled, using WhatsApp's own "Click to Chat" link (wa.me). This does NOT
      * send automatically - WhatsApp still requires you to tap Send yourself, same as
      * if you'd typed the message there directly. */
    private void sendComposedMessage() {
        String message = messageComposeInput.getText().toString().trim();
        if (message.isEmpty()) {
            addLog("Type a message before sending", "WARNING");
            return;
        }
        if (recipientPhone.trim().isEmpty()) {
            addLog("Pick a recipient before sending", "WARNING");
            return;
        }
        String digits = recipientPhone.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            addLog("Selected recipient has no usable phone number", "ERROR");
            return;
        }
        Uri uri = Uri.parse("https://wa.me/" + digits + "?text=" + Uri.encode(message));
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
            String label = recipientName.isEmpty() ? digits : recipientName;
            addLog("Opened WhatsApp to message " + label + " - tap Send inside WhatsApp to deliver it", "INFO");
        } catch (Exception e) {
            addLog("Could not open WhatsApp: " + e.getMessage(), "ERROR");
        }
    }

    private void saveCurrentAsTemplate() {
        String message = messageComposeInput.getText().toString().trim();
        if (message.isEmpty()) {
            addLog("Nothing to save - the message box is empty", "WARNING");
            return;
        }
        VibrationController.addMessageTemplate(this, message);
        addLog("Saved message as a template for future use", "INFO");
    }

    /** Lets you load a saved message back into the compose box (not send it directly),
      * so you can still review or tweak it before it goes anywhere. */
    private void showUseTemplateDialog() {
        List<String> templates = VibrationController.getMessageTemplates(this);
        if (templates.isEmpty()) {
            addLog("No saved messages yet - type one and tap Save as Template", "WARNING");
            return;
        }
        String[] items = templates.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Use a saved message")
                .setItems(items, (dialog, which) -> {
                    messageComposeInput.setText(items[which]);
                    addLog("Loaded a saved message into the compose box", "INFO");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showManageTemplatesDialog() {
        List<String> templates = VibrationController.getMessageTemplates(this);
        if (templates.isEmpty()) {
            addLog("No saved messages to manage", "WARNING");
            return;
        }
        String[] items = templates.toArray(new String[0]);
        int[] selectedIndex = {-1};
        new AlertDialog.Builder(this)
                .setTitle("Delete a saved message")
                .setSingleChoiceItems(items, -1, (dialog, which) -> selectedIndex[0] = which)
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (selectedIndex[0] >= 0) {
                        VibrationController.removeMessageTemplate(this, items[selectedIndex[0]]);
                        addLog("Deleted a saved message", "INFO");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Launches the system contact picker. No READ_CONTACTS permission is needed for
      * this: Android grants temporary read access to whichever single contact the
      * user picks, via the URI it hands back in onActivityResult. */
    private void launchContactPicker(int requestCode) {
        Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI);
        startActivityForResult(intent, requestCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;

        if (requestCode == REQUEST_PICK_RECIPIENT_PHONE) {
            applyPickedRecipient(data.getData());
            return;
        }
        if (requestCode != REQUEST_PICK_TARGET_CONTACT && requestCode != REQUEST_PICK_EXCLUDED_CONTACT) return;

        String name = readContactDisplayName(data.getData());
        if (name == null || name.trim().isEmpty()) {
            addLog("Could not read a name for the selected contact", "WARNING");
            return;
        }
        if (requestCode == REQUEST_PICK_TARGET_CONTACT) {
            appendToContactList(PREF_TARGET_CONTACTS, PREF_EXCLUDED_CONTACTS,
                    "Individual Contacts", "Excluded Contacts", name.trim(), this::refreshTargetContactsSpinner);
        } else {
            appendToContactList(PREF_EXCLUDED_CONTACTS, PREF_TARGET_CONTACTS,
                    "Excluded Contacts", "Individual Contacts", name.trim(), this::refreshExcludedContactsSpinner);
        }

        // Opportunistically cache a phone number for this name too, so if they later
        // trigger an alert, Quick Reply can pre-fill a recipient without an extra step.
        String phone = readContactPhone(data.getData());
        if (phone != null && !phone.trim().isEmpty()) {
            VibrationController.rememberContactNumber(this, name.trim(), phone);
        }
    }

    /** Reads a phone number via a path *beneath* the contact URI the picker returned
      * (content://.../contacts/<id>/data), which stays within the picker's temporary
      * read grant - no READ_CONTACTS permission needed, unlike querying the top-level
      * phone table directly by contact ID. */
    private String readContactPhone(Uri contactUri) {
        Uri dataUri = Uri.withAppendedPath(contactUri, ContactsContract.Contacts.Data.CONTENT_DIRECTORY);
        Cursor cursor = getContentResolver().query(dataUri,
                new String[]{ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.NUMBER},
                null, null, null);
        if (cursor == null) return null;
        try {
            while (cursor.moveToNext()) {
                String mimeType = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Data.MIMETYPE));
                if (ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE.equals(mimeType)) {
                    return cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER));
                }
            }
        } finally {
            cursor.close();
        }
        return null;
    }

    private String readContactDisplayName(Uri contactUri) {
        Cursor cursor = getContentResolver().query(contactUri,
                new String[]{ContactsContract.Contacts.DISPLAY_NAME}, null, null, null);
        if (cursor == null) return null;
        try {
            if (cursor.moveToFirst()) {
                return cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME));
            }
        } finally {
            cursor.close();
        }
        return null;
    }

    // ── Dropdown-managed lists (Individual/Excluded Contacts, Downtime Categories) ─

    /** Appends a name to the given pref's comma-separated list if it isn't already
      * present (case-insensitively), saving immediately - unlike the old free-text
      * field this replaced, there's no separate Save step since a Spinner has
      * nothing to "type and forget to save". Used directly by Downtime Categories,
      * which has no "other list" concept; Individual/Excluded Contacts go through
      * appendToContactList below instead, so they get the cross-list check too. */
    private void appendToList(String prefKey, String listLabel, String name, Runnable afterAdd) {
        List<String> current = VibrationController.parseContacts(prefs.getString(prefKey, ""));
        for (String existing : current) {
            if (existing.equalsIgnoreCase(name)) {
                addLog("\"" + name + "\" is already in " + listLabel, "INFO");
                return;
            }
        }
        current.add(name);
        prefs.edit().putString(prefKey, VibrationController.joinWithCommas(current)).apply();
        addLog("Added \"" + name + "\" to " + listLabel, "INFO");
        afterAdd.run();
    }

    private boolean containsIgnoreCase(List<String> list, String name) {
        for (String existing : list) {
            if (existing.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    /** Same as appendToList, but for Individual/Excluded Contacts specifically: a
      * name can technically be in both lists at once (nothing stops it), but
      * Excluded Contacts always wins during matching regardless of which list it
      * was added to more recently (see WhatsAppNotificationListener), so silently
      * allowing that was the actual source of the "confusing" feedback this
      * addresses - it's easy to add someone here without realizing they're already
      * blocking (or being blocked by) themselves in the other list. This warns
      * first and lets the add proceed only if confirmed. */
    private void appendToContactList(String prefKey, String otherPrefKey, String listLabel,
                                      String otherListLabel, String name, Runnable afterAdd) {
        List<String> other = VibrationController.parseContacts(prefs.getString(otherPrefKey, ""));
        if (containsIgnoreCase(other, name)) {
            new AlertDialog.Builder(this)
                    .setTitle("Already in " + otherListLabel)
                    .setMessage("\"" + name + "\" is already in " + otherListLabel + ". Excluded Contacts " +
                            "always takes priority when matching messages, no matter which list a name was " +
                            "added to first or more recently.\n\nAdd \"" + name + "\" to " + listLabel + " anyway?")
                    .setPositiveButton("Add anyway", (dialog, which) -> appendToList(prefKey, listLabel, name, afterAdd))
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }
        appendToList(prefKey, listLabel, name, afterAdd);
    }

    /** Offers a multi-select list of names pulled from WhatsApp senders/chats actually
      * observed on this device (see VibrationController.recordKnownSender), so you can
      * tap a real name instead of typing and guessing spelling. Each name shows its
      * current membership status (already in this list, or in the other one) so you
      * don't lose track of who's already Accepted vs. Blocked while picking. */
    private void showRecentSendersPicker(String prefKey, String otherPrefKey, String listLabel,
                                          String otherListLabel, Runnable afterAdd) {
        List<String> known = VibrationController.getKnownSenders(this);
        if (known.isEmpty()) {
            addLog("No senders observed yet - they'll appear here once WhatsApp notifications arrive", "WARNING");
            return;
        }
        List<String> current = VibrationController.parseContacts(prefs.getString(prefKey, ""));
        List<String> other = VibrationController.parseContacts(prefs.getString(otherPrefKey, ""));
        String[] items = new String[known.size()];
        for (int i = 0; i < known.size(); i++) {
            String name = known.get(i);
            String status = containsIgnoreCase(current, name) ? "  [already in " + listLabel + "]"
                    : containsIgnoreCase(other, name) ? "  [in " + otherListLabel + "]" : "";
            items[i] = name + status;
        }
        boolean[] checked = new boolean[items.length];
        List<String> selected = new ArrayList<>();
        new AlertDialog.Builder(this)
                .setTitle("Select from recently seen senders")
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> {
                    if (isChecked) selected.add(known.get(which));
                    else selected.remove(known.get(which));
                })
                .setPositiveButton("Add", (dialog, which) -> {
                    for (String name : selected) appendToContactList(prefKey, otherPrefKey, listLabel, otherListLabel, name, afterAdd);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Selecting an entry in one of the three dropdowns (Individual/Excluded
      * Contacts, Downtime Categories) is how you remove it now - this is the
      * confirmation behind that tap. Guards against the placeholder "(none yet)"
      * row by checking against the real underlying list, not the dropdown's display
      * list. Never touches your phone's actual Contacts app, which the app has no
      * permission to write to in the first place. */
    private void confirmRemoveFromList(int position, String prefKey, String listLabel, Runnable afterRemove) {
        List<String> current = VibrationController.parseContacts(prefs.getString(prefKey, ""));
        if (position < 0 || position >= current.size()) return;
        String entry = current.get(position);
        new AlertDialog.Builder(this)
                .setTitle("Remove from " + listLabel + "?")
                .setMessage("Remove \"" + entry + "\"?")
                .setPositiveButton("Remove", (dialog, which) -> {
                    current.remove(position);
                    prefs.edit().putString(prefKey, VibrationController.joinWithCommas(current)).apply();
                    addLog("Removed \"" + entry + "\" from " + listLabel, "INFO");
                    afterRemove.run();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Shared by all three dropdown lists - shows a placeholder row when the
      * underlying list is empty (Spinner always needs at least one item), and the
      * real entries in order otherwise. itemLayoutRes lets Individual Contacts
      * (spinner_item_accepted.xml, green-tinted) and Excluded Contacts
      * (spinner_item_blocked.xml, red-tinted) look distinct from each other and
      * from Downtime Categories (spinner_item_dark.xml, neutral) at a glance,
      * since it's easy to lose track of which list you're managing otherwise -
      * all three keep readable white text against this app's dark background
      * regardless of the AppCompat Light theme's own defaults. */
    private void refreshListSpinner(Spinner spinner, List<String> items, int itemLayoutRes) {
        List<String> spinnerItems = new ArrayList<>();
        if (items.isEmpty()) {
            spinnerItems.add("(none yet)");
        } else {
            spinnerItems.addAll(items);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, itemLayoutRes, spinnerItems);
        adapter.setDropDownViewResource(itemLayoutRes);
        spinner.setAdapter(adapter);
    }

    /** Setting a Spinner's adapter always fires onItemSelected once, even when done
      * programmatically - these three suppress-flags stop that from being
      * misread as the user tapping an entry to remove it. The flag clears via
      * spinner.post() rather than immediately after, so it stays up through the
      * selection callback the adapter change itself triggers. */
    private void refreshTargetContactsSpinner() {
        suppressTargetSpinnerCallback = true;
        refreshListSpinner(targetContactsSpinner, VibrationController.parseContacts(prefs.getString(PREF_TARGET_CONTACTS, "")),
                R.layout.spinner_item_accepted);
        targetContactsSpinner.post(() -> suppressTargetSpinnerCallback = false);
        refreshMonitorSummary();
    }

    private void refreshExcludedContactsSpinner() {
        suppressExcludedSpinnerCallback = true;
        refreshListSpinner(excludedContactsSpinner, VibrationController.parseContacts(prefs.getString(PREF_EXCLUDED_CONTACTS, "")),
                R.layout.spinner_item_blocked);
        excludedContactsSpinner.post(() -> suppressExcludedSpinnerCallback = false);
        refreshMonitorSummary();
    }

    private void refreshDowntimeCategoriesSpinner() {
        suppressCategorySpinnerCallback = true;
        refreshListSpinner(downtimeCategoriesSpinner, VibrationController.parseContacts(prefs.getString(PREF_DOWNTIME_CATEGORIES, "")),
                R.layout.spinner_item_dark);
        downtimeCategoriesSpinner.post(() -> suppressCategorySpinnerCallback = false);
    }

    private void addDowntimeCategory() {
        String name = downtimeCategoryAddInput.getText().toString().trim();
        if (name.isEmpty()) {
            addLog("Type a category name before tapping Add", "WARNING");
            return;
        }
        appendToList(PREF_DOWNTIME_CATEGORIES, "Downtime Categories", name, this::refreshDowntimeCategoriesSpinner);
        downtimeCategoryAddInput.setText("");
    }

    /** Target Group and both vibration patterns only - Individual/Excluded Contacts
      * and Downtime Categories save immediately as you add/remove them via their
      * dropdowns now, so there's nothing left for this button to do for those. */
    private void saveSettings() {
        String group = targetGroupInput.getText().toString().trim();
        prefs.edit().putString(PREF_TARGET_GROUP, group).apply();
        if (group.isEmpty()) {
            addLog("Target group cleared - no group-wide alerts will trigger", "WARNING");
        } else {
            addLog("Target group set to: \"" + group + "\"", "INFO");
        }

        String patternRaw = vibrationPatternInput.getText().toString().trim();
        long[] pattern = VibrationController.parseVibrationPattern(patternRaw);
        if (pattern == null) {
            addLog("Invalid vibration pattern \"" + patternRaw + "\" - keeping previous pattern", "ERROR");
            vibrationPatternInput.setText(prefs.getString(PREF_VIBRATION_PATTERN, VibrationController.DEFAULT_PATTERN_STRING));
        } else {
            prefs.edit().putString(PREF_VIBRATION_PATTERN, patternRaw).apply();
            addLog("Vibration pattern set to: " + patternRaw, "INFO");
        }

        String alarmPatternRaw = alarmVibrationPatternInput.getText().toString().trim();
        long[] alarmPattern = VibrationController.parseVibrationPattern(alarmPatternRaw);
        if (alarmPattern == null) {
            addLog("Invalid alarm vibration pattern \"" + alarmPatternRaw + "\" - keeping previous pattern", "ERROR");
            alarmVibrationPatternInput.setText(prefs.getString(PREF_ALARM_VIBRATION_PATTERN, VibrationController.DEFAULT_ALARM_PATTERN_STRING));
        } else {
            prefs.edit().putString(PREF_ALARM_VIBRATION_PATTERN, alarmPatternRaw).apply();
            addLog("Alarm/reminder vibration pattern set to: " + alarmPatternRaw, "INFO");
        }

        String quickReplyPreset = quickReplyPresetInput.getText().toString().trim();
        VibrationController.setQuickReplyPresetText(this, quickReplyPreset);
        addLog("Lock screen Hold to Reply will send: \"" + VibrationController.getQuickReplyPresetText(this) + "\"", "INFO");

        WhatsAppMonitorWidgetProvider.updateAllWidgets(this);
        refreshMonitorSummary();
    }

    // ── Production Run ───────────────────────────────────────────────────────────

    private void startRun() {
        String product = runProductInput.getText().toString().trim();
        if (product.isEmpty()) {
            addLog("Enter a product description before starting a run", "WARNING");
            return;
        }
        if (prefs.getBoolean(PREF_RUN_ACTIVE, false)) {
            addLog("A run is already active - stop it before starting a new one", "WARNING");
            return;
        }

        long startMillis = System.currentTimeMillis();
        prefs.edit()
                .putBoolean(PREF_RUN_ACTIVE, true)
                .putString(PREF_RUN_PRODUCT, product)
                .putLong(PREF_RUN_START_MILLIS, startMillis)
                .apply();

        AlarmScheduler.scheduleRunCheck(this);
        VibrationController.showRunStatusNotification(this, product, startMillis);
        addLog("Run started: \"" + product + "\" - Date: " + formatDate(startMillis) + ", Start time: "
                + formatTimeOnly(startMillis) + " - check reminder in 10 minutes", "INFO");

        boolean manualEstimateGiven = !runEstimatedHoursInput.getText().toString().trim().isEmpty();
        Double estimatedHours = resolveEstimatedHours(product);
        if (estimatedHours != null && estimatedHours > 0) {
            AlarmScheduler.scheduleEstimatedCompletion(this, Math.round(estimatedHours * 3600000L));
            addLog("Estimated completion in " + VibrationController.formatOneDecimal(estimatedHours) + " h, based on "
                    + (manualEstimateGiven ? "your manual estimate" : "this product's historical average rate"), "INFO");
        } else {
            addLog("No estimated-completion alarm set - enter an estimated duration, or a target quantity once "
                    + "history exists for this product", "WARNING");
        }

        runFinalQtyInput.setText("");
        refreshRunUI();
        refreshMonitorSummary();
    }

    /** Manual "Estimated Duration" wins if you've entered one - that's the "initial
      * stages, manually calculated" path. Otherwise, if a target quantity is set AND
      * at least one past run of this exact product has been logged, the estimate is
      * derived from that product's historical average rate (kg/h) instead - the
      * "enough data collected" path. Returns null if neither is available, meaning
      * there's nothing sensible to schedule an estimated-completion alarm against yet. */
    private Double resolveEstimatedHours(String product) {
        String manualRaw = runEstimatedHoursInput.getText().toString().trim();
        if (!manualRaw.isEmpty()) {
            try {
                double manual = Double.parseDouble(manualRaw);
                if (manual > 0) return manual;
            } catch (NumberFormatException e) {
                addLog("Ignoring invalid estimated duration \"" + manualRaw + "\"", "WARNING");
            }
        }
        String targetRaw = runTargetQtyInput.getText().toString().trim();
        if (targetRaw.isEmpty()) return null;
        try {
            double targetQty = Double.parseDouble(targetRaw);
            double historicalRate = VibrationController.getHistoricalAverageRate(this, product);
            if (targetQty > 0 && historicalRate > 0) return targetQty / historicalRate;
        } catch (NumberFormatException e) {
            addLog("Ignoring invalid target quantity \"" + targetRaw + "\"", "WARNING");
        }
        return null;
    }

    private void stopRun() {
        if (!prefs.getBoolean(PREF_RUN_ACTIVE, false)) {
            addLog("No run is currently active", "WARNING");
            return;
        }
        String qtyRaw = runFinalQtyInput.getText().toString().trim();
        double finalQty;
        try {
            finalQty = Double.parseDouble(qtyRaw);
            if (finalQty < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            addLog("Enter a valid final quantity (kg) before stopping the run", "ERROR");
            return;
        }

        String product = prefs.getString(PREF_RUN_PRODUCT, "");
        long start = prefs.getLong(PREF_RUN_START_MILLIS, System.currentTimeMillis());
        long end = System.currentTimeMillis();
        double hours = (end - start) / 3600000.0;
        double rate = hours > 0 ? finalQty / hours : 0;

        double downtimeDuringRun = liveDowntimeDuringRun(start, end);
        double actualHours = Math.max(0, hours - downtimeDuringRun / 60.0);

        VibrationController.appendRunLog(this, product, start, end, finalQty, rate);
        AlarmScheduler.cancelRunCheck(this);
        AlarmScheduler.cancelEstimatedCompletion(this);
        VibrationController.showRunFinishedNotification(this, product, start, end);
        prefs.edit().putBoolean(PREF_RUN_ACTIVE, false).apply();

        addLog("Run finished: \"" + product + "\" - Date: " + formatDate(start) + ", Start: " + formatTimeOnly(start)
                + ", Finish: " + formatTimeOnly(end) + " - " + VibrationController.formatWholeKg(finalQty) + " kg over "
                + VibrationController.formatOneDecimal(hours) + " h = " + VibrationController.formatOneDecimal(rate) + " kg/h"
                + " - Downtime during run: " + VibrationController.formatOneDecimal(downtimeDuringRun) + " min"
                + " - Actual run time: " + VibrationController.formatOneDecimal(actualHours) + " h", "INFO");

        runFinalQtyInput.setText("");
        runProductInput.setText("");
        runTargetQtyInput.setText("");
        runEstimatedHoursInput.setText("");
        refreshRunUI();
        renderRunHistory();
        refreshMonitorSummary();
    }

    private void refreshRunUI() {
        boolean active = prefs.getBoolean(PREF_RUN_ACTIVE, false);
        startRunButton.setEnabled(!active);
        stopRunButton.setEnabled(active);
        if (active) {
            String product = prefs.getString(PREF_RUN_PRODUCT, "");
            long start = prefs.getLong(PREF_RUN_START_MILLIS, System.currentTimeMillis());
            long elapsed = System.currentTimeMillis() - start;
            runStatusText.setText("Run active: \"" + product + "\" - started " + formatDateTime(start)
                    + " - elapsed " + formatElapsedTime(elapsed));
        } else {
            runStatusText.setText("No run active");
        }
        refreshActualRunTimeUI();
    }

    private void renderRunHistory() {
        List<String> lines = VibrationController.getRunHistoryLines(this);
        runHistoryText.setText(lines.isEmpty() ? "No runs logged yet" : VibrationController.joinWithNewlines(lines));
    }

    // ── Downtime ──────────────────────────────────────────────────────────────────

    private void showStartDowntimeDialog() {
        if (prefs.getBoolean(PREF_DOWNTIME_ACTIVE, false)) {
            addLog("Downtime is already being tracked - stop it before starting again", "WARNING");
            return;
        }
        List<String> categories = VibrationController.parseContacts(prefs.getString(PREF_DOWNTIME_CATEGORIES, ""));
        if (categories.isEmpty()) {
            addLog("No downtime categories set yet - add some above and tap Save Categories", "WARNING");
            return;
        }
        String[] items = categories.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("What kind of downtime is this?")
                .setItems(items, (dialog, which) -> startDowntime(items[which]))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void startDowntime(String category) {
        long startMillis = System.currentTimeMillis();
        prefs.edit()
                .putBoolean(PREF_DOWNTIME_ACTIVE, true)
                .putString(PREF_DOWNTIME_CATEGORY, category)
                .putLong(PREF_DOWNTIME_START_MILLIS, startMillis)
                .apply();
        AlarmScheduler.scheduleDowntimeReminder(this);
        VibrationController.showDowntimeStatusNotification(this, category, startMillis);
        rePostRunStatusIfActive();
        addLog("Downtime started: " + category + " - Date: " + formatDate(startMillis) + ", Start time: "
                + formatTimeOnly(startMillis), "INFO");
        refreshDowntimeUI();
        refreshMonitorSummary();
    }

    private void stopDowntime() {
        if (!prefs.getBoolean(PREF_DOWNTIME_ACTIVE, false)) {
            addLog("No downtime is currently active", "WARNING");
            return;
        }
        String category = prefs.getString(PREF_DOWNTIME_CATEGORY, "");
        long start = prefs.getLong(PREF_DOWNTIME_START_MILLIS, System.currentTimeMillis());
        long end = System.currentTimeMillis();
        double minutes = (end - start) / 60000.0;

        VibrationController.appendDowntimeLog(this, category, start, end);
        AlarmScheduler.cancelDowntimeReminder(this);
        VibrationController.showDowntimeFinishedNotification(this, category, start, end);
        prefs.edit().putBoolean(PREF_DOWNTIME_ACTIVE, false).apply();
        rePostRunStatusIfActive();

        addLog("Downtime ended: " + category + " - Date: " + formatDate(start) + ", Start: " + formatTimeOnly(start)
                + ", End: " + formatTimeOnly(end) + " - " + VibrationController.formatOneDecimal(minutes) + " min", "INFO");
        refreshDowntimeUI();
        renderDowntimeHistory();
        refreshMonitorSummary();
    }

    /** Re-posts the Run status notification so it picks up the Downtime state
      * that just changed - this is the actual pause/resume trigger. The Run
      * timer itself doesn't need to know it happened; showRunStatusNotification
      * recomputes paused-or-not from scratch every time it's called. A no-op
      * if no run is active, so it's safe to call from Downtime start/stop
      * regardless of whether a run happens to be going. */
    private void rePostRunStatusIfActive() {
        if (!prefs.getBoolean(PREF_RUN_ACTIVE, false)) return;
        String product = prefs.getString(PREF_RUN_PRODUCT, "");
        long start = prefs.getLong(PREF_RUN_START_MILLIS, System.currentTimeMillis());
        VibrationController.showRunStatusNotification(this, product, start);
    }

    private void refreshDowntimeUI() {
        boolean active = prefs.getBoolean(PREF_DOWNTIME_ACTIVE, false);
        startDowntimeButton.setEnabled(!active);
        stopDowntimeButton.setEnabled(active);
        if (active) {
            String category = prefs.getString(PREF_DOWNTIME_CATEGORY, "");
            long start = prefs.getLong(PREF_DOWNTIME_START_MILLIS, System.currentTimeMillis());
            long elapsed = System.currentTimeMillis() - start;
            downtimeStatusText.setText("Downtime active: " + category + " - started " + formatDateTime(start)
                    + " - elapsed " + formatElapsedTime(elapsed));
        } else {
            downtimeStatusText.setText("No downtime active");
        }
        refreshActualRunTimeUI();
    }

    /** Re-posts the lock-screen status notifications on launch if a Run and/or
      * Downtime was already active - covers both "app process was killed and
      * reopened" and "phone rebooted", since notifications don't survive either
      * one on their own, but SharedPreferences does. */
    private void resyncStatusNotifications() {
        if (prefs.getBoolean(PREF_RUN_ACTIVE, false)) {
            String product = prefs.getString(PREF_RUN_PRODUCT, "");
            long start = prefs.getLong(PREF_RUN_START_MILLIS, System.currentTimeMillis());
            VibrationController.showRunStatusNotification(this, product, start);
        }
        if (prefs.getBoolean(PREF_DOWNTIME_ACTIVE, false)) {
            String category = prefs.getString(PREF_DOWNTIME_CATEGORY, "");
            long start = prefs.getLong(PREF_DOWNTIME_START_MILLIS, System.currentTimeMillis());
            VibrationController.showDowntimeStatusNotification(this, category, start);
        }
    }

    private void renderDowntimeHistory() {
        List<String> lines = VibrationController.getDowntimeHistoryLines(this);
        downtimeHistoryText.setText(lines.isEmpty() ? "No downtime logged yet" : VibrationController.joinWithNewlines(lines));
    }

    // ── Live timers / Actual Run Time ────────────────────────────────────────────

    /** Actual run time = elapsed production time minus whatever downtime has
      * happened during the run's window so far - live, so it only means something
      * while a run is active. */
    private void refreshActualRunTimeUI() {
        actualRunTimeText.setText("Actual run time: " + computeActualRunTimeSummary());
    }

    /** Shared by the Run tab's Actual Run Time readout and the Monitor tab's
      * dashboard summary, so both stay in sync without duplicating the overlap math. */
    private String computeActualRunTimeSummary() {
        boolean runActive = prefs.getBoolean(PREF_RUN_ACTIVE, false);
        if (!runActive) {
            return "N/A - no run active";
        }
        long runStart = prefs.getLong(PREF_RUN_START_MILLIS, System.currentTimeMillis());
        long now = System.currentTimeMillis();
        long productionElapsed = now - runStart;
        long downtimeElapsed = Math.round(liveDowntimeDuringRun(runStart, now) * 60000.0);
        long actualElapsed = Math.max(0, productionElapsed - downtimeElapsed);
        return formatElapsedTime(actualElapsed) + " (production " + formatElapsedTime(productionElapsed)
                + " minus downtime " + formatElapsedTime(downtimeElapsed) + ")";
    }

    /** The Monitor tab's at-a-glance dashboard - reads the same SharedPreferences
      * state the Setup/Run/Downtime tabs already own, so there's nothing new to keep
      * in sync, just a second place that displays it. */
    private void refreshMonitorSummary() {
        String group = prefs.getString(PREF_TARGET_GROUP, "").trim();
        int contactCount = VibrationController.parseContacts(prefs.getString(PREF_TARGET_CONTACTS, "")).size();
        int excludedCount = VibrationController.parseContacts(prefs.getString(PREF_EXCLUDED_CONTACTS, "")).size();
        monitorMessagingSummaryText.setText("Target group: " + (group.isEmpty() ? "(none)" : group)
                + "\nIndividual contacts: " + contactCount
                + "\nExcluded contacts: " + excludedCount);

        boolean runActive = prefs.getBoolean(PREF_RUN_ACTIVE, false);
        String runLine = runActive ? "Active - \"" + prefs.getString(PREF_RUN_PRODUCT, "") + "\"" : "None active";
        boolean downtimeActive = prefs.getBoolean(PREF_DOWNTIME_ACTIVE, false);
        String downtimeLine = downtimeActive ? "Active - " + prefs.getString(PREF_DOWNTIME_CATEGORY, "") : "None active";
        monitorProductionSummaryText.setText("Run: " + runLine
                + "\nDowntime: " + downtimeLine
                + "\nActual run time: " + computeActualRunTimeSummary());
    }

    /** Downtime whose logged (already-stopped) window overlaps [runStart, now], plus
      * the live portion of a downtime still in progress. Delegates to
      * VibrationController.liveDowntimeDuringWindow, which the lock-screen Run
      * chronometer now shares too - one calculation, not two copies of it. */
    private double liveDowntimeDuringRun(long runStart, long now) {
        return VibrationController.liveDowntimeDuringWindow(this, runStart, now);
    }

    /** HH:MM:SS. No String.format here on purpose - manual integer math instead,
      * same reasoning as formatOneDecimal in VibrationController. */
    private String formatElapsedTime(long millis) {
        long totalSeconds = Math.max(0, millis) / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return padTwo(hours) + ":" + padTwo(minutes) + ":" + padTwo(seconds);
    }

    private String padTwo(long value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    // ── Reports ───────────────────────────────────────────────────────────────────

    /** There's no way to read WhatsApp group membership from a notification, so this
      * filtered subset of Individual Contacts (PREF_TARGET_CONTACTS) that you
      * explicitly choose here is the closest available stand-in for "the group chat,
      * but just the accepted contacts". */
    private void showChooseReportRecipientsDialog() {
        List<String> allContacts = VibrationController.parseContacts(prefs.getString(PREF_TARGET_CONTACTS, ""));
        if (allContacts.isEmpty()) {
            addLog("No individual contacts set yet - add some under Target Contacts first", "WARNING");
            return;
        }
        List<String> current = VibrationController.parseContacts(prefs.getString(PREF_REPORT_RECIPIENTS, ""));
        String[] items = allContacts.toArray(new String[0]);
        boolean[] checked = new boolean[items.length];
        for (int i = 0; i < items.length; i++) {
            checked[i] = current.contains(items[i]);
        }
        new AlertDialog.Builder(this)
                .setTitle("Choose report recipients")
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("Save", (dialog, which) -> {
                    List<String> selected = new ArrayList<>();
                    for (int i = 0; i < items.length; i++) {
                        if (checked[i]) selected.add(items[i]);
                    }
                    String joined = VibrationController.joinWithCommas(selected);
                    prefs.edit().putString(PREF_REPORT_RECIPIENTS, joined).apply();
                    renderReportRecipientsSummary();
                    addLog("Report recipients set to: " + (joined.isEmpty() ? "(none)" : joined), "INFO");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void renderReportRecipientsSummary() {
        List<String> selected = VibrationController.parseContacts(prefs.getString(PREF_REPORT_RECIPIENTS, ""));
        reportRecipientsText.setText(selected.isEmpty() ? "Report recipients: (none chosen)"
                : "Report recipients: " + VibrationController.joinWithCommas(selected));
    }

    private String formatDateTime(long millis) {
        return new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    private String formatDate(long millis) {
        return new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date(millis));
    }

    private String formatTimeOnly(long millis) {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    private String buildRunReportText(VibrationController.RunRecord run, double downtimeDuringRunMinutes, String comments) {
        double hours = (run.end - run.start) / 3600000.0;
        double actualHours = Math.max(0, hours - downtimeDuringRunMinutes / 60.0);
        StringBuilder sb = new StringBuilder();
        sb.append("Production Run Report\n");
        sb.append("Product: ").append(run.product).append("\n");
        sb.append("Date: ").append(formatDate(run.start)).append("\n");
        sb.append("Start time: ").append(formatTimeOnly(run.start)).append("\n");
        sb.append("Finish time: ").append(formatTimeOnly(run.end)).append("\n");
        sb.append("Production time: ").append(VibrationController.formatOneDecimal(hours)).append(" h\n");
        sb.append("Downtime during run: ").append(VibrationController.formatOneDecimal(downtimeDuringRunMinutes)).append(" min\n");
        sb.append("Actual run time: ").append(VibrationController.formatOneDecimal(actualHours)).append(" h\n");
        sb.append("Quantity: ").append(VibrationController.formatWholeKg(run.qtyKg)).append(" kg\n");
        sb.append("Rate: ").append(VibrationController.formatOneDecimal(run.rateKgPerHour)).append(" kg/h");
        if (!comments.trim().isEmpty()) {
            sb.append("\nComments: ").append(comments.trim());
        }
        return sb.toString();
    }

    private String buildDailyReportText(List<VibrationController.RunRecord> runs, double totalDowntimeMinutes, String comments) {
        StringBuilder sb = new StringBuilder();
        sb.append("Daily Report - ").append(formatDate(System.currentTimeMillis())).append("\n");
        if (runs.isEmpty()) {
            sb.append("No production runs logged today\n");
        } else {
            double totalQty = 0;
            double totalHours = 0;
            for (VibrationController.RunRecord run : runs) {
                double hours = (run.end - run.start) / 3600000.0;
                totalQty += run.qtyKg;
                totalHours += hours;
                sb.append("- ").append(run.product).append(": ").append(formatDate(run.start)).append(", ")
                        .append(formatTimeOnly(run.start)).append(" to ").append(formatTimeOnly(run.end))
                        .append(", ").append(VibrationController.formatWholeKg(run.qtyKg))
                        .append(" kg, ").append(VibrationController.formatOneDecimal(run.rateKgPerHour)).append(" kg/h\n");
            }
            sb.append("Total production time: ").append(VibrationController.formatOneDecimal(totalHours)).append(" h\n");
            double totalActualHours = Math.max(0, totalHours - totalDowntimeMinutes / 60.0);
            sb.append("Total actual run time: ").append(VibrationController.formatOneDecimal(totalActualHours)).append(" h\n");
            sb.append("Total quantity: ").append(VibrationController.formatWholeKg(totalQty)).append(" kg\n");
        }
        sb.append("Total downtime today: ").append(VibrationController.formatOneDecimal(totalDowntimeMinutes)).append(" min");
        if (!comments.trim().isEmpty()) {
            sb.append("\nComments: ").append(comments.trim());
        }
        return sb.toString();
    }

    private void sendRunReport() {
        VibrationController.RunRecord last = VibrationController.getLastRunRecord(this);
        if (last == null) {
            addLog("No completed runs yet - stop a run before sending a report", "WARNING");
            return;
        }
        sendReportForRun(last);
    }

    private void showSendPastRunReportDialog() {
        int count = VibrationController.getRunRecordCount(this);
        if (count == 0) {
            addLog("No completed runs yet", "WARNING");
            return;
        }
        List<VibrationController.RunRecord> runs = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = count - 1; i >= 0; i--) {
            VibrationController.RunRecord run = VibrationController.getRunRecordAt(this, i);
            runs.add(run);
            labels.add(run.product + " - " + formatDateTime(run.start));
        }
        String[] items = labels.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Send report for which run?")
                .setItems(items, (dialog, which) -> sendReportForRun(runs.get(which)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void sendReportForRun(VibrationController.RunRecord run) {
        double downtimeDuringRun = VibrationController.getDowntimeDuringWindow(this, run.start, run.end);
        String comments = reportCommentsInput.getText().toString();
        String text = buildRunReportText(run, downtimeDuringRun, comments);
        sendReportText(text);
    }

    private void sendDailyReport() {
        List<VibrationController.RunRecord> runs = VibrationController.getRunRecordsForToday(this);
        double totalDowntime = VibrationController.getTotalDowntimeForToday(this);
        String comments = reportCommentsInput.getText().toString();
        String text = buildDailyReportText(runs, totalDowntime, comments);
        sendReportText(text);
    }

    /** Starts (or restarts) the send queue with every chosen report recipient, then
      * opens WhatsApp for the first one. There's no bulk-send API for wa.me links -
      * each recipient has to be opened and sent one at a time, so Continue Sending
      * advances the queue after you've tapped Send inside WhatsApp for the current
      * one. */
    private void sendReportText(String reportText) {
        List<String> recipients = VibrationController.parseContacts(prefs.getString(PREF_REPORT_RECIPIENTS, ""));
        if (recipients.isEmpty()) {
            addLog("No report recipients chosen - tap Choose Report Recipients first", "WARNING");
            return;
        }
        pendingReportQueue = new ArrayList<>(recipients);
        pendingReportText = reportText;
        addLog("Report ready to send to " + recipients.size() + " recipient(s)", "INFO");
        continueSendingQueue();
    }

    private void continueSendingQueue() {
        if (pendingReportQueue.isEmpty()) {
            addLog("No report currently queued to send", "WARNING");
            updateReportQueueUI();
            return;
        }
        String name = pendingReportQueue.remove(0);
        String number = VibrationController.getRememberedNumber(this, name);
        if (number == null || number.trim().isEmpty()) {
            addLog("Skipping " + name + " - no phone number on file for them yet (pick them once via Pick Recipient first)", "WARNING");
        } else {
            String digits = number.replaceAll("[^0-9]", "");
            if (digits.isEmpty()) {
                addLog("Skipping " + name + " - stored number has no usable digits", "WARNING");
            } else {
                Uri uri = Uri.parse("https://wa.me/" + digits + "?text=" + Uri.encode(pendingReportText));
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    addLog("Opened WhatsApp to send the report to " + name + " - tap Send inside WhatsApp, then tap Continue Sending", "INFO");
                } catch (Exception e) {
                    addLog("Could not open WhatsApp for " + name + ": " + e.getMessage(), "ERROR");
                }
            }
        }
        updateReportQueueUI();
    }

    private void updateReportQueueUI() {
        boolean queued = !pendingReportQueue.isEmpty();
        continueSendingReportButton.setEnabled(queued);
        reportQueueStatusText.setText(queued
                ? "Report queue: " + pendingReportQueue.size() + " recipient(s) remaining - tap Continue Sending after each one"
                : "Report queue: empty");
    }

    private void warnIfNoTargetGroup() {
        if (prefs.getString(PREF_TARGET_GROUP, "").trim().isEmpty()
                && VibrationController.parseContacts(prefs.getString(PREF_TARGET_CONTACTS, "")).isEmpty()) {
            addLog("No target group or contacts set yet - fill in the fields above and tap Save Settings", "WARNING");
        }
    }

    /** This only toggles whether matched notifications trigger a vibration alert.
      * The listener service keeps running (as granted in system Settings) either way. */
    private void setMonitoringEnabled(boolean enabled) {
        prefs.edit().putBoolean(PREF_MONITORING_ENABLED, enabled).apply();
        addLog(enabled ? "Monitoring enabled" : "Monitoring disabled", "INFO");
        refreshMonitoringButtons();
        WhatsAppMonitorWidgetProvider.updateAllWidgets(this);
    }

    private void refreshMonitoringButtons() {
        boolean enabled = prefs.getBoolean(PREF_MONITORING_ENABLED, true);
        startButton.setEnabled(!enabled);
        stopButton.setEnabled(enabled);
        updateStatus(enabled ? "Listening" : "Paused");
    }

    private boolean isNotificationAccessGranted() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        String expected = getPackageName() + "/" + getPackageName() + ".WhatsAppNotificationListener";
        return flat != null && flat.contains(expected);
    }

    private void updateNotificationAccessStatus() {
        if (isNotificationAccessGranted()) {
            notificationAccessButton.setText("Notification Access: Granted");
        } else {
            notificationAccessButton.setText("Enable Notification Access");
            addLog("Notification access not granted yet - tap the button below", "WARNING");
        }
    }

    private boolean isBatteryExemptionGranted() {
        android.os.PowerManager powerManager =
                (android.os.PowerManager) getSystemService(POWER_SERVICE);
        return powerManager != null && powerManager.isIgnoringBatteryOptimizations(getPackageName());
    }

    /** Without this exemption, an OEM battery manager (Oppo/ColorOS especially) can
      * kill the background NotificationListenerService process entirely - not just
      * cut a vibration short, but stop WhatsApp messages from ever being seen in the
      * first place. This is the single most important permission for "the alarm
      * actually fires reliably," so it gets the same always-visible status treatment
      * as Notification Access, not just a one-time setup step. */
    private void updateBatteryOptimizationStatus() {
        if (isBatteryExemptionGranted()) {
            batteryOptimizationButton.setText("Battery Optimization: Disabled (good)");
        } else {
            batteryOptimizationButton.setText("Disable Battery Optimization");
            addLog("Battery optimization is still ON - the alarm may silently stop "
                    + "working in the background until this is disabled", "WARNING");
        }
    }

    /** Deliberately does not switch to the Log tab or auto-scroll it on every call:
      * log entries fire constantly from whatever tab you're actually on (picking a
      * contact, saving settings, sending a message), so yanking focus to Log every
      * time would fight whatever you're doing. Switch to the Log tab manually to
      * check it. */
    private void addLog(String message, String level) {
        String timestamp = new SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(new Date());
        String entry = "[" + timestamp + "] " + level + ": " + message;
        runOnUiThread(() -> {
            logs.add(entry);
            if (logs.size() > 200) logs.remove(0);
            StringBuilder sb = new StringBuilder();
            for (String log : logs) sb.append(log).append("\n");
            logText.setText(sb.toString());
        });
    }

    private void clearLogs() { logs.clear(); logText.setText(""); addLog("Logs cleared", "INFO"); }

    /** Hands the full current log (same up-to-200-line rolling history shown on
      * screen, not just what's currently visible without scrolling) to Android's
      * share sheet as plain text - so it can go to WhatsApp, email, Drive, or
      * anywhere else the user picks, for troubleshooting off the phone. Plain
      * ACTION_SEND chooser, no extra permission needed, and nothing is sent
      * anywhere until the user actually picks a target app themselves. */
    private void shareLogs() {
        if (logs.isEmpty()) {
            addLog("Nothing to share - the log is empty", "WARNING");
            return;
        }
        String logBody = VibrationController.joinWithNewlines(logs);
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "WhatsApp Vibration Monitor - Diagnostic Log");
        shareIntent.putExtra(Intent.EXTRA_TEXT, logBody);
        startActivity(Intent.createChooser(shareIntent, "Share diagnostic log"));
    }

    private void updateStatus(String status) {
        runOnUiThread(() -> {
            statusText.setText("Status: " + status);
            int color = status.contains("ALERT") ? getResources().getColor(android.R.color.holo_red_dark) :
                        status.contains("Listening") ? getResources().getColor(android.R.color.holo_green_dark) :
                        getResources().getColor(android.R.color.white);
            statusText.setTextColor(color);
        });
    }
}
