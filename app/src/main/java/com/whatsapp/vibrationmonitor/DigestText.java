package com.whatsapp.vibrationmonitor;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Lays a Digest out as lines of text for the screen, the notification and the preview. */
public final class DigestText {

    public enum Kind { PRIORITY, HEADING, SUBHEADING, QUOTE, NOTE }

    public static final class Line {
        public final Kind kind;
        public final String text;
        public final String sender;  // appears in the text and gets that person's colour, or null
        public final int area;       // index into DigestRules.areaNames, or -1
        Line(Kind kind, String text) { this(kind, text, null, -1); }
        Line(Kind kind, String text, String sender, int area) {
            this.kind = kind;
            this.text = text;
            this.sender = sender;
            this.area = area;
        }
    }

    private static final int MAX_QUOTE = 280;

    private DigestText() {}

    /** One sentence for the notification and the Monitor tab. */
    public static String headline(Digest d) {
        if (d.messages == 0) return "Nothing new";
        String s = count(d.messages, "message") + " in " + count(d.chats.size(), "chat") + ".";
        if (!d.priority.isEmpty()) s += " " + d.priority.size() + " priority.";
        if (!d.needsYou.isEmpty()) s += " " + d.needsYou.size() + " might need a reply.";
        if (!d.plans.isEmpty()) s += " " + count(d.plans.size(), "plan") + " coming up.";
        return s;
    }

    public static List<Line> lines(Digest d) {
        List<Line> out = new ArrayList<>();
        SimpleDateFormat time = new SimpleDateFormat("EEE HH:mm", Locale.getDefault());
        SimpleDateFormat day = new SimpleDateFormat("EEE d MMM", Locale.getDefault());
        if (!d.priority.isEmpty()) {
            out.add(new Line(Kind.PRIORITY, "Priority"));
            for (CatchUpText.Item item : d.priority) out.add(quote(d, item, time));
        }
        if (!d.needsYou.isEmpty()) {
            out.add(new Line(Kind.HEADING, "Might need a reply"));
            for (CatchUpText.Item item : d.needsYou) out.add(quote(d, item, time));
        }
        if (!d.plans.isEmpty()) {
            out.add(new Line(Kind.HEADING, "Coming up"));
            for (Digest.Plan plan : d.plans) {
                out.add(new Line(Kind.QUOTE, day.format(new Date(plan.day)) + ": " + cut(plan.item.text) + " (" + who(plan.item) + ")",
                        plan.item.sender, d.rules.areaOf(plan.item)));
            }
        }
        for (Digest.Chat chat : d.chats) {
            out.add(new Line(Kind.HEADING, chat.name));
            out.add(new Line(Kind.NOTE, count(chat.messages, "message")
                    + (chat.people > 1 ? " from " + chat.people + " people" : "")
                    + (chat.media > 0 ? ", " + chat.media + (chat.media == 1 ? " is a photo" : " are photos") + " or other media" : "")));
            for (Digest.Topic topic : chat.topics) {
                String label = topic.label.isEmpty() ? "" : "About " + topic.label + ", ";
                String when = time.format(new Date(topic.from)) + ", " + count(topic.messages, "message");
                out.add(new Line(Kind.SUBHEADING, label + when, null, topic.area));
                for (CatchUpText.Item pick : topic.picks) {
                    out.add(new Line(Kind.QUOTE, pick.sender.equals(chat.name) ? cut(pick.text) : pick.sender + ": " + cut(pick.text),
                            pick.sender, -1));
                }
            }
            if (chat.topics.isEmpty()) out.add(new Line(Kind.NOTE, "Only short replies or media"));
            else if (chat.otherMessages > 0) out.add(new Line(Kind.NOTE, count(chat.otherMessages, "message") + " in smaller conversations not shown"));
        }
        return out;
    }

    private static Line quote(Digest d, CatchUpText.Item item, SimpleDateFormat time) {
        return new Line(Kind.QUOTE, who(item) + ": " + cut(item.text) + " (" + time.format(new Date(item.timeMillis)) + ")",
                item.sender, d.rules.areaOf(item));
    }

    private static String who(CatchUpText.Item item) {
        return item.sender.equals(item.chat) ? item.sender : item.sender + " in " + item.chat;
    }

    private static String cut(String text) {
        String s = text.replaceAll("\\s+", " ").trim();
        return s.length() <= MAX_QUOTE ? s : s.substring(0, MAX_QUOTE - 1).trim() + "\u2026";
    }

    private static String count(int n, String noun) { return n + " " + noun + (n == 1 ? "" : "s"); }
}
