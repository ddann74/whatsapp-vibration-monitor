package com.whatsapp.vibrationmonitor;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** "What did I miss": a digest made on the phone (see Digest), for everything new, one
  * day or one week. Nothing leaves the phone unless Summarise in Claude is tapped. */
public class CatchUpActivity extends AppCompatActivity {

    static final String EXTRA_WEEKLY = "weekly";
    static final String EXTRA_FROM = "from";
    static final String EXTRA_TO = "to";

    private static final int NEW = 0, DAY = 1, WEEK = 2;
    private static final String CLAUDE_PACKAGE = "com.anthropic.claude";
    // Intent extras go through a Binder transaction (about 1 MB for the whole process),
    // so a long batch travels as a file instead.
    private static final int MAX_INLINE_CHARS = 50_000;

    private CatchUpStore store;
    private int view = NEW;
    private long from;
    private long to;
    private List<CatchUpText.Item> batch = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catch_up);
        store = CatchUpStore.get(this);
        if (savedInstanceState != null) {
            view = savedInstanceState.getInt("view");
            from = savedInstanceState.getLong(EXTRA_FROM);
            to = savedInstanceState.getLong(EXTRA_TO);
        } else {
            openReport(getIntent());
        }

        findViewById(R.id.catchUpNewButton).setOnClickListener(v -> { view = NEW; refresh(); });
        findViewById(R.id.catchUpDailyButton).setOnClickListener(v -> showUpToNow(DAY));
        findViewById(R.id.catchUpWeeklyButton).setOnClickListener(v -> showUpToNow(WEEK));
        findViewById(R.id.catchUpDoneButton).setOnClickListener(v -> { store.markRead(batch); refresh(); });
        findViewById(R.id.catchUpUndoButton).setOnClickListener(v -> { store.undoRead(); view = NEW; refresh(); });
        findViewById(R.id.catchUpSendButton).setOnClickListener(v -> sendToClaude());
        findViewById(R.id.catchUpDeleteButton).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete collected messages?")
                .setMessage("This clears this app's copies. Your chats in WhatsApp are not touched.")
                .setPositiveButton("Delete", (d, w) -> { store.deleteAll(); refresh(); })
                .setNegativeButton("Cancel", null).show());

        SharedPreferences prefs = CatchUpReports.prefs(this);
        bindReportCheck(R.id.catchUpDailyCheck, CatchUpReports.PREF_DAILY, prefs);
        bindReportCheck(R.id.catchUpWeeklyCheck, CatchUpReports.PREF_WEEKLY, prefs);
        findViewById(R.id.catchUpTimeButton).setOnClickListener(v -> new TimePickerDialog(this,
                (picker, hour, minute) -> { CatchUpReports.setTime(this, hour, minute); refresh(); },
                prefs.getInt(CatchUpReports.PREF_HOUR, CatchUpReports.DEFAULT_HOUR),
                prefs.getInt(CatchUpReports.PREF_MINUTE, 0), DateFormat.is24HourFormat(this)).show());

        bindText(R.id.catchUpNamesInput, CatchUpStore.PREF_MY_NAMES, "", prefs);
        bindText(R.id.catchUpPriorityWordsInput, CatchUpStore.PREF_PRIORITY_WORDS,
                CatchUpStore.DEFAULT_PRIORITY_WORDS, prefs);
        bindText(R.id.catchUpPriorityPeopleInput, CatchUpStore.PREF_PRIORITY_PEOPLE, "", prefs);
        bindText(R.id.catchUpAreasInput, CatchUpStore.PREF_AREAS, "", prefs);
        bindColorCheck(R.id.catchUpColorAreasCheck, CatchUpStore.PREF_COLOR_AREAS, prefs);
        bindColorCheck(R.id.catchUpColorPeopleCheck, CatchUpStore.PREF_COLOR_PEOPLE, prefs);
        findViewById(R.id.catchUpApplyButton).setOnClickListener(v -> {
            refresh();
            ((ScrollView) findViewById(R.id.catchUpScroll)).smoothScrollTo(0, 0);
        });
    }

    /** Saved as it is typed; Show in digest applies it to what's on screen. */
    private void bindText(int id, String key, String fallback, SharedPreferences prefs) {
        EditText input = findViewById(id);
        input.setText(prefs.getString(key, fallback));
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { prefs.edit().putString(key, s.toString()).apply(); }
        });
    }

    private void bindColorCheck(int id, String key, SharedPreferences prefs) {
        CheckBox check = findViewById(id);
        check.setChecked(prefs.getBoolean(key, true));
        check.setOnCheckedChangeListener((b, on) -> { prefs.edit().putBoolean(key, on).apply(); refresh(); });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        openReport(intent);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("view", view);
        out.putLong(EXTRA_FROM, from);
        out.putLong(EXTRA_TO, to);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    /** Opened from a report notification: show exactly the period it was about. */
    private void openReport(Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_TO)) return;
        view = intent.getBooleanExtra(EXTRA_WEEKLY, false) ? WEEK : DAY;
        from = intent.getLongExtra(EXTRA_FROM, 0);
        to = intent.getLongExtra(EXTRA_TO, 0);
    }

    private void showUpToNow(int period) {
        view = period;
        to = System.currentTimeMillis();
        from = ReportTimes.daysBefore(to, period == WEEK ? 7 : 1);
        refresh();
    }

    private void refresh() {
        batch = view == NEW ? store.unread() : store.inPeriod(from, to);
        Digest digest = store.digest(batch, view == WEEK);
        ((TextView) findViewById(R.id.catchUpStatusText)).setText(view == NEW
                ? "New since last time" : (view == WEEK ? "Week to " : "Day to ") + VibrationController.formatDateTime(to));
        ((TextView) findViewById(R.id.catchUpDigestText)).setText(styled(digest));
        select(R.id.catchUpNewButton, view == NEW);
        select(R.id.catchUpDailyButton, view == DAY);
        select(R.id.catchUpWeeklyButton, view == WEEK);
        findViewById(R.id.catchUpSendButton).setVisibility(batch.isEmpty() ? View.GONE : View.VISIBLE);
        findViewById(R.id.catchUpDoneButton).setVisibility(view == NEW && !batch.isEmpty() ? View.VISIBLE : View.GONE);
        findViewById(R.id.catchUpUndoButton).setVisibility(view == NEW && batch.isEmpty() && store.canUndo() ? View.VISIBLE : View.GONE);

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
            // Every row reuses the same ids, so restoring saved state would tick the wrong boxes.
            include.setSaveEnabled(false);
            include.setText(entry.getValue() > 0 ? chat + " (" + entry.getValue() + " new)" : chat);
            include.setChecked(!leftOut.contains(chat));
            include.setOnCheckedChangeListener((b, on) -> { store.setLeftOut(chat, !on); b.post(this::refresh); });
            CheckBox clear = row.findViewById(R.id.catchUpClearCheck);
            clear.setSaveEnabled(false);
            clear.setChecked(cleared.contains(chat));
            clear.setOnCheckedChangeListener((b, on) -> store.setCleared(chat, on));
            list.addView(row);
        }
    }

    private void select(int id, boolean on) {
        findViewById(id).setAlpha(on ? 1f : 0.5f);
    }

    /** Every message gets a stripe and tag in the colour of its area (or its chat, if it
      * is in no area) and its sender's name in that person's colour. The tag is written
      * out, so nothing depends on telling two colours apart. */
    private CharSequence styled(Digest digest) {
        SharedPreferences prefs = CatchUpReports.prefs(this);
        boolean colorAreas = prefs.getBoolean(CatchUpStore.PREF_COLOR_AREAS, true);
        boolean colorPeople = prefs.getBoolean(CatchUpStore.PREF_COLOR_PEOPLE, true);
        SpannableStringBuilder out = new SpannableStringBuilder(DigestText.headline(digest));
        span(out, new StyleSpan(Typeface.BOLD), 0);
        for (DigestText.Line line : DigestText.lines(digest, colorAreas)) {
            boolean heading = line.kind == DigestText.Kind.HEADING || line.kind == DigestText.Kind.PRIORITY;
            out.append(heading ? "\n\n" : "\n");
            int paragraph = out.length();
            boolean tagged = colorAreas && line.tag != null;
            int tagColor = tagged ? DigestColors.tag(store.tagNumber(digest.rules, line)) : 0;
            if (tagged) {
                out.append('\u00a0').append(line.tag).append('\u00a0');
                span(out, new BackgroundColorSpan(tagColor), paragraph);
                span(out, new ForegroundColorSpan(0xFF111111), paragraph);
                out.append(' ');
            } else if (line.kind == DigestText.Kind.QUOTE) {
                out.append("\u2022 ");
            }
            int start = out.length();
            out.append(line.text);
            int color = line.kind == DigestText.Kind.PRIORITY ? 0xFFFF6E6E : heading ? 0xFF00C853
                    : line.kind == DigestText.Kind.NOTE ? 0xFFAAAAAA
                    : line.kind == DigestText.Kind.SUBHEADING ? 0xFF9FA8DA : 0xFFFFFFFF;
            span(out, new ForegroundColorSpan(color), start);
            if (heading) {
                span(out, new StyleSpan(Typeface.BOLD), start);
                span(out, new RelativeSizeSpan(1.2f), start);
            }
            int name = colorPeople && line.sender != null ? line.text.indexOf(line.sender) : -1;
            if (name >= 0) {
                int person = DigestColors.person(store.personNumber(line.sender));
                int end = start + name + line.sender.length();
                out.setSpan(new ForegroundColorSpan(person), start + name, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new StyleSpan(Typeface.BOLD), start + name, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (tagged) span(out, new StripeSpan(tagColor, getResources().getDisplayMetrics().density), paragraph);
        }
        return out;
    }

    private static void span(SpannableStringBuilder out, Object what, int start) {
        out.setSpan(what, start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private void bindReportCheck(int id, String key, SharedPreferences prefs) {
        CheckBox check = findViewById(id);
        check.setChecked(prefs.getBoolean(key, true));
        check.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean(key, on).apply();
            CatchUpReports.sync(this);
        });
    }

    private void sendToClaude() {
        if (batch.isEmpty()) return;
        String request = view == NEW ? CatchUpText.catchUpRequest(System.currentTimeMillis())
                : view == WEEK ? CatchUpText.weeklyRequest(from, to) : CatchUpText.dailyRequest(from, to);
        String all = request + "\n\n" + CatchUpText.transcript(batch);
        Intent intent = new Intent(Intent.ACTION_SEND).setType("text/plain");
        if (all.length() <= MAX_INLINE_CHARS) {
            intent.putExtra(Intent.EXTRA_TEXT, all);
        } else {
            try {
                Uri file = writeShareFile(all);
                intent.putExtra(Intent.EXTRA_TEXT, request);
                intent.putExtra(Intent.EXTRA_STREAM, file);
                intent.setClipData(ClipData.newRawUri("WhatsApp messages", file));
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (IOException e) {
                Toast.makeText(this, "Couldn't prepare the messages: " + e.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }
        }
        try {
            startActivity(new Intent(intent).setPackage(CLAUDE_PACKAGE));
        } catch (ActivityNotFoundException e) {
            // Claude isn't installed, or doesn't take this kind of share: let the user choose.
            startActivity(Intent.createChooser(intent, "Summarise with"));
        }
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
