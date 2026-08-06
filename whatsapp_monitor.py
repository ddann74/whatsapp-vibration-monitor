#!/usr/bin/env python3
"""
SINGLE FILE ANDROID PROJECT GENERATOR - FULLY FIXED
Run this once to create a complete Android Studio project
that builds successfully on your system.
"""

import os
import sys
import shutil
from pathlib import Path

class AndroidProjectGenerator:
    def __init__(self):
        self.project_name = "WhatsAppVibrationMonitor"
        self.package_name = "com.whatsapp.vibrationmonitor"
        self.main_activity = "MainActivity"
        self.app_name = "WhatsApp Vibration"
        self.output_dir = Path(os.getcwd()) / self.project_name
        self.created_files = []
        
    def create_all(self):
        print("\n" + "=" * 70)
        print("ANDROID STUDIO PROJECT GENERATOR - FULLY FIXED")
        print("=" * 70)
        print(f"Project: {self.project_name}")
        print(f"Package: {self.package_name}")
        print("=" * 70 + "\n")
        
        if self.output_dir.exists():
            response = input(f"WARNING: {self.project_name} already exists. Overwrite? (y/n): ")
            if response.lower() != 'y':
                print("Cancelled")
                return
            shutil.rmtree(self.output_dir)
            print("Removed existing directory\n")
        
        self.create_directories()
        self.create_gradle_files()
        self.create_manifest()
        self.create_main_activity()
        self.create_service_classes()
        self.create_alarm_classes()
        self.create_widget()
        self.create_layouts()
        self.create_python_scripts()
        self.create_resources()
        self.create_application_class()
        self.create_gitignore()
        self.create_readme()
        self.create_gradle_properties()
        self.print_summary()
        
        print("\n" + "=" * 70)
        print("PROJECT CREATED SUCCESSFULLY!")
        print("=" * 70)
        print(f"\nLocation: {self.output_dir}")
        print("\nNEXT STEPS:")
        print("  1. Open Android Studio")
        print("  2. File -> Open -> Select this folder")
        print("  3. Wait for Gradle sync (may take a few minutes)")
        print("  4. Connect your Oppo phone with USB debugging enabled")
        print("  5. Click the Run button")
        print("\nIMPORTANT: If you get Python version warnings,")
        print("  install Python 3.8 and set it as the buildPython version.")
        print("=" * 70)
    
    def create_directories(self):
        dirs = [
            self.output_dir,
            self.output_dir / "app",
            self.output_dir / "app" / "src",
            self.output_dir / "app" / "src" / "main",
            self.output_dir / "app" / "src" / "main" / "java",
            self.output_dir / "app" / "src" / "main" / "java" / "com",
            self.output_dir / "app" / "src" / "main" / "java" / "com" / "whatsapp",
            self.output_dir / "app" / "src" / "main" / "java" / "com" / "whatsapp" / "vibrationmonitor",
            self.output_dir / "app" / "src" / "main" / "res",
            self.output_dir / "app" / "src" / "main" / "res" / "layout",
            self.output_dir / "app" / "src" / "main" / "res" / "values",
            self.output_dir / "app" / "src" / "main" / "res" / "drawable",
            self.output_dir / "app" / "src" / "main" / "res" / "xml",
            self.output_dir / "app" / "src" / "main" / "python",
            self.output_dir / "gradle",
            self.output_dir / "gradle" / "wrapper",
        ]
        for d in dirs:
            d.mkdir(parents=True, exist_ok=True)
        print("Directory structure created")
    
    def _write_file(self, path, content):
        file_path = self.output_dir / path
        file_path.parent.mkdir(parents=True, exist_ok=True)
        file_path.write_text(content, encoding='utf-8')
        self.created_files.append(str(path))
    
    def _write_file_at(self, path, content):
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding='utf-8')
        self.created_files.append(str(path.relative_to(self.output_dir)))
    
    def create_gradle_files(self):
        # settings.gradle
        settings = '''pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
rootProject.name = "%s"
include ':app'
''' % self.project_name
        self._write_file("settings.gradle", settings)
        
        # build.gradle (project level)
        build_gradle = '''// Top-level build file
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath 'com.android.tools.build:gradle:8.3.2'
        classpath 'com.chaquo.python:gradle:15.0.1'
    }
}

allprojects {
    repositories {
        google()
        mavenCentral()
    }
}

task clean(type: Delete) {
    delete rootProject.buildDir
}
'''
        self._write_file("build.gradle", build_gradle)
        
        # app/build.gradle - FIXED: added android.useAndroidX
        app_build = '''plugins {
    id 'com.android.application'
    id 'com.chaquo.python'
}

android {
    namespace '%s'
    compileSdk 34

    defaultConfig {
        applicationId '%s'
        minSdk 21
        targetSdk 34
        versionCode 1
        versionName "1.0"

        testInstrumentationRunner "androidx.test.runner.AndroidJUnitRunner"
        
        python {
            buildPython "python3"
            pip {
                install "requests"
                install "plyer"
            }
        }
        
        ndk {
            abiFilters "armeabi-v7a", "arm64-v8a", "x86", "x86_64"
        }
    }

    buildTypes {
        release {
            minifyEnabled false
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }
    
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.9.0'
    implementation 'androidx.constraintlayout:constraintlayout:2.1.4'
    implementation 'androidx.localbroadcastmanager:localbroadcastmanager:1.1.0'
    testImplementation 'junit:junit:4.13.2'
    androidTestImplementation 'androidx.test.ext:junit:1.1.5'
    androidTestImplementation 'androidx.test.espresso:espresso-core:3.5.1'
}
''' % (self.package_name, self.package_name)
        self._write_file("app/build.gradle", app_build)
        
        # gradle-wrapper.properties - Gradle 8.5 (satisfies AGP 8.3.2's Gradle 8.4+ requirement)
        wrapper_props = '''distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\\://services.gradle.org/distributions/gradle-8.5-bin.zip
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
'''
        self._write_file("gradle/wrapper/gradle-wrapper.properties", wrapper_props)
        
        # gradlew (Unix)
        gradlew = '#!/bin/sh\necho "Using Gradle wrapper..."\nexec gradle "$@"\n'
        gradlew_path = self.output_dir / "gradlew"
        gradlew_path.write_text(gradlew, encoding='utf-8')
        gradlew_path.chmod(0o755)
        self.created_files.append("gradlew")
        
        # gradlew.bat (Windows)
        gradlew_bat = '@echo off\necho Using Gradle wrapper...\ngradle %*\n'
        self._write_file("gradlew.bat", gradlew_bat)
        print("  Gradle files created (Gradle 8.5, Java 17 compatible)")
    
    def create_gradle_properties(self):
        """Create gradle.properties with AndroidX enabled"""
        properties = '''# Project-wide Gradle settings.
org.gradle.jvmargs=-Xmx2048m -XX:MaxMetaspaceSize=512m
android.useAndroidX=true
android.enableJetifier=true
'''
        self._write_file("gradle.properties", properties)
        print("  gradle.properties created with AndroidX enabled")
    
    def create_manifest(self):
        manifest = '''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.WAKE_LOCK" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT" />
    <!-- Without this, an OEM battery manager (Oppo/ColorOS especially - the target
         device per this project's own setup instructions) can kill the background
         NotificationListenerService process entirely, meaning WhatsApp messages are
         never even seen - not just a vibration that stops early, but an alarm that
         never fires at all. WAKE_LOCK above was already declared but never actually
         used anywhere in this app before this fix - this permission plus the actual
         exemption request (see MainActivity's Battery Optimization button) closes
         that real gap. -->
    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />

    <uses-feature
        android:name="android.hardware.vibrate"
        android:required="true" />

    <application
        android:allowBackup="true"
        android:icon="@drawable/ic_launcher"
        android:label="@string/app_name"
        android:theme="@style/Theme.AppCompat.NoActionBar"
        android:supportsRtl="true"
        android:name=".MainApplication">

        <activity
            android:name=".%s"
            android:exported="true"
            android:screenOrientation="portrait">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <!-- Reads notifications posted on THIS device only. Requires the user to
             explicitly grant "Notification access" in Android Settings; it cannot
             be enabled remotely or silently. -->
        <service
            android:name=".WhatsAppNotificationListener"
            android:exported="true"
            android:label="WhatsApp Vibration Monitor"
            android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE">
            <intent-filter>
                <action android:name="android.service.notification.NotificationListenerService" />
            </intent-filter>
        </service>

        <receiver
            android:name=".AcknowledgeReceiver"
            android:exported="false" />

        <!-- Launched only via a notification's full-screen intent (never from the
             launcher) to show an alert directly over the lock screen. -->
        <activity
            android:name=".LockScreenAlertActivity"
            android:exported="false"
            android:launchMode="singleInstance"
            android:excludeFromRecents="true"
            android:screenOrientation="portrait"
            android:theme="@style/Theme.AppCompat.NoActionBar" />

        <!-- Fires the run-check, estimated-completion, and downtime-reminder alarms
             scheduled by AlarmScheduler (AlarmManager.setAndAllowWhileIdle). -->
        <receiver
            android:name=".AlarmReceiver"
            android:exported="false" />

        <receiver
            android:name=".WhatsAppMonitorWidgetProvider"
            android:exported="false">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/widget_info" />
        </receiver>

    </application>

</manifest>
''' % (self.main_activity)
        self._write_file("app/src/main/AndroidManifest.xml", manifest)
        print("  AndroidManifest.xml created (with NotificationListenerService)")
    
    def create_main_activity(self):
        activity = '''package %s;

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

public class %s extends AppCompatActivity {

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
                showRecentSendersPicker(PREF_TARGET_CONTACTS, "Individual Contacts", this::refreshTargetContactsSpinner));
        recentExcludedSendersButton.setOnClickListener(v ->
                showRecentSendersPicker(PREF_EXCLUDED_CONTACTS, "Excluded Contacts", this::refreshExcludedContactsSpinner));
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
            appendToList(PREF_TARGET_CONTACTS, "Individual Contacts", name.trim(), this::refreshTargetContactsSpinner);
        } else {
            appendToList(PREF_EXCLUDED_CONTACTS, "Excluded Contacts", name.trim(), this::refreshExcludedContactsSpinner);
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
      * nothing to "type and forget to save". */
    private void appendToList(String prefKey, String listLabel, String name, Runnable afterAdd) {
        List<String> current = VibrationController.parseContacts(prefs.getString(prefKey, ""));
        for (String existing : current) {
            if (existing.equalsIgnoreCase(name)) {
                addLog("\\"" + name + "\\" is already in " + listLabel, "INFO");
                return;
            }
        }
        current.add(name);
        prefs.edit().putString(prefKey, VibrationController.joinWithCommas(current)).apply();
        addLog("Added \\"" + name + "\\" to " + listLabel, "INFO");
        afterAdd.run();
    }

    /** Offers a multi-select list of names pulled from WhatsApp senders/chats actually
      * observed on this device (see VibrationController.recordKnownSender), so you can
      * tap a real name instead of typing and guessing spelling. */
    private void showRecentSendersPicker(String prefKey, String listLabel, Runnable afterAdd) {
        List<String> known = VibrationController.getKnownSenders(this);
        if (known.isEmpty()) {
            addLog("No senders observed yet - they'll appear here once WhatsApp notifications arrive", "WARNING");
            return;
        }
        String[] items = known.toArray(new String[0]);
        boolean[] checked = new boolean[items.length];
        List<String> selected = new ArrayList<>();
        new AlertDialog.Builder(this)
                .setTitle("Select from recently seen senders")
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> {
                    if (isChecked) selected.add(items[which]);
                    else selected.remove(items[which]);
                })
                .setPositiveButton("Add", (dialog, which) -> {
                    for (String name : selected) appendToList(prefKey, listLabel, name, afterAdd);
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
                .setMessage("Remove \\"" + entry + "\\"?")
                .setPositiveButton("Remove", (dialog, which) -> {
                    current.remove(position);
                    prefs.edit().putString(prefKey, VibrationController.joinWithCommas(current)).apply();
                    addLog("Removed \\"" + entry + "\\" from " + listLabel, "INFO");
                    afterRemove.run();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Shared by all three dropdown lists - shows a placeholder row when the
      * underlying list is empty (Spinner always needs at least one item), and the
      * real entries in order otherwise. Uses spinner_item_dark.xml for both the
      * collapsed view and the dropdown rows so text stays readable against this
      * app's dark background regardless of the AppCompat Light theme's own
      * defaults. */
    private void refreshListSpinner(Spinner spinner, List<String> items) {
        List<String> spinnerItems = new ArrayList<>();
        if (items.isEmpty()) {
            spinnerItems.add("(none yet)");
        } else {
            spinnerItems.addAll(items);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item_dark, spinnerItems);
        adapter.setDropDownViewResource(R.layout.spinner_item_dark);
        spinner.setAdapter(adapter);
    }

    /** Setting a Spinner's adapter always fires onItemSelected once, even when done
      * programmatically - these three suppress-flags stop that from being
      * misread as the user tapping an entry to remove it. The flag clears via
      * spinner.post() rather than immediately after, so it stays up through the
      * selection callback the adapter change itself triggers. */
    private void refreshTargetContactsSpinner() {
        suppressTargetSpinnerCallback = true;
        refreshListSpinner(targetContactsSpinner, VibrationController.parseContacts(prefs.getString(PREF_TARGET_CONTACTS, "")));
        targetContactsSpinner.post(() -> suppressTargetSpinnerCallback = false);
        refreshMonitorSummary();
    }

    private void refreshExcludedContactsSpinner() {
        suppressExcludedSpinnerCallback = true;
        refreshListSpinner(excludedContactsSpinner, VibrationController.parseContacts(prefs.getString(PREF_EXCLUDED_CONTACTS, "")));
        excludedContactsSpinner.post(() -> suppressExcludedSpinnerCallback = false);
        refreshMonitorSummary();
    }

    private void refreshDowntimeCategoriesSpinner() {
        suppressCategorySpinnerCallback = true;
        refreshListSpinner(downtimeCategoriesSpinner, VibrationController.parseContacts(prefs.getString(PREF_DOWNTIME_CATEGORIES, "")));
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
            addLog("Target group set to: \\"" + group + "\\"", "INFO");
        }

        String patternRaw = vibrationPatternInput.getText().toString().trim();
        long[] pattern = VibrationController.parseVibrationPattern(patternRaw);
        if (pattern == null) {
            addLog("Invalid vibration pattern \\"" + patternRaw + "\\" - keeping previous pattern", "ERROR");
            vibrationPatternInput.setText(prefs.getString(PREF_VIBRATION_PATTERN, VibrationController.DEFAULT_PATTERN_STRING));
        } else {
            prefs.edit().putString(PREF_VIBRATION_PATTERN, patternRaw).apply();
            addLog("Vibration pattern set to: " + patternRaw, "INFO");
        }

        String alarmPatternRaw = alarmVibrationPatternInput.getText().toString().trim();
        long[] alarmPattern = VibrationController.parseVibrationPattern(alarmPatternRaw);
        if (alarmPattern == null) {
            addLog("Invalid alarm vibration pattern \\"" + alarmPatternRaw + "\\" - keeping previous pattern", "ERROR");
            alarmVibrationPatternInput.setText(prefs.getString(PREF_ALARM_VIBRATION_PATTERN, VibrationController.DEFAULT_ALARM_PATTERN_STRING));
        } else {
            prefs.edit().putString(PREF_ALARM_VIBRATION_PATTERN, alarmPatternRaw).apply();
            addLog("Alarm/reminder vibration pattern set to: " + alarmPatternRaw, "INFO");
        }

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
        addLog("Run started: \\"" + product + "\\" - Date: " + formatDate(startMillis) + ", Start time: "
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
                addLog("Ignoring invalid estimated duration \\"" + manualRaw + "\\"", "WARNING");
            }
        }
        String targetRaw = runTargetQtyInput.getText().toString().trim();
        if (targetRaw.isEmpty()) return null;
        try {
            double targetQty = Double.parseDouble(targetRaw);
            double historicalRate = VibrationController.getHistoricalAverageRate(this, product);
            if (targetQty > 0 && historicalRate > 0) return targetQty / historicalRate;
        } catch (NumberFormatException e) {
            addLog("Ignoring invalid target quantity \\"" + targetRaw + "\\"", "WARNING");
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

        addLog("Run finished: \\"" + product + "\\" - Date: " + formatDate(start) + ", Start: " + formatTimeOnly(start)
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
            runStatusText.setText("Run active: \\"" + product + "\\" - started " + formatDateTime(start)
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
                + "\\nIndividual contacts: " + contactCount
                + "\\nExcluded contacts: " + excludedCount);

        boolean runActive = prefs.getBoolean(PREF_RUN_ACTIVE, false);
        String runLine = runActive ? "Active - \\"" + prefs.getString(PREF_RUN_PRODUCT, "") + "\\"" : "None active";
        boolean downtimeActive = prefs.getBoolean(PREF_DOWNTIME_ACTIVE, false);
        String downtimeLine = downtimeActive ? "Active - " + prefs.getString(PREF_DOWNTIME_CATEGORY, "") : "None active";
        monitorProductionSummaryText.setText("Run: " + runLine
                + "\\nDowntime: " + downtimeLine
                + "\\nActual run time: " + computeActualRunTimeSummary());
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
        long minutes = (totalSeconds %% 3600) / 60;
        long seconds = totalSeconds %% 60;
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
        sb.append("Production Run Report\\n");
        sb.append("Product: ").append(run.product).append("\\n");
        sb.append("Date: ").append(formatDate(run.start)).append("\\n");
        sb.append("Start time: ").append(formatTimeOnly(run.start)).append("\\n");
        sb.append("Finish time: ").append(formatTimeOnly(run.end)).append("\\n");
        sb.append("Production time: ").append(VibrationController.formatOneDecimal(hours)).append(" h\\n");
        sb.append("Downtime during run: ").append(VibrationController.formatOneDecimal(downtimeDuringRunMinutes)).append(" min\\n");
        sb.append("Actual run time: ").append(VibrationController.formatOneDecimal(actualHours)).append(" h\\n");
        sb.append("Quantity: ").append(VibrationController.formatWholeKg(run.qtyKg)).append(" kg\\n");
        sb.append("Rate: ").append(VibrationController.formatOneDecimal(run.rateKgPerHour)).append(" kg/h");
        if (!comments.trim().isEmpty()) {
            sb.append("\\nComments: ").append(comments.trim());
        }
        return sb.toString();
    }

    private String buildDailyReportText(List<VibrationController.RunRecord> runs, double totalDowntimeMinutes, String comments) {
        StringBuilder sb = new StringBuilder();
        sb.append("Daily Report - ").append(formatDate(System.currentTimeMillis())).append("\\n");
        if (runs.isEmpty()) {
            sb.append("No production runs logged today\\n");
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
                        .append(" kg, ").append(VibrationController.formatOneDecimal(run.rateKgPerHour)).append(" kg/h\\n");
            }
            sb.append("Total production time: ").append(VibrationController.formatOneDecimal(totalHours)).append(" h\\n");
            double totalActualHours = Math.max(0, totalHours - totalDowntimeMinutes / 60.0);
            sb.append("Total actual run time: ").append(VibrationController.formatOneDecimal(totalActualHours)).append(" h\\n");
            sb.append("Total quantity: ").append(VibrationController.formatWholeKg(totalQty)).append(" kg\\n");
        }
        sb.append("Total downtime today: ").append(VibrationController.formatOneDecimal(totalDowntimeMinutes)).append(" min");
        if (!comments.trim().isEmpty()) {
            sb.append("\\nComments: ").append(comments.trim());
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
            for (String log : logs) sb.append(log).append("\\n");
            logText.setText(sb.toString());
        });
    }

    private void clearLogs() { logs.clear(); logText.setText(""); addLog("Logs cleared", "INFO"); }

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
''' % (self.package_name, self.main_activity)

        java_dir = self.output_dir / "app" / "src" / "main" / "java" / "com" / "whatsapp" / "vibrationmonitor"
        self._write_file_at(java_dir / (self.main_activity + ".java"), activity)
        print("  MainActivity.java created (real notification-access flow)")

    def create_service_classes(self):
        java_dir = self.output_dir / "app" / "src" / "main" / "java" / "com" / "whatsapp" / "vibrationmonitor"

        # VibrationController: single place that owns the Vibrator, the alert
        # notification (with Acknowledge action), and broadcasts log/status
        # updates to MainActivity if it's open.
        controller = '''package %s;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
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
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(%s.PREF_MONITORING_ENABLED, true);
    }

    public static String getTargetGroup(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(%s.PREF_TARGET_GROUP, "");
    }

    public static List<String> getTargetContacts(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        return parseContacts(prefs.getString(%s.PREF_TARGET_CONTACTS, ""));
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
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        return parseContacts(prefs.getString(%s.PREF_EXCLUDED_CONTACTS, ""));
    }

    /** Records a name seen in a WhatsApp notification (a sender or a chat title) so the
      * in-app "recently seen senders" picker has real names to offer, instead of making
      * the user type and guess exact spelling. Recorded regardless of whether monitoring
      * is paused or any target is configured yet. */
    public static synchronized void recordKnownSender(Context context, String name) {
        if (name == null || name.trim().isEmpty()) return;
        String trimmedName = name.trim();
        SharedPreferences prefs = context.getSharedPreferences(
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> known = new HashSet<>(prefs.getStringSet(%s.PREF_KNOWN_SENDERS, new HashSet<>()));
        for (String existing : known) {
            if (existing.equalsIgnoreCase(trimmedName)) return;
        }
        known.add(trimmedName);
        prefs.edit().putStringSet(%s.PREF_KNOWN_SENDERS, known).apply();
    }

    public static List<String> getKnownSenders(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        List<String> result = new ArrayList<>(prefs.getStringSet(%s.PREF_KNOWN_SENDERS, new HashSet<>()));
        Collections.sort(result, String.CASE_INSENSITIVE_ORDER);
        return result;
    }

    /** Stored as indexed keys (message_template_0, message_template_1, ...) rather
      * than one delimited string, so saved messages can contain commas, newlines, or
      * anything else without any escaping/splitting risk. */
    public static List<String> getMessageTemplates(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(%s.PREF_TEMPLATE_COUNT, 0);
        List<String> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String message = prefs.getString(%s.PREF_TEMPLATE_PREFIX + i, null);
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
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        int oldCount = prefs.getInt(%s.PREF_TEMPLATE_COUNT, 0);
        for (int i = 0; i < oldCount; i++) {
            editor.remove(%s.PREF_TEMPLATE_PREFIX + i);
        }
        for (int i = 0; i < templates.size(); i++) {
            editor.putString(%s.PREF_TEMPLATE_PREFIX + i, templates.get(i));
        }
        editor.putInt(%s.PREF_TEMPLATE_COUNT, templates.size());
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
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(contactNumberKey(name), phone.trim()).apply();
    }

    public static String getRememberedNumber(Context context, String name) {
        if (name == null || name.trim().isEmpty()) return null;
        SharedPreferences prefs = context.getSharedPreferences(
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(contactNumberKey(name), null);
    }

    private static String contactNumberKey(String name) {
        return "contact_number_" + name.trim().toLowerCase();
    }

    public static long[] getVibrationPattern(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        long[] pattern = parseVibrationPattern(prefs.getString(%s.PREF_VIBRATION_PATTERN, DEFAULT_PATTERN_STRING));
        return pattern != null ? pattern : parseVibrationPattern(DEFAULT_PATTERN_STRING);
    }

    public static long[] getAlarmVibrationPattern(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        long[] pattern = parseVibrationPattern(prefs.getString(%s.PREF_ALARM_VIBRATION_PATTERN, DEFAULT_ALARM_PATTERN_STRING));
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
        long frac = Math.abs(rounded %% 10);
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
        long minutes = (totalSeconds %% 3600) / 60;
        long seconds = totalSeconds %% 60;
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
            if (i > 0) sb.append("\\n");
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
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(%s.PREF_RUN_LOG_COUNT, 0);
        String prefix = %s.PREF_RUN_LOG_PREFIX + count;
        prefs.edit()
                .putString(prefix + "_product", product)
                .putLong(prefix + "_start", start)
                .putLong(prefix + "_end", end)
                .putFloat(prefix + "_qty", (float) qtyKg)
                .putFloat(prefix + "_rate", (float) rateKgPerHour)
                .putInt(%s.PREF_RUN_LOG_COUNT, count + 1)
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
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(%s.PREF_RUN_LOG_COUNT, 0);
        List<String> lines = new ArrayList<>();
        if (count == 0) return lines;
        lines.add(runHistoryRow("Product", "Qty", "Rate", "Date", "Start", "Finish"));
        for (int i = count - 1; i >= 0; i--) {
            String prefix = %s.PREF_RUN_LOG_PREFIX + i;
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
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(%s.PREF_RUN_LOG_COUNT, 0);
        double sum = 0;
        int matches = 0;
        for (int i = 0; i < count; i++) {
            String prefix = %s.PREF_RUN_LOG_PREFIX + i;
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
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(%s.PREF_DOWNTIME_LOG_COUNT, 0);
        String prefix = %s.PREF_DOWNTIME_LOG_PREFIX + count;
        prefs.edit()
                .putString(prefix + "_category", category)
                .putLong(prefix + "_start", start)
                .putLong(prefix + "_end", end)
                .putInt(%s.PREF_DOWNTIME_LOG_COUNT, count + 1)
                .apply();
    }

    public static List<String> getDowntimeHistoryLines(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(%s.PREF_DOWNTIME_LOG_COUNT, 0);
        List<String> lines = new ArrayList<>();
        for (int i = count - 1; i >= 0; i--) {
            String prefix = %s.PREF_DOWNTIME_LOG_PREFIX + i;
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
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(%s.PREF_RUN_LOG_COUNT, 0);
    }

    public static RunRecord getRunRecordAt(Context context, int index) {
        SharedPreferences prefs = context.getSharedPreferences(
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        String prefix = %s.PREF_RUN_LOG_PREFIX + index;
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
                %s.PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(%s.PREF_DOWNTIME_LOG_COUNT, 0);
        double totalMinutes = 0;
        for (int i = 0; i < count; i++) {
            String prefix = %s.PREF_DOWNTIME_LOG_PREFIX + i;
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
        SharedPreferences prefs = context.getSharedPreferences(%s.PREFS_NAME, Context.MODE_PRIVATE);
        if (prefs.getBoolean(%s.PREF_DOWNTIME_ACTIVE, false)) {
            long downtimeStart = prefs.getLong(%s.PREF_DOWNTIME_START_MILLIS, windowEnd);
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
        if (alertActive) return;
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

        showAlertNotification(context, sender, message);
        broadcastEvent(context, "Alert: " + sender + ": " + message, "WARNING", true);
        WhatsAppMonitorWidgetProvider.updateAllWidgets(context);
    }

    public static synchronized void acknowledgeAlert(Context context) {
        alertActive = false;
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
        SharedPreferences prefs = context.getSharedPreferences(%s.PREFS_NAME, Context.MODE_PRIVATE);
        boolean pausedForDowntime = prefs.getBoolean(%s.PREF_DOWNTIME_ACTIVE, false);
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

    private static void showAlertNotification(Context context, String sender, String message) {
        Intent ackIntent = new Intent(context, AcknowledgeReceiver.class);
        PendingIntent ackPendingIntent = PendingIntent.getBroadcast(
                context, 0, ackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // Tapping the notification body opens straight into Quick Reply for this
        // sender, rather than just bringing the app to the foreground.
        Intent replyIntent = new Intent(context, %s.class);
        replyIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        replyIntent.putExtra(%s.EXTRA_QUICK_REPLY_SENDER, sender);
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
''' % tuple([self.package_name] + [self.main_activity] * 58)
        self._write_file_at(java_dir / "VibrationController.java", controller)

        # AcknowledgeReceiver: handles the "Acknowledge" tap on the alert notification,
        # so the user can stop the vibration even without opening the app.
        receiver = '''package %s;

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
''' % self.package_name
        self._write_file_at(java_dir / "AcknowledgeReceiver.java", receiver)

        # LockScreenAlertActivity: drawn directly on top of the lock screen via the
        # notification's full-screen intent, so the message/alarm text and the
        # Acknowledge button are visible - and tappable - without unlocking the
        # phone first. Deliberately never calls requestDismissKeyguard() or anything
        # else that would unlock the device: it only draws over the lock screen,
        # the same way an incoming call or a real alarm clock does, and finishing
        # the activity (Acknowledge, or just the back gesture) returns to the still-
        # locked lock screen underneath.
        lock_screen_activity = '''package %s;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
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
      * hidden by default rather than gone. */
    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindow(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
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
''' % self.package_name
        self._write_file_at(java_dir / "LockScreenAlertActivity.java", lock_screen_activity)
        print("  LockScreenAlertActivity.java created (shows alerts over the lock screen)")

        # The real listener: Android calls onNotificationPosted() for every notification
        # posted on this device once the user grants "Notification access" in Settings.
        # We only look at notifications from the WhatsApp package(s) themselves - no
        # other app's data is read, and nothing is sent off the device.
        listener = '''package %s;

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
''' % self.package_name
        self._write_file_at(java_dir / "WhatsAppNotificationListener.java", listener)
        print("  WhatsAppNotificationListener.java, VibrationController.java, AcknowledgeReceiver.java created")

    def create_alarm_classes(self):
        java_dir = self.output_dir / "app" / "src" / "main" / "java" / "com" / "whatsapp" / "vibrationmonitor"

        # AlarmScheduler: schedules the three background alarms via AlarmManager
        # rather than a foreground service - these are infrequent, scheduled
        # point-in-time events, not continuous tracking, so a persistent service +
        # wake lock would be a heavier tool than the job calls for. Uses
        # setAndAllowWhileIdle (fires even under Doze) rather than the exact-alarm
        # API, since exact alarms need a separate "Alarms & reminders" grant in
        # system Settings on Android 12+ - too much friction for reminders that
        # don't need to fire to the second.
        scheduler = '''package %s;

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
''' % self.package_name
        self._write_file_at(java_dir / "AlarmScheduler.java", scheduler)

        # AlarmReceiver: handles the three alarms AlarmScheduler schedules. Each one
        # re-checks whether the run/downtime it belongs to is still active before
        # doing anything - if it was already stopped by the time the alarm fires (a
        # normal race, not a bug), it's a silent no-op rather than a stale alert.
        alarm_receiver = '''package %s;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null) return;
        SharedPreferences prefs = context.getSharedPreferences(%s.PREFS_NAME, Context.MODE_PRIVATE);

        if (AlarmScheduler.ACTION_RUN_CHECK.equals(action)) {
            if (!prefs.getBoolean(%s.PREF_RUN_ACTIVE, false)) return;
            String product = prefs.getString(%s.PREF_RUN_PRODUCT, "");
            long start = prefs.getLong(%s.PREF_RUN_START_MILLIS, System.currentTimeMillis());
            long elapsed = System.currentTimeMillis() - start;
            VibrationController.triggerAlarmNotification(context, VibrationController.RUN_CHECK_NOTIFICATION_ID,
                    "Run check due", "\\"" + product + "\\" - started " + VibrationController.formatHourMinute(start)
                            + " - elapsed " + VibrationController.formatElapsedTime(elapsed) + " - do the check");

        } else if (AlarmScheduler.ACTION_RUN_ESTIMATED_COMPLETE.equals(action)) {
            if (!prefs.getBoolean(%s.PREF_RUN_ACTIVE, false)) return;
            String product = prefs.getString(%s.PREF_RUN_PRODUCT, "");
            long start = prefs.getLong(%s.PREF_RUN_START_MILLIS, System.currentTimeMillis());
            long elapsed = System.currentTimeMillis() - start;
            VibrationController.triggerAlarmNotification(context, VibrationController.RUN_ESTIMATE_NOTIFICATION_ID,
                    "Estimated completion reached", "\\"" + product + "\\" - started " + VibrationController.formatHourMinute(start)
                            + " - elapsed " + VibrationController.formatElapsedTime(elapsed) + " - should be finishing around now");

        } else if (AlarmScheduler.ACTION_DOWNTIME_REMINDER.equals(action)) {
            if (!prefs.getBoolean(%s.PREF_DOWNTIME_ACTIVE, false)) return;
            String category = prefs.getString(%s.PREF_DOWNTIME_CATEGORY, "");
            long start = prefs.getLong(%s.PREF_DOWNTIME_START_MILLIS, System.currentTimeMillis());
            long minutes = (System.currentTimeMillis() - start) / 60000;
            VibrationController.triggerAlarmNotification(context, VibrationController.DOWNTIME_NOTIFICATION_ID,
                    "Downtime still running", category + " - " + minutes + " min elapsed");
            AlarmScheduler.scheduleDowntimeReminder(context);
        }
    }
}
''' % tuple([self.package_name] + [self.main_activity] * 10)
        self._write_file_at(java_dir / "AlarmReceiver.java", alarm_receiver)
        print("  AlarmScheduler.java, AlarmReceiver.java created")

    def create_widget(self):
        java_dir = self.output_dir / "app" / "src" / "main" / "java" / "com" / "whatsapp" / "vibrationmonitor"

        widget_layout = '''<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/widgetRoot"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="12dp"
    android:background="#1a1a1a">

    <TextView
        android:id="@+id/widgetStatusText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Status: Listening"
        android:textColor="#00c853"
        android:textStyle="bold"
        android:textSize="14sp" />

    <TextView
        android:id="@+id/widgetGroupText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Group: (not set)"
        android:textColor="#cccccc"
        android:textSize="12sp"
        android:maxLines="2"
        android:ellipsize="end"
        android:layout_marginTop="2dp" />

    <TextView
        android:id="@+id/widgetContactsText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Contacts: (none)"
        android:textColor="#cccccc"
        android:textSize="12sp"
        android:maxLines="2"
        android:ellipsize="end"
        android:layout_marginTop="2dp" />

    <Button
        android:id="@+id/widgetAckButton"
        android:layout_width="match_parent"
        android:layout_height="36dp"
        android:layout_marginTop="6dp"
        android:text="Acknowledge"
        android:textColor="#ffffff"
        android:textAllCaps="false"
        android:backgroundTint="#ff9100"
        android:visibility="gone" />

</LinearLayout>
'''
        self._write_file("app/src/main/res/layout/widget_status.xml", widget_layout)

        widget_info = '''<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="180dp"
    android:minHeight="120dp"
    android:updatePeriodMillis="1800000"
    android:initialLayout="@layout/widget_status"
    android:previewImage="@drawable/ic_launcher"
    android:widgetCategory="home_screen"
    android:resizeMode="horizontal|vertical" />
'''
        self._write_file("app/src/main/res/xml/widget_info.xml", widget_info)

        # Home-screen widget: shows current status at a glance (Listening / Paused /
        # Alert active + which group is targeted) without needing to open the app.
        # The Acknowledge button only appears while an alert is actually firing, so
        # day-to-day it's purely informational - tap the widget body to open the app
        # for the occasional times you do need to interact (change group, pause, etc).
        widget_provider = '''package %s;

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

        SharedPreferences prefs = context.getSharedPreferences(%s.PREFS_NAME, Context.MODE_PRIVATE);
        boolean monitoring = prefs.getBoolean(%s.PREF_MONITORING_ENABLED, true);
        String group = prefs.getString(%s.PREF_TARGET_GROUP, "");
        List<String> contacts = VibrationController.getTargetContacts(context);
        boolean alerting = VibrationController.isAlertActive();

        String statusLabel;
        if (alerting) {
            statusLabel = "\\uD83D\\uDD34 ALERT ACTIVE";
        } else if (!monitoring) {
            statusLabel = "\\u23F8 Paused";
        } else if (group.trim().isEmpty() && contacts.isEmpty()) {
            statusLabel = "\\u26A0 Nothing configured";
        } else {
            statusLabel = "\\uD83D\\uDFE2 Listening";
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
        Intent openIntent = new Intent(context, %s.class);
        PendingIntent openPendingIntent = PendingIntent.getActivity(
                context, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widgetRoot, openPendingIntent);

        mgr.updateAppWidget(widgetId, views);
    }
}
''' % (self.package_name, self.main_activity, self.main_activity, self.main_activity, self.main_activity)
        self._write_file_at(java_dir / "WhatsAppMonitorWidgetProvider.java", widget_provider)
        print("  Home-screen widget created (widget_status.xml, widget_info.xml, WhatsAppMonitorWidgetProvider.java)")

    def create_layouts(self):
        # Six tabs (Monitor/Setup/Run/Downtime/Message/Log), each its own ScrollView
        # inside a shared FrameLayout - only the active tab's ScrollView is VISIBLE,
        # the rest are GONE (not INVISIBLE, so they take no layout space) and
        # MainActivity.switchTab() toggles between them. This replaced an earlier
        # single continuous scroll: once Production Run and Downtime were added on
        # top of Setup, Message, and Log, one page got too long to navigate
        # comfortably. The Message panel keeps the id "scrollView" (reused by
        # MainActivity as its scroll reference for Quick Reply - see
        # handleQuickReplyIntent), since it's the one panel that still needs
        # programmatic scroll-to-bottom behavior.
        layout = '''<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:background="#1a1a1a">

<FrameLayout
    android:layout_width="match_parent"
    android:layout_height="0dp"
    android:layout_weight="1">

<ScrollView
    android:id="@+id/panelMonitor"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true"
    android:background="#1a1a1a">

<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="16dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="WhatsApp Monitor"
        android:textSize="28sp"
        android:textColor="#00c853"
        android:gravity="center"
        android:layout_marginBottom="16dp"
        android:textStyle="bold" />

    <TextView
        android:id="@+id/statusText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Status: Ready"
        android:textSize="18sp"
        android:textColor="#ffffff"
        android:gravity="center"
        android:padding="12dp"
        android:background="#2a2a2a"
        android:layout_marginBottom="12dp"
        android:textStyle="bold" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="8dp">

        <Button
            android:id="@+id/startButton"
            android:layout_width="0dp"
            android:layout_height="56dp"
            android:layout_weight="1"
            android:text="Start"
            android:textColor="#ffffff"
            android:backgroundTint="#00c853"
            android:layout_marginEnd="4dp"
            android:textSize="16sp" />

        <Button
            android:id="@+id/stopButton"
            android:layout_width="0dp"
            android:layout_height="56dp"
            android:layout_weight="1"
            android:text="Stop"
            android:textColor="#ffffff"
            android:backgroundTint="#ff1744"
            android:layout_marginStart="4dp"
            android:enabled="false"
            android:textSize="16sp" />

    </LinearLayout>

    <Button
        android:id="@+id/acknowledgeButton"
        android:layout_width="match_parent"
        android:layout_height="56dp"
        android:text="Acknowledge"
        android:textColor="#ffffff"
        android:backgroundTint="#ff9100"
        android:layout_marginBottom="16dp"
        android:textSize="16sp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Messaging"
        android:textColor="#cccccc"
        android:textSize="13sp"
        android:layout_marginBottom="4dp" />

    <TextView
        android:id="@+id/monitorMessagingSummaryText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Loading..."
        android:textColor="#ffffff"
        android:textSize="13sp"
        android:padding="10dp"
        android:background="#2a2a2a"
        android:lineSpacingExtra="3dp"
        android:layout_marginBottom="10dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Production"
        android:textColor="#cccccc"
        android:textSize="13sp"
        android:layout_marginBottom="4dp" />

    <TextView
        android:id="@+id/monitorProductionSummaryText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Loading..."
        android:textColor="#ffffff"
        android:textSize="13sp"
        android:padding="10dp"
        android:background="#2a2a2a"
        android:lineSpacingExtra="3dp" />

</LinearLayout>
</ScrollView>

<ScrollView
    android:id="@+id/panelSetup"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true"
    android:background="#1a1a1a"
    android:visibility="gone">

<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="16dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Setup"
        android:textSize="18sp"
        android:textColor="#00c853"
        android:textStyle="bold"
        android:layout_marginBottom="8dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Target Group Chat Name"
        android:textColor="#cccccc"
        android:textSize="14sp"
        android:layout_marginBottom="4dp" />

    <EditText
        android:id="@+id/targetGroupInput"
        android:layout_width="match_parent"
        android:layout_height="48dp"
        android:hint="Exact group name as shown by WhatsApp"
        android:textColor="#ffffff"
        android:textColorHint="#888888"
        android:background="#2a2a2a"
        android:padding="8dp"
        android:singleLine="true"
        android:layout_marginBottom="12dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Individual Contacts (matches inside or outside the target group)"
        android:textColor="#cccccc"
        android:textSize="14sp"
        android:layout_marginBottom="4dp" />

    <Spinner
        android:id="@+id/targetContactsSpinner"
        android:layout_width="match_parent"
        android:layout_height="44dp"
        android:background="#2a2a2a"
        android:popupBackground="#2a2a2a"
        android:layout_marginBottom="4dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Tap an entry above to remove it"
        android:textColor="#888888"
        android:textSize="10sp"
        android:layout_marginBottom="8dp" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="12dp">

        <Button
            android:id="@+id/pickTargetContactButton"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:text="Pick"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="12sp"
            android:backgroundTint="#5c6bc0"
            android:layout_marginEnd="3dp" />

        <Button
            android:id="@+id/recentTargetSendersButton"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:text="Recent"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="12sp"
            android:backgroundTint="#5c6bc0"
            android:layout_marginStart="3dp" />

    </LinearLayout>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Excluded Contacts (never alert for these, even in the target group)"
        android:textColor="#cccccc"
        android:textSize="14sp"
        android:layout_marginBottom="4dp" />

    <Spinner
        android:id="@+id/excludedContactsSpinner"
        android:layout_width="match_parent"
        android:layout_height="44dp"
        android:background="#2a2a2a"
        android:popupBackground="#2a2a2a"
        android:layout_marginBottom="4dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Tap an entry above to remove it"
        android:textColor="#888888"
        android:textSize="10sp"
        android:layout_marginBottom="8dp" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="12dp">

        <Button
            android:id="@+id/pickExcludedContactButton"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:text="Pick"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="12sp"
            android:backgroundTint="#795548"
            android:layout_marginEnd="3dp" />

        <Button
            android:id="@+id/recentExcludedSendersButton"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:text="Recent"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="12sp"
            android:backgroundTint="#795548"
            android:layout_marginStart="3dp" />

    </LinearLayout>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Vibration Pattern (ms, comma-separated: delay,on,off,on,off...)"
        android:textColor="#cccccc"
        android:textSize="14sp"
        android:layout_marginBottom="4dp" />

    <EditText
        android:id="@+id/vibrationPatternInput"
        android:layout_width="match_parent"
        android:layout_height="48dp"
        android:hint="0,800,400"
        android:textColor="#ffffff"
        android:textColorHint="#888888"
        android:background="#2a2a2a"
        android:padding="8dp"
        android:singleLine="true"
        android:layout_marginBottom="12dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Alarm/Reminder Vibration Pattern (run checks, downtime reminders - kept distinct from the message pattern above so you can tell them apart by feel)"
        android:textColor="#cccccc"
        android:textSize="14sp"
        android:layout_marginBottom="4dp" />

    <EditText
        android:id="@+id/alarmVibrationPatternInput"
        android:layout_width="match_parent"
        android:layout_height="48dp"
        android:hint="0,400,200,400,1500"
        android:textColor="#ffffff"
        android:textColorHint="#888888"
        android:background="#2a2a2a"
        android:padding="8dp"
        android:singleLine="true"
        android:layout_marginBottom="8dp" />

    <Button
        android:id="@+id/saveSettingsButton"
        android:layout_width="match_parent"
        android:layout_height="48dp"
        android:text="Save Settings"
        android:textColor="#ffffff"
        android:textAllCaps="false"
        android:backgroundTint="#00c853"
        android:layout_marginBottom="12dp" />

    <Button
        android:id="@+id/notificationAccessButton"
        android:layout_width="match_parent"
        android:layout_height="48dp"
        android:text="Enable Notification Access"
        android:textColor="#ffffff"
        android:textAllCaps="false"
        android:backgroundTint="#5c6bc0"
        android:layout_marginBottom="12dp"
        android:textSize="14sp" />

    <Button
        android:id="@+id/batteryOptimizationButton"
        android:layout_width="match_parent"
        android:layout_height="48dp"
        android:text="Disable Battery Optimization"
        android:textColor="#ffffff"
        android:textAllCaps="false"
        android:backgroundTint="#5c6bc0"
        android:layout_marginBottom="12dp"
        android:textSize="14sp" />

</LinearLayout>
</ScrollView>

<ScrollView
    android:id="@+id/scrollView"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true"
    android:background="#1a1a1a"
    android:visibility="gone">

<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="16dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Send a Message"
        android:textSize="18sp"
        android:textColor="#00c853"
        android:textStyle="bold"
        android:layout_marginBottom="8dp" />

    <TextView
        android:id="@+id/recipientText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Recipient: (none selected)"
        android:textColor="#cccccc"
        android:textSize="13sp"
        android:layout_marginBottom="4dp" />

    <Button
        android:id="@+id/pickRecipientButton"
        android:layout_width="match_parent"
        android:layout_height="44dp"
        android:text="Pick Recipient"
        android:textColor="#ffffff"
        android:textAllCaps="false"
        android:textSize="13sp"
        android:backgroundTint="#5c6bc0"
        android:layout_marginBottom="8dp" />

    <EditText
        android:id="@+id/messageComposeInput"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:minLines="3"
        android:hint="Type a message..."
        android:textColor="#ffffff"
        android:textColorHint="#888888"
        android:background="#2a2a2a"
        android:padding="8dp"
        android:layout_marginBottom="8dp" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="8dp">

        <Button
            android:id="@+id/sendMessageButton"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:text="Send via WhatsApp"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="13sp"
            android:backgroundTint="#00c853"
            android:layout_marginEnd="4dp" />

        <Button
            android:id="@+id/saveTemplateButton"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:text="Save as Template"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="13sp"
            android:backgroundTint="#ff9100"
            android:layout_marginStart="4dp" />

    </LinearLayout>

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="12dp">

        <Button
            android:id="@+id/useTemplateButton"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:text="Use Saved Message"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="13sp"
            android:backgroundTint="#5c6bc0"
            android:layout_marginEnd="4dp" />

        <Button
            android:id="@+id/manageTemplatesButton"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:text="Manage Saved"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="13sp"
            android:backgroundTint="#795548"
            android:layout_marginStart="4dp" />

    </LinearLayout>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Production Reports"
        android:textSize="18sp"
        android:textColor="#00c853"
        android:textStyle="bold"
        android:layout_marginTop="4dp"
        android:layout_marginBottom="8dp" />

    <TextView
        android:id="@+id/reportRecipientsText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Report recipients: (none chosen)"
        android:textColor="#cccccc"
        android:textSize="13sp"
        android:layout_marginBottom="4dp" />

    <Button
        android:id="@+id/chooseReportRecipientsButton"
        android:layout_width="match_parent"
        android:layout_height="44dp"
        android:text="Choose Report Recipients"
        android:textColor="#ffffff"
        android:textAllCaps="false"
        android:textSize="13sp"
        android:backgroundTint="#5c6bc0"
        android:layout_marginBottom="8dp" />

    <EditText
        android:id="@+id/reportCommentsInput"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:minLines="2"
        android:hint="Other comments (optional)..."
        android:textColor="#ffffff"
        android:textColorHint="#888888"
        android:background="#2a2a2a"
        android:padding="8dp"
        android:layout_marginBottom="8dp" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="8dp">

        <Button
            android:id="@+id/sendRunReportButton"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:text="Send Run Report"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="12sp"
            android:backgroundTint="#00c853"
            android:layout_marginEnd="4dp" />

        <Button
            android:id="@+id/sendPastRunReportButton"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:text="Send Past Run"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="12sp"
            android:backgroundTint="#5c6bc0"
            android:layout_marginStart="4dp" />

    </LinearLayout>

    <Button
        android:id="@+id/sendDailyReportButton"
        android:layout_width="match_parent"
        android:layout_height="44dp"
        android:text="Send Daily Report"
        android:textColor="#ffffff"
        android:textAllCaps="false"
        android:textSize="13sp"
        android:backgroundTint="#ff9100"
        android:layout_marginBottom="8dp" />

    <TextView
        android:id="@+id/reportQueueStatusText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Report queue: empty"
        android:textColor="#cccccc"
        android:textSize="12sp"
        android:layout_marginBottom="4dp" />

    <Button
        android:id="@+id/continueSendingReportButton"
        android:layout_width="match_parent"
        android:layout_height="44dp"
        android:text="Continue Sending"
        android:textColor="#ffffff"
        android:textAllCaps="false"
        android:textSize="13sp"
        android:backgroundTint="#00c853"
        android:enabled="false"
        android:layout_marginBottom="12dp" />

</LinearLayout>
</ScrollView>

<ScrollView
    android:id="@+id/panelRun"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true"
    android:background="#1a1a1a"
    android:visibility="gone">

<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="16dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Production Run"
        android:textSize="18sp"
        android:textColor="#00c853"
        android:textStyle="bold"
        android:layout_marginTop="4dp"
        android:layout_marginBottom="8dp" />

    <TextView
        android:id="@+id/runStatusText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="No run active"
        android:textColor="#ffffff"
        android:textSize="13sp"
        android:padding="10dp"
        android:background="#2a2a2a"
        android:layout_marginBottom="10dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Product Description"
        android:textColor="#cccccc"
        android:textSize="13sp"
        android:layout_marginBottom="4dp" />

    <EditText
        android:id="@+id/runProductInput"
        android:layout_width="match_parent"
        android:layout_height="48dp"
        android:hint="e.g. Product A - Blue 25kg bags"
        android:textColor="#ffffff"
        android:textColorHint="#888888"
        android:background="#2a2a2a"
        android:padding="8dp"
        android:singleLine="true"
        android:layout_marginBottom="8dp" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="10dp">

        <LinearLayout
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:orientation="vertical"
            android:layout_marginEnd="4dp">

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:text="Target Qty (kg)"
                android:textColor="#cccccc"
                android:textSize="11sp"
                android:layout_marginBottom="4dp" />

            <EditText
                android:id="@+id/runTargetQtyInput"
                android:layout_width="match_parent"
                android:layout_height="44dp"
                android:hint="optional"
                android:inputType="numberDecimal"
                android:textColor="#ffffff"
                android:textColorHint="#888888"
                android:background="#2a2a2a"
                android:padding="8dp"
                android:singleLine="true" />

        </LinearLayout>

        <LinearLayout
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:orientation="vertical"
            android:layout_marginStart="4dp">

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:text="Est. Duration (h)"
                android:textColor="#cccccc"
                android:textSize="11sp"
                android:layout_marginBottom="4dp" />

            <EditText
                android:id="@+id/runEstimatedHoursInput"
                android:layout_width="match_parent"
                android:layout_height="44dp"
                android:hint="manual override"
                android:inputType="numberDecimal"
                android:textColor="#ffffff"
                android:textColorHint="#888888"
                android:background="#2a2a2a"
                android:padding="8dp"
                android:singleLine="true" />

        </LinearLayout>

    </LinearLayout>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Target Qty is only used to derive an estimated-completion alarm once this exact product has run before; Est. Duration always wins if you fill it in yourself."
        android:textColor="#888888"
        android:textSize="10sp"
        android:layout_marginBottom="10dp" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="10dp">

        <Button
            android:id="@+id/startRunButton"
            android:layout_width="0dp"
            android:layout_height="52dp"
            android:layout_weight="1"
            android:text="Start Run"
            android:textColor="#ffffff"
            android:backgroundTint="#00c853"
            android:layout_marginEnd="4dp"
            android:textSize="14sp" />

        <Button
            android:id="@+id/stopRunButton"
            android:layout_width="0dp"
            android:layout_height="52dp"
            android:layout_weight="1"
            android:text="Stop Run"
            android:textColor="#ffffff"
            android:backgroundTint="#ff1744"
            android:layout_marginStart="4dp"
            android:enabled="false"
            android:textSize="14sp" />

    </LinearLayout>

    <TextView
        android:id="@+id/actualRunTimeText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Actual run time: N/A - no run active"
        android:textColor="#ffffff"
        android:textSize="13sp"
        android:padding="10dp"
        android:background="#2a2a2a"
        android:layout_marginBottom="10dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Final Quantity (kg) - enter before tapping Stop Run"
        android:textColor="#cccccc"
        android:textSize="13sp"
        android:layout_marginBottom="4dp" />

    <EditText
        android:id="@+id/runFinalQtyInput"
        android:layout_width="match_parent"
        android:layout_height="48dp"
        android:hint="e.g. 480"
        android:inputType="numberDecimal"
        android:textColor="#ffffff"
        android:textColorHint="#888888"
        android:background="#2a2a2a"
        android:padding="8dp"
        android:singleLine="true"
        android:layout_marginBottom="10dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Run History"
        android:textColor="#cccccc"
        android:textSize="13sp"
        android:layout_marginBottom="4dp" />

    <HorizontalScrollView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:fillViewport="true"
        android:layout_marginBottom="4dp">

        <TextView
            android:id="@+id/runHistoryText"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="No runs logged yet"
            android:textColor="#aaaaaa"
            android:textSize="12sp"
            android:fontFamily="monospace"
            android:lineSpacingExtra="2dp"
            android:background="#2a2a2a"
            android:padding="8dp"
            android:scrollHorizontally="true" />

    </HorizontalScrollView>

</LinearLayout>
</ScrollView>

<ScrollView
    android:id="@+id/panelDowntime"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true"
    android:background="#1a1a1a"
    android:visibility="gone">

<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="16dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Downtime"
        android:textSize="18sp"
        android:textColor="#00c853"
        android:textStyle="bold"
        android:layout_marginBottom="8dp" />

    <TextView
        android:id="@+id/downtimeStatusText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="No downtime active"
        android:textColor="#ffffff"
        android:textSize="13sp"
        android:padding="10dp"
        android:background="#2a2a2a"
        android:layout_marginBottom="10dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Downtime Categories"
        android:textColor="#cccccc"
        android:textSize="13sp"
        android:layout_marginBottom="4dp" />

    <Spinner
        android:id="@+id/downtimeCategoriesSpinner"
        android:layout_width="match_parent"
        android:layout_height="44dp"
        android:background="#2a2a2a"
        android:popupBackground="#2a2a2a"
        android:layout_marginBottom="4dp" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Tap an entry above to remove it"
        android:textColor="#888888"
        android:textSize="10sp"
        android:layout_marginBottom="8dp" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="10dp">

        <EditText
            android:id="@+id/downtimeCategoryAddInput"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1"
            android:hint="e.g. Changeover"
            android:textColor="#ffffff"
            android:textColorHint="#888888"
            android:background="#2a2a2a"
            android:padding="8dp"
            android:singleLine="true"
            android:layout_marginEnd="8dp" />

        <Button
            android:id="@+id/addDowntimeCategoryButton"
            android:layout_width="wrap_content"
            android:layout_height="44dp"
            android:text="Add"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="12sp"
            android:backgroundTint="#00c853"
            android:paddingStart="20dp"
            android:paddingEnd="20dp" />

    </LinearLayout>

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="10dp">

        <Button
            android:id="@+id/startDowntimeButton"
            android:layout_width="0dp"
            android:layout_height="52dp"
            android:layout_weight="1"
            android:text="Start Downtime"
            android:textColor="#ffffff"
            android:backgroundTint="#ff9100"
            android:layout_marginEnd="4dp"
            android:textSize="13sp" />

        <Button
            android:id="@+id/stopDowntimeButton"
            android:layout_width="0dp"
            android:layout_height="52dp"
            android:layout_weight="1"
            android:text="Stop Downtime"
            android:textColor="#ffffff"
            android:backgroundTint="#ff1744"
            android:layout_marginStart="4dp"
            android:enabled="false"
            android:textSize="13sp" />

    </LinearLayout>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Downtime History"
        android:textColor="#cccccc"
        android:textSize="13sp"
        android:layout_marginBottom="4dp" />

    <TextView
        android:id="@+id/downtimeHistoryText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="No downtime logged yet"
        android:textColor="#aaaaaa"
        android:textSize="12sp"
        android:fontFamily="monospace"
        android:lineSpacingExtra="2dp"
        android:background="#2a2a2a"
        android:padding="8dp"
        android:layout_marginBottom="4dp" />

</LinearLayout>
</ScrollView>

<ScrollView
    android:id="@+id/panelLog"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true"
    android:background="#1a1a1a"
    android:visibility="gone">

<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="16dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:gravity="center_vertical"
        android:layout_marginBottom="8dp">

        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="Diagnostic Log"
            android:textColor="#cccccc"
            android:textSize="14sp" />

        <Button
            android:id="@+id/clearLogButton"
            android:layout_width="wrap_content"
            android:layout_height="40dp"
            android:text="Clear"
            android:textColor="#ffffff"
            android:textAllCaps="false"
            android:textSize="12sp"
            android:backgroundTint="#c62828"
            android:paddingStart="16dp"
            android:paddingEnd="16dp" />

    </LinearLayout>

    <TextView
        android:id="@+id/logText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Log initialized..."
        android:textColor="#aaaaaa"
        android:textSize="12sp"
        android:fontFamily="monospace"
        android:lineSpacingExtra="2dp"
        android:background="#2a2a2a"
        android:padding="8dp" />

</LinearLayout>
</ScrollView>

</FrameLayout>

<LinearLayout
    android:id="@+id/navBar"
    android:layout_width="match_parent"
    android:layout_height="64dp"
    android:orientation="horizontal"
    android:background="#111111">

    <TextView
        android:id="@+id/navMonitorButton"
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_weight="1"
        android:gravity="center"
        android:text="&#9679;&#10;MONITOR"
        android:textSize="9sp"
        android:textStyle="bold"
        android:textColor="#00c853"
        android:clickable="true"
        android:focusable="true"
        android:background="?attr/selectableItemBackground" />

    <TextView
        android:id="@+id/navSetupButton"
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_weight="1"
        android:gravity="center"
        android:text="&#9881;&#10;SETUP"
        android:textSize="9sp"
        android:textStyle="bold"
        android:textColor="#777777"
        android:clickable="true"
        android:focusable="true"
        android:background="?attr/selectableItemBackground" />

    <TextView
        android:id="@+id/navRunButton"
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_weight="1"
        android:gravity="center"
        android:text="&#9654;&#10;RUN"
        android:textSize="9sp"
        android:textStyle="bold"
        android:textColor="#777777"
        android:clickable="true"
        android:focusable="true"
        android:background="?attr/selectableItemBackground" />

    <TextView
        android:id="@+id/navDowntimeButton"
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_weight="1"
        android:gravity="center"
        android:text="&#9208;&#10;DOWNTIME"
        android:textSize="9sp"
        android:textStyle="bold"
        android:textColor="#777777"
        android:clickable="true"
        android:focusable="true"
        android:background="?attr/selectableItemBackground" />

    <TextView
        android:id="@+id/navMessageButton"
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_weight="1"
        android:gravity="center"
        android:text="&#9993;&#10;MSG"
        android:textSize="9sp"
        android:textStyle="bold"
        android:textColor="#777777"
        android:clickable="true"
        android:focusable="true"
        android:background="?attr/selectableItemBackground" />

    <TextView
        android:id="@+id/navLogButton"
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_weight="1"
        android:gravity="center"
        android:text="&#9636;&#10;LOG"
        android:textSize="9sp"
        android:textStyle="bold"
        android:textColor="#777777"
        android:clickable="true"
        android:focusable="true"
        android:background="?attr/selectableItemBackground" />

</LinearLayout>

</LinearLayout>
'''
        self._write_file("app/src/main/res/layout/activity_main.xml", layout)
        print("  activity_main.xml created")

        # The app's AppCompat theme is Light, but everything on screen is dark - the
        # default Spinner item/dropdown styling follows the theme (dark text), which
        # would be unreadable against this app's dark background and popup. This one
        # small custom layout (used for both the collapsed view and the dropdown
        # rows) forces white-on-dark instead of trusting the theme default.
        spinner_item_layout = '''<?xml version="1.0" encoding="utf-8"?>
<TextView xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@android:id/text1"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:textColor="#ffffff"
    android:textSize="13sp"
    android:padding="10dp"
    android:background="#2a2a2a" />
'''
        self._write_file("app/src/main/res/layout/spinner_item_dark.xml", spinner_item_layout)
        print("  spinner_item_dark.xml created")

        # Full-screen lock-screen alert: title, message/alarm text, and a single
        # big Acknowledge button - nothing else, since it needs to be readable and
        # tappable at a glance without unlocking.
        lock_screen_layout = '''<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:gravity="center"
    android:background="#1a1a1a"
    android:padding="28dp">

    <TextView
        android:id="@+id/lockAlertTitle"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:textColor="#ffffff"
        android:textSize="24sp"
        android:textStyle="bold"
        android:gravity="center"
        android:layout_marginBottom="16dp" />

    <TextView
        android:id="@+id/lockAlertText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:textColor="#cccccc"
        android:textSize="18sp"
        android:gravity="center"
        android:layout_marginBottom="20dp" />

    <!-- Whatever's currently running on the shop floor, shown alongside
         whichever alert fired - hidden entirely when nothing is active, so a
         plain message alert with no run/downtime going doesn't show two empty
         boxes. Same green/red and the same live chronometer as the lock
         screen's own ongoing status notifications, so this always matches
         what's shown there. -->
    <LinearLayout
        android:id="@+id/lockAlertRunRow"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:background="#1f1f1f"
        android:padding="10dp"
        android:layout_marginBottom="10dp"
        android:visibility="gone">

        <TextView
            android:id="@+id/lockAlertRunLabel"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:textColor="#00c853"
            android:textSize="12sp"
            android:textStyle="bold"
            android:gravity="center"
            android:maxLines="1"
            android:ellipsize="end" />

        <Chronometer
            android:id="@+id/lockAlertRunChronometer"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:textColor="#00c853"
            android:textSize="22sp"
            android:textStyle="bold"
            android:gravity="center" />

    </LinearLayout>

    <LinearLayout
        android:id="@+id/lockAlertDowntimeRow"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:background="#1f1f1f"
        android:padding="10dp"
        android:layout_marginBottom="20dp"
        android:visibility="gone">

        <TextView
            android:id="@+id/lockAlertDowntimeLabel"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:textColor="#ff1744"
            android:textSize="12sp"
            android:textStyle="bold"
            android:gravity="center"
            android:maxLines="1"
            android:ellipsize="end" />

        <Chronometer
            android:id="@+id/lockAlertDowntimeChronometer"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:textColor="#ff1744"
            android:textSize="22sp"
            android:textStyle="bold"
            android:gravity="center" />

    </LinearLayout>

    <Button
        android:id="@+id/lockAlertAcknowledgeButton"
        android:layout_width="match_parent"
        android:layout_height="64dp"
        android:text="Hold to Acknowledge"
        android:textColor="#ffffff"
        android:textSize="18sp"
        android:backgroundTint="#ff9100" />

</LinearLayout>
'''
        self._write_file("app/src/main/res/layout/activity_lock_screen_alert.xml", lock_screen_layout)
        print("  activity_lock_screen_alert.xml created")

        # Custom content view for the Run/Downtime status notifications - a plain
        # NotificationCompat.Builder can't have its text recolored (the system
        # picks that), so green-for-run / red-for-downtime needs its own
        # RemoteViews layout. Title + a large Chronometer, both tinted at
        # runtime via RemoteViews.setTextColor(); DecoratedCustomViewStyle
        # wraps this in the system's usual notification chrome (app name,
        # timestamp, expand affordance) rather than replacing it outright.
        notification_status_layout = '''<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:background="#1a1a1a"
    android:padding="12dp">

    <TextView
        android:id="@+id/statusTitle"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:textSize="13sp"
        android:textStyle="bold"
        android:maxLines="1"
        android:ellipsize="end" />

    <TextView
        android:id="@+id/statusSubtitle"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:textSize="11sp"
        android:textColor="#999999"
        android:maxLines="1"
        android:ellipsize="end"
        android:layout_marginTop="1dp" />

    <Chronometer
        android:id="@+id/statusChronometer"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:textSize="22sp"
        android:textStyle="bold"
        android:layout_marginTop="3dp" />

</LinearLayout>
'''
        self._write_file("app/src/main/res/layout/notification_status.xml", notification_status_layout)
        print("  notification_status.xml created")

    def create_python_scripts(self):
        main_py = '''"""
This module is initialized via Chaquopy when the app starts / the
notification listener connects. Group-name matching itself is decided
directly in Java (see WhatsAppNotificationListener.java) for reliability,
since that's the one check that must never silently fail. This file is
kept as a place to add extra logic later (e.g. per-sender filtering,
custom notification formatting) if you want it.
"""

DEFAULT_KEYWORDS = ["urgent", "important", "alert", "emergency", "asap"]


def is_important(text, keywords=None):
    """Optional helper: return True if any keyword appears in the given text.
    Not currently used by the group-chat matching flow, but left available."""
    if not text:
        return False
    kw_list = keywords if keywords else DEFAULT_KEYWORDS
    lowered = text.lower()
    return any(kw.lower() in lowered for kw in kw_list)
'''
        self._write_file("app/src/main/python/main.py", main_py)
        self._write_file("app/src/main/python/__init__.py", "# Python package")
        print("  Python scripts created")
    
    def create_resources(self):
        strings = '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <string name="app_name">%s</string>\n</resources>\n' % self.app_name
        self._write_file("app/src/main/res/values/strings.xml", strings)
        
        colors = '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <color name="colorPrimary">#6200EE</color>\n    <color name="colorPrimaryDark">#3700B3</color>\n    <color name="colorAccent">#03DAC6</color>\n</resources>\n'
        self._write_file("app/src/main/res/values/colors.xml", colors)
        
        themes = '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <style name="Theme.AppCompat.NoActionBar" parent="Theme.AppCompat.Light.NoActionBar">\n        <item name="colorPrimary">@color/colorPrimary</item>\n        <item name="colorPrimaryDark">@color/colorPrimaryDark</item>\n        <item name="colorAccent">@color/colorAccent</item>\n    </style>\n</resources>\n'
        self._write_file("app/src/main/res/values/themes.xml", themes)

        # Launcher icon as a vector drawable (avoids AAPT "mipmap/ic_launcher not found" errors,
        # since no PNG mipmaps are generated by this script).
        icon = '''<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#6200EE"
        android:pathData="M0,0h108v108h-108z" />
    <path
        android:fillColor="#FFFFFF"
        android:pathData="M54,24a30,30 0,1 0,0.1 0zM54,74a20,20 0,1 1,0.1 0z" />
</vector>
'''
        self._write_file("app/src/main/res/drawable/ic_launcher.xml", icon)
        print("  Resources created (including launcher icon)")
    
    def create_application_class(self):
        app_class = 'package %s;\n\nimport android.app.Application;\n\npublic class MainApplication extends Application {\n    @Override\n    public void onCreate() {\n        super.onCreate();\n        VibrationController.ensureChannel(this);\n    }\n}\n' % self.package_name
        java_dir = self.output_dir / "app" / "src" / "main" / "java" / "com" / "whatsapp" / "vibrationmonitor"
        self._write_file_at(java_dir / "MainApplication.java", app_class)
        print("  MainApplication.java created")
    
    def create_gitignore(self):
        gitignore = '.gradle/\nbuild/\n*/build/\n*.iml\n.idea/\nlocal.properties\n*.apk\n*.dex\n*.class\n*.log\n.DS_Store\nThumbs.db\n__pycache__/\n*.pyc\n'
        self._write_file(".gitignore", gitignore)
        print("  .gitignore created")
    
    def create_readme(self):
        readme = '''# WhatsApp Vibration Monitor

## Layout
Six tabs along the bottom: **Monitor**, **Setup**, **Run**, **Downtime**,
**Message**, **Log**.

- **Monitor** is the landing tab - Start/Stop, Acknowledge, and an
  at-a-glance summary of messaging targets, whether a run is active, and
  whether downtime is active (with live elapsed time on both).
- **Setup** holds everything configured occasionally: target group,
  Individual/Excluded Contacts, and both vibration patterns.
- **Run** and **Downtime** are the two operator workflows from below,
  each on its own tab since both can be active independently at once.
- **Message** covers composing/sending a WhatsApp message and the
  Production Reports section.
- **Log** is the diagnostic log, with its own Clear button.

Tapping a message alert, or a quick-reply from one, jumps straight to the
Message tab with the compose box focused - you don't need to navigate
there manually.

## What it actually does
Reads notifications posted by WhatsApp **on this device** (via Android's
standard NotificationListenerService) and vibrates persistently until you
tap Acknowledge, whenever a message matches your configured targets:

- **Target group**: every message in the one group chat you name triggers
  the alert, regardless of who sent it or what it says.
- **Individual contacts**: a list of names, managed through a dropdown
  (see below). A match fires if one of them messages you directly (a 1:1
  chat), or if one of them posts inside *any* group chat (including the
  target group, or a different one) - WhatsApp includes the sender's
  name in group notifications, which is how this is detected.
- **Excluded contacts**: a list of names, also dropdown-managed, that are
  *never* allowed to trigger an alert, even inside the target group or
  as a matched individual contact. Checked first, so exclusion always
  wins. This also covers a message that *mentions* an excluded name,
  even when someone else (an accepted contact, or the target group
  generally) sent it - e.g. "Mom: hey John, check this out" is
  suppressed if John is excluded, even though Mom is an accepted
  contact. This is a plain substring match on the message text, so a
  short/common excluded name can occasionally over-match ordinary words
  that happen to contain it.

Individual Contacts, Excluded Contacts, and Downtime Categories (further
below) are all managed the same way - **a dropdown, not typed text**:
- The dropdown always shows every current entry. Tapping one asks to
  remove it - there's no separate Remove button anymore, and no Save
  step either: adding or removing an entry saves immediately.
- **Pick** opens Android's normal contact picker (Individual/Excluded
  Contacts only - the app has no permission to write to your Contacts
  app, it can only ever read a contact once via the picker's one-time
  grant).
- **Recent** opens a list of names actually seen in WhatsApp
  notifications on this device (built automatically as they arrive,
  regardless of whether they're already a target) - useful when someone's
  WhatsApp display name differs from how they're saved in your contacts.

Nothing is simulated, nothing leaves the device, and nothing works until
you personally grant Notification Access.

## Required one-time setup on the phone
1. Install and open the app.
2. Tap "Enable Notification Access" - this opens Android Settings.
3. Find "WhatsApp Vibration Monitor" in the list and switch it on.
4. Return to the app; the button should read "Notification Access: Granted".
5. In "Target Group Chat Name", type the **exact** group name as it appears
   in WhatsApp notifications (usually the group's display name, shown as
   the notification title). Leave blank if you only want contact-based
   alerts.
6. Add "Individual Contacts" via "Pick" or "Recent" - each one saves
   immediately, no separate step needed.
7. Add any "Excluded Contacts" the same way whose messages should never
   trigger an alert, no matter what else matches.
8. Optionally set a custom "Vibration Pattern" - comma-separated
   milliseconds, alternating initial delay/on/off/on/off... (e.g.
   `0,800,400` is the default: no delay, vibrate 800ms, pause 400ms,
   repeat). Invalid patterns are rejected and the previous one is kept.
9. Tap "Save Settings" to apply the Target Group and vibration pattern.
10. Send a test message; the phone should vibrate continuously until you
    tap Acknowledge (either in the app or on the alert notification
    itself).

Start/Stop in the app only pauses or resumes whether matched messages
trigger a vibration - notification access itself stays granted until you
revoke it in Settings.

## Changing targets, exclusions, or the vibration pattern
Contacts and Downtime Categories update immediately through their
dropdowns - no Save step. Target Group and the vibration patterns still
need "Save Settings" tapped again after editing.

## Sending a message
The "Send a Message" section lets you compose a message, pick a recipient
from your phone contacts, and open WhatsApp with that message pre-filled
in the chat - using WhatsApp's own official "Click to Chat" link
(wa.me). It does **not** send automatically: WhatsApp still requires you
to tap Send yourself, exactly as if you'd typed the message there.

- **Pick Recipient** opens the contact picker scoped to phone numbers
  (sending requires a number, not just a saved name).
- **Send via WhatsApp** opens the chat with your message pre-filled.
- **Save as Template** saves whatever's currently in the message box for
  future reuse - independent of whether you send it.
- **Use Saved Message** loads a previously saved message back into the
  box so you can send it again (or edit it first).
- **Manage Saved** lets you delete messages you no longer want kept.

## Quick Reply from an alert
Tapping the alert notification body (not the Acknowledge action) opens
the app straight into the message compose box, acknowledges the alert
for you, and sets the recipient to whoever triggered it - if a phone
number for that name was learned before (via any of the contact
pickers elsewhere in the app), it's filled in automatically; otherwise
you'll see their name with a note to tap Pick Recipient once. After
that, the number is remembered for next time.

## Alerts on the lock screen
Every alert - a matched message, a run-check, an estimated-completion, or
a downtime reminder - draws its title, its message/reason text, and its
own Acknowledge button directly over the lock screen, so you don't have
to unlock the phone just to see what fired and stop the vibration. This
uses a full-screen notification intent, the same mechanism alarm-clock
and incoming-call apps use; it never unlocks or bypasses the lock screen
itself, it only displays on top of it. Acknowledging it - there, in the
notification shade, or in the app - all do the same thing and stay in
sync. On Android 14+, if alerts stop showing over the lock screen, check
Settings -> Apps -> WhatsApp Vibration -> "Full screen notifications" is
allowed.

The alert also hides the status bar, so it's the only thing on screen -
no other app's notification icons peeking through up top. Swiping down
from the top edge still works exactly as normal and reveals the full
notification shade underneath; it's just hidden by default rather than
competing for attention with whatever else has posted a notification.

The on-screen button is **Hold to Acknowledge**, not a tap - while the
phone is locked this button is effectively the whole screen, exactly
what a pocket press lands on, and a single accidental tap would
silently kill the alert with nothing to tell you it happened. Holding
it for under a second confirms you meant it; letting go early cancels
and the label resets. The Acknowledge action in the notification shade
itself is unaffected and still a single tap - that one's a deliberate
pull-down first, so it isn't at the same accidental-touch risk.

If a Production Run and/or Downtime is active when an alert fires, the
alert screen also shows it - green for the Run, red for the Downtime,
each labeled with when it started and a live-ticking timer, same as the
lock screen's own status notifications (see below). So whatever alert
brought the screen up, you're also seeing everything else that matters
at the same time, not just the one thing that triggered it. Whichever
of the two isn't active is simply not shown, rather than displayed
empty.

## Production Run tracking
Enter a product description and tap **Start Run**. Two things happen:
- A **run-check alarm** fires 10 minutes after start, reminding you to do
  the start-of-run check - fixed, regardless of product.
- If you've filled in **Est. Duration (h)** yourself, or a **Target Qty
  (kg)** and this exact product has run before, an **estimated-completion
  alarm** also gets scheduled - manual duration always wins if you give
  one; otherwise the estimate comes from that product's historical
  average rate (kg/h), once there's at least one past run of it logged.
  With no manual duration and no history yet, no completion alarm is
  scheduled - there's nothing to estimate from.

Both alarms use the **Alarm/Reminder Vibration Pattern** (Setup section),
not the message pattern - deliberately a different shape (two short
pulses, then a longer gap) so you can tell an alarm from an incoming
message by feel, without looking at the phone. Each has its own
Acknowledge action on its notification.

**Start Run** also posts a silent, ongoing "Run active" notification with
the started time and a live-ticking elapsed-time counter in **green** -
visible on the lock screen the entire time the run is going, not just
when one of the two alarms above fires. It's an Android chronometer
widget inside a small custom notification layout (the color is what
needs the custom layout - a plain notification's text color isn't
something an app gets to pick), so it keeps ticking on its own without
the app doing anything once it's posted. Downtime gets the same
treatment in **red**, from its own Start/Stop buttons, as a separate
notification so a Run and a Downtime showing at once read apart at a
glance rather than blurring together. Both survive the app being closed
(they're independent of whether MainActivity is open) but not a phone
reboot - reopen the app once after a restart and whichever was still
active reappears, since the underlying state was never lost, only the
notification.

Tapping **Stop Run** (or **Stop Downtime**) doesn't just clear the
notification - it replaces the ticking one with a dismissible summary
showing both the started and stopped times plus the total elapsed, in
the same color, so you can glance at the lock screen right after
stopping and see exactly when it ran without having to open the app or
go looking in Run History. It stays until you swipe it away or it's
naturally cleared, unlike the ongoing version, which can't be dismissed
while active.

**The green Run timer pauses itself for downtime.** Tap **Start
Downtime** while a run is going and the Run timer freezes right where
it is - it doesn't keep counting time the line was actually down as
production time. Tap **Stop Downtime** and it picks back up from
exactly where it froze, so the green timer always reflects genuine
production time, not just wall-clock time since Start Run. The
notification's subtitle says "paused for downtime" while it's frozen so
it's obvious at a glance why it stopped moving, rather than looking
like it's stuck. This uses the same downtime-overlap math as the Run
tab's own Actual Run Time readout, so the two always agree - stopping
and starting a run is still its own separate action (**Stop Run**),
unaffected by any of this; downtime only ever pauses the timer, never
ends the run.

Enter the **Final Quantity (kg)** produced and tap **Stop Run** to finish
- the app computes kg/hour for that run and adds it to Run History, which
also feeds future estimated-completion calculations for the same product.

Run History is a monospace table with column headings (Product, Qty,
Rate, Date, Start, Finish) at the top, most recent run first. Product
names longer than the column width are truncated with "..." to keep the
columns aligned - the full name is always still shown in Run Reports.

Alarms are scheduled with `AlarmManager.setAndAllowWhileIdle` (fires even
under Doze), not a foreground service - these are one-off scheduled
reminders, not continuous tracking, so a persistent service + wake lock
would be a heavier tool than the job needs. This also means no exact-alarm
permission prompt: that API needs a separate "Alarms & reminders" grant in
system Settings on Android 12+, unnecessary friction for something that
doesn't need to fire to the second.

## Downtime tracking
Downtime Categories is the same dropdown-managed list as Individual/
Excluded Contacts, minus Pick/Recent (there's no external source of
category names to pull from) - type a new one into the box next to "Add"
and tap it, or tap an existing entry in the dropdown to remove it. Tap
**Start Downtime**, choose a category from a dialog, and a **recurring
reminder** fires every 10 minutes for as long as it's active - using the
same distinct alarm vibration pattern - so a downtime period never just
gets forgotten about. Tap **Stop Downtime** to log the category and
duration to Downtime History.

## Live timers and Actual Run Time
While a run or downtime period is active, its status line ticks a live
elapsed-time readout (HH:MM:SS) once a second, alongside the date and
start time it began - this only runs while the app is in the foreground
(the underlying start time and active flag are what actually persist in
SharedPreferences, so nothing is lost by backgrounding the app).

**Actual Run Time**, shown below the Start/Stop Run buttons, is
production time minus whatever downtime has happened during the run's
window so far - live, updating the same way. It counts downtime that's
already been logged (stopped) during this run, plus - if downtime is
still active right now - the portion of its ongoing span that overlaps
the run too, even though it hasn't been logged yet. This is the same
window-overlap approach Run Reports use, just computed live instead of
from history.

## Sending production reports
The **Production Reports** section (below Send a Message) lets you send a
report of a run - or of the whole day - to a chosen subset of your
Individual Contacts. There's no way to read WhatsApp group membership
from a notification, so **Choose Report Recipients** gives you a filtered,
checkbox picker over your existing Target Contacts list instead - the
closest available stand-in for "the group chat, but just the accepted
contacts".

- **Send Run Report** sends a report for the most recently finished run -
  available right after you tap Stop Run, or any time afterward.
- **Send Past Run** lets you pick any earlier run from history instead.
- **Send Daily Report** is manual - tap it whenever you're ready to send a
  summary of every run finished today, plus today's total downtime.
- The **comments** box (optional) gets appended to whichever report you
  send next.

Every report includes product, date, start time, finish time, production
time, downtime, **actual run time** (production time minus that downtime),
rate (kg/h), and quantity - for a Run Report, downtime is whatever
overlaps that run's start/finish window, even though Start/Stop Run and
Start/Stop Downtime are tracked independently and can overlap in either
direction; for a Daily Report, it's the day's totals. Run History and
Downtime History also show each entry's start/finish date and time
alongside its figures, and the Diagnostic Log records the same dates,
start/stop times, and (for runs) actual run time as each one happens -
so nothing shown live is lost once it scrolls past.

Since each wa.me link only opens one WhatsApp chat at a time - there's no
bulk-send API - sending to multiple recipients queues them one by one.
After the report opens in WhatsApp and you tap Send there, tap
**Continue Sending** in the app to move to the next recipient; the queue
status line shows how many are left.

## Build
1. Open in Android Studio
2. Sync Gradle
3. Run on device (minSdk 21)

## Permissions
- VIBRATE
- POST_NOTIFICATIONS (Android 13+, for the alert notification itself)
- Notification access (granted manually in Settings, not a manifest permission)

## Installation on Oppo
1. Enable Developer Options
2. Enable USB Debugging
3. Connect phone
4. Run app, then complete the notification-access and target-group setup above
'''
        self._write_file("README.md", readme)
        print("  README.md created")
    
    def print_summary(self):
        print("\n" + "=" * 70)
        print("CREATED FILES SUMMARY")
        print("=" * 70)
        print(f"\nTotal: {len(self.created_files)} files created")
        print("\nKey files:")
        key_files = [
            "settings.gradle",
            "build.gradle",
            "app/build.gradle",
            "gradle.properties",
            "gradle/wrapper/gradle-wrapper.properties",
            "app/src/main/AndroidManifest.xml",
            "app/src/main/java/com/whatsapp/vibrationmonitor/MainActivity.java",
            "app/src/main/python/main.py",
            "app/src/main/res/layout/activity_main.xml"
        ]
        for f in key_files:
            if f in self.created_files:
                print(f"  - {f}")
        print("\nAll files are ready for Android Studio.")

def main():
    generator = AndroidProjectGenerator()
    generator.create_all()

if __name__ == "__main__":
    main()