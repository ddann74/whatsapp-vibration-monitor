package com.whatsapp.vibrationmonitor;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.app.TimePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** "What did I miss": shows how many messages arrived since last time and hands them to
  * the Claude app in one tap. Nothing leaves the phone until that tap. */
public class CatchUpActivity extends AppCompatActivity {

    private static final String CLAUDE_PACKAGE = "com.anthropic.claude";
    // Intent extras go through a Binder transaction (about 1 MB for the whole process),
    // so a long batch travels as a file instead.
    private static final int MAX_INLINE_CHARS = 50_000;

    static final String EXTRA_WEEKLY = "weekly";
    static final String EXTRA_FROM = "from";
    static final String EXTRA_TO = "to";

    private CatchUpStore store;
    private String lastPrepared = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catch_up);
        store = CatchUpStore.get(this);
        findViewById(R.id.catchUpSendButton).setOnClickListener(v -> {
            List<CatchUpText.Item> batch = store.unsent();
            if (send(batch, CatchUpText.catchUpRequest(System.currentTimeMillis()))) store.markSent(batch);
        });
        findViewById(R.id.catchUpAgainButton).setOnClickListener(v ->
                send(store.lastSent(), CatchUpText.catchUpRequest(System.currentTimeMillis())));
        findViewById(R.id.catchUpCopyButton).setOnClickListener(v -> copyLastPrepared());
        findViewById(R.id.catchUpDailyButton).setOnClickListener(v -> sendReportUpToNow(false));
        findViewById(R.id.catchUpWeeklyButton).setOnClickListener(v -> sendReportUpToNow(true));

        SharedPreferences prefs = CatchUpReports.prefs(this);
        bindReportCheck(R.id.catchUpDailyCheck, CatchUpReports.PREF_DAILY, prefs);
        bindReportCheck(R.id.catchUpWeeklyCheck, CatchUpReports.PREF_WEEKLY, prefs);
        findViewById(R.id.catchUpTimeButton).setOnClickListener(v -> new TimePickerDialog(this,
                (picker, hour, minute) -> { CatchUpReports.setTime(this, hour, minute); refresh(); },
                prefs.getInt(CatchUpReports.PREF_HOUR, CatchUpReports.DEFAULT_HOUR),
                prefs.getInt(CatchUpReports.PREF_MINUTE, 0), DateFormat.is24HourFormat(this)).show());
        findViewById(R.id.catchUpDeleteButton).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete collected messages?")
                .setMessage("This clears this app's copies. Your chats in WhatsApp are not touched.")
                .setPositiveButton("Delete", (d, w) -> { store.deleteAll(); refresh(); })
                .setNegativeButton("Cancel", null).show());
        if (savedInstanceState == null) sendReportFrom(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        sendReportFrom(intent);
    }

    /** Opened from a report notification: hand that report over straight away, so the
      * notification is the only tap needed. */
    private void sendReportFrom(Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_TO)) return;
        sendReport(intent.getBooleanExtra(EXTRA_WEEKLY, false),
                intent.getLongExtra(EXTRA_FROM, 0), intent.getLongExtra(EXTRA_TO, 0));
        intent.removeExtra(EXTRA_TO);
    }

    private void sendReportUpToNow(boolean weekly) {
        long now = System.currentTimeMillis();
        sendReport(weekly, ReportTimes.daysBefore(now, weekly ? 7 : 1), now);
    }

    private void sendReport(boolean weekly, long from, long to) {
        send(store.inPeriod(from, to), weekly
                ? CatchUpText.weeklyRequest(from, to) : CatchUpText.dailyRequest(from, to));
    }

    private void bindReportCheck(int id, String key, SharedPreferences prefs) {
        CheckBox check = findViewById(id);
        check.setChecked(prefs.getBoolean(key, true));
        check.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean(key, on).apply();
            CatchUpReports.sync(this);
        });
    }

    /** For when the Claude app doesn't take the share: paste into a chat instead. */
    private void copyLastPrepared() {
        try {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                    .setPrimaryClip(ClipData.newPlainText("WhatsApp messages", lastPrepared));
            Toast.makeText(this, "Copied. Paste it into a Claude chat.", Toast.LENGTH_LONG).show();
        } catch (RuntimeException e) { // too large for the clipboard's Binder transaction
            Toast.makeText(this, "Too long to copy.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        int count = store.unsent().size();
        ((TextView) findViewById(R.id.catchUpStatusText)).setText(count == 0
                ? "Nothing new since last time" : count == 1 ? "1 new message" : count + " new messages");
        Button sendButton = findViewById(R.id.catchUpSendButton);
        sendButton.setEnabled(count > 0);
        sendButton.setAlpha(count > 0 ? 1f : 0.45f);
        findViewById(R.id.catchUpAgainButton).setVisibility(store.lastSent().isEmpty() ? View.GONE : View.VISIBLE);

        findViewById(R.id.catchUpCopyButton).setVisibility(lastPrepared.isEmpty() ? View.GONE : View.VISIBLE);
        SharedPreferences prefs = CatchUpReports.prefs(this);
        ((Button) findViewById(R.id.catchUpTimeButton)).setText(String.format(Locale.getDefault(),
                "Report time: %02d:%02d", prefs.getInt(CatchUpReports.PREF_HOUR, CatchUpReports.DEFAULT_HOUR),
                prefs.getInt(CatchUpReports.PREF_MINUTE, 0)));

        LinearLayout list = findViewById(R.id.catchUpChatList);
        list.removeAllViews();
        Set<String> leftOut = store.leftOutChats();
        Set<String> cleared = store.clearedChats();
        Map<String, Integer> chats = store.chats();
        findViewById(R.id.catchUpEmptyText).setVisibility(chats.isEmpty() ? View.VISIBLE : View.GONE);
        for (Map.Entry<String, Integer> entry : chats.entrySet()) {
            String chat = entry.getKey();
            View row = LayoutInflater.from(this).inflate(R.layout.item_catch_up_chat, list, false);
            CheckBox include = row.findViewById(R.id.catchUpIncludeCheck);
            include.setText(entry.getValue() > 0 ? chat + " (" + entry.getValue() + ")" : chat);
            include.setChecked(!leftOut.contains(chat));
            include.setOnCheckedChangeListener((b, on) -> { store.setLeftOut(chat, !on); refresh(); });
            CheckBox clear = row.findViewById(R.id.catchUpClearCheck);
            clear.setChecked(cleared.contains(chat));
            clear.setOnCheckedChangeListener((b, on) -> store.setCleared(chat, on));
            list.addView(row);
        }
    }

    private boolean send(List<CatchUpText.Item> batch, String instructions) {
        if (batch.isEmpty()) {
            Toast.makeText(this, "No messages were collected for that period.", Toast.LENGTH_LONG).show();
            return false;
        }
        String transcript = CatchUpText.transcript(batch);
        lastPrepared = instructions + "\n\n" + transcript;
        Intent intent = new Intent(Intent.ACTION_SEND).setType("text/plain");
        if (transcript.length() <= MAX_INLINE_CHARS) {
            intent.putExtra(Intent.EXTRA_TEXT, lastPrepared);
        } else {
            try {
                Uri file = writeShareFile(lastPrepared);
                intent.putExtra(Intent.EXTRA_TEXT, instructions);
                intent.putExtra(Intent.EXTRA_STREAM, file);
                intent.setClipData(ClipData.newRawUri("WhatsApp messages", file));
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (IOException e) {
                Toast.makeText(this, "Couldn't prepare the messages: " + e.getMessage(), Toast.LENGTH_LONG).show();
                return false;
            }
        }
        try {
            startActivity(new Intent(intent).setPackage(CLAUDE_PACKAGE));
        } catch (ActivityNotFoundException e) {
            // Claude isn't installed, or doesn't take this kind of share: let the user choose.
            startActivity(Intent.createChooser(intent, "Summarise with"));
        }
        return true;
    }

    private Uri writeShareFile(String text) throws IOException {
        File dir = new File(getCacheDir(), "catchup");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("no space for the file");
        File file = new File(dir, "whatsapp-messages.txt"); // one name, so only the latest batch is kept
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
        return FileProvider.getUriForFile(this, getPackageName() + ".catchup", file);
    }
}
