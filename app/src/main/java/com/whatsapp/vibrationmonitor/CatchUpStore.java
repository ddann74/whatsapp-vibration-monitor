package com.whatsapp.vibrationmonitor;

import android.app.Notification;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import androidx.core.app.NotificationCompat;
import androidx.core.app.Person;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Every WhatsApp message seen in a notification, kept on this phone so the Catch Up
  * screen can sum up what's new. The file is in the no-backup directory, because the
  * app has allowBackup on and other people's messages shouldn't be copied to a cloud
  * backup. Messages are deleted after KEEP_MILLIS. */
public final class CatchUpStore extends SQLiteOpenHelper {

    private static final long KEEP_MILLIS = 30L * 24 * 60 * 60 * 1000;
    private static final String PREF_READ_UP_TO = "catchup_read_up_to";
    private static final String PREF_READ_BEFORE = "catchup_read_before";
    private static final String PREF_LEFT_OUT = "catchup_left_out_chats";
    static final String PREF_MY_NAMES = "catchup_my_names";
    static final String PREF_PRIORITY_WORDS = "catchup_priority_words";
    static final String DEFAULT_PRIORITY_WORDS = "urgent, emergency, asap, important";
    static final String PREF_PRIORITY_PEOPLE = "catchup_priority_people";
    static final String PREF_AREAS = "catchup_areas";
    static final String PREF_COLOR_AREAS = "catchup_color_areas";
    static final String PREF_COLOR_PEOPLE = "catchup_color_people";
    private static final String PREF_PERSON_COLOR = "catchup_person_color_";
    private static final String PREF_CHAT_COLOR = "catchup_chat_color_";
    private static final String PREF_CHATS_COLORED = "catchup_chats_colored";
    private static final String PREF_PEOPLE_COLORED = "catchup_people_colored";
    private static final String PREF_CLEAR = "catchup_clear_chats";

    private static CatchUpStore instance;
    private final SharedPreferences prefs;

    public static synchronized CatchUpStore get(Context context) {
        if (instance == null) instance = new CatchUpStore(context.getApplicationContext());
        return instance;
    }

    private CatchUpStore(Context context) {
        super(context, new File(context.getNoBackupFilesDir(), "catchup.db").getAbsolutePath(), null, 1);
        prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // WhatsApp re-posts a chat's whole unread history with each new message; the
        // UNIQUE constraint is what keeps each message to one row.
        db.execSQL("CREATE TABLE messages (id INTEGER PRIMARY KEY AUTOINCREMENT, chat TEXT NOT NULL, "
                + "sender TEXT NOT NULL, body TEXT NOT NULL, sent_at INTEGER NOT NULL, "
                + "UNIQUE (chat, sender, body, sent_at) ON CONFLICT IGNORE)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}

    /** Saves whatever messages this notification carries. Returns the chat's name, or
      * null if it wasn't a chat message (a call, "Checking for new messages", ...). */
    public String record(StatusBarNotification sbn) {
        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) return null;
        Bundle extras = notification.extras;
        CharSequence title = extras.getCharSequence(Notification.EXTRA_TITLE);

        NotificationCompat.MessagingStyle style =
                NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification);
        if (style != null && !style.getMessages().isEmpty()) {
            CharSequence groupTitle = style.getConversationTitle();
            String chat = CatchUpText.cleanChatName(String.valueOf(
                    groupTitle != null && groupTitle.length() > 0 ? groupTitle : title != null ? title : ""));
            if (chat.isEmpty()) return null;
            for (NotificationCompat.MessagingStyle.Message message : style.getMessages()) {
                Person person = message.getPerson();
                // No person means the phone's owner, e.g. a reply typed into the notification.
                String sender = person == null ? "Me"
                        : person.getName() != null ? person.getName().toString() : chat;
                add(chat, sender, message.getText(), message.getTimestamp());
            }
            prune();
            return chat;
        }

        if ((notification.flags & Notification.FLAG_GROUP_SUMMARY) != 0
                || !Notification.CATEGORY_MESSAGE.equals(notification.category)) return null;
        String chat = CatchUpText.cleanChatName(title != null ? title.toString() : "");
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
        if (chat.isEmpty() || text == null) return null;
        add(chat, chat, text, notification.when > 0 ? notification.when : sbn.getPostTime());
        prune();
        return chat;
    }

    private void add(String chat, String sender, CharSequence text, long sentAt) {
        if (text == null || text.toString().trim().isEmpty()) return;
        ContentValues row = new ContentValues();
        row.put("chat", chat);
        row.put("sender", sender);
        row.put("body", text.toString().trim());
        row.put("sent_at", sentAt);
        getWritableDatabase().insertWithOnConflict("messages", null, row, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private void prune() {
        getWritableDatabase().delete("messages", "sent_at < ?",
                new String[]{String.valueOf(System.currentTimeMillis() - KEEP_MILLIS)});
    }

    /** Messages the user hasn't caught up on, without the chats that are left out. */
    public List<CatchUpText.Item> unread() {
        return between(prefs.getLong(PREF_READ_UP_TO, 0), Long.MAX_VALUE);
    }

    private List<CatchUpText.Item> between(long after, long upTo) {
        return read("id > ? AND id <= ?", after, upTo);
    }

    /** Messages sent in this period, whether or not the user has caught up on them. */
    public List<CatchUpText.Item> inPeriod(long from, long to) {
        return read("sent_at >= ? AND sent_at < ?", from, to);
    }

    private List<CatchUpText.Item> read(String where, long a, long b) {
        Set<String> leftOut = leftOutChats();
        List<CatchUpText.Item> items = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("messages",
                new String[]{"id", "chat", "sender", "body", "sent_at"}, where,
                new String[]{String.valueOf(a), String.valueOf(b)}, null, null, "id")) {
            while (c.moveToNext()) {
                if (leftOut.contains(c.getString(1))) continue;
                items.add(new CatchUpText.Item(c.getLong(0), c.getString(1), c.getString(2),
                        c.getString(3), c.getLong(4)));
            }
        }
        return items;
    }

    /** Moves the starting point to just after this batch. Uses the batch's own last id,
      * so a message that arrived while the digest was on screen isn't skipped. */
    public void markRead(List<CatchUpText.Item> batch) {
        if (batch.isEmpty()) return;
        prefs.edit().putLong(PREF_READ_BEFORE, prefs.getLong(PREF_READ_UP_TO, 0))
                .putLong(PREF_READ_UP_TO, batch.get(batch.size() - 1).id).apply();
    }

    public boolean canUndo() { return prefs.contains(PREF_READ_BEFORE); }

    public void undoRead() {
        prefs.edit().putLong(PREF_READ_UP_TO, prefs.getLong(PREF_READ_BEFORE, 0)).remove(PREF_READ_BEFORE).apply();
    }

    public Digest digest(List<CatchUpText.Item> items, boolean weekly) {
        return Digest.of(items, new DigestRules(prefs.getString(PREF_MY_NAMES, ""),
                        prefs.getString(PREF_PRIORITY_WORDS, DEFAULT_PRIORITY_WORDS),
                        prefs.getString(PREF_PRIORITY_PEOPLE, ""), prefs.getString(PREF_AREAS, "")),
                System.currentTimeMillis(), weekly ? 7 : 4);
    }

    /** Every chat seen in the last 30 days, most recent first, with its unread count. */
    public Map<String, Integer> chats() {
        Map<String, Integer> chats = new LinkedHashMap<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT chat, SUM(id > ?) FROM messages GROUP BY chat ORDER BY MAX(id) DESC",
                new String[]{String.valueOf(prefs.getLong(PREF_READ_UP_TO, 0))})) {
            while (c.moveToNext()) chats.put(c.getString(0), c.getInt(1));
        }
        return chats;
    }

    /** Each person keeps the same number, so their colour never changes between digests. */
    public int personNumber(String person) {
        return number(PREF_PERSON_COLOR + person, PREF_PEOPLE_COLORED);
    }

    /** Areas are numbered in the order they are listed; chats come after them. */
    public int tagNumber(DigestRules rules, DigestText.Line line) {
        return line.area >= 0 ? line.area
                : rules.areaNames.size() + number(PREF_CHAT_COLOR + line.chat, PREF_CHATS_COLORED);
    }

    private int number(String key, String counter) {
        int number = prefs.getInt(key, -1);
        if (number < 0) {
            number = prefs.getInt(counter, 0);
            prefs.edit().putInt(key, number).putInt(counter, number + 1).apply();
        }
        return number;
    }

    public void deleteAll() {
        getWritableDatabase().delete("messages", null, null);
    }

    public Set<String> leftOutChats() { return new HashSet<>(prefs.getStringSet(PREF_LEFT_OUT, new HashSet<>())); }

    public Set<String> clearedChats() { return new HashSet<>(prefs.getStringSet(PREF_CLEAR, new HashSet<>())); }

    public void setLeftOut(String chat, boolean on) { setMember(PREF_LEFT_OUT, leftOutChats(), chat, on); }

    public void setCleared(String chat, boolean on) { setMember(PREF_CLEAR, clearedChats(), chat, on); }

    private void setMember(String key, Set<String> set, String chat, boolean on) {
        if (on) set.add(chat); else set.remove(chat);
        prefs.edit().putStringSet(key, set).apply();
    }
}
