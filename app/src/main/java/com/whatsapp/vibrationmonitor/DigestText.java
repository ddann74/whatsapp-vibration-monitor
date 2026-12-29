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
        public final int area;       // index into DigestRules.areaNames, or -1 to colour by chat
        public final String chat;    // set on every message, so that every message has a colour
        public final String tag;     // the coloured label: its area, else its chat

        Line(Kind kind, String text) { this(kind, text, null, -1, null, null); }

        Line(Kind kind, String text, String sender, int area, String chat, String tag) {
            this.kind = kind;
            this.text = text;
            this.sender = sender;
            this.area = area;
            this.chat = chat;
            this.tag = tag;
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

    /** @param tagged whether each line's tag will be shown next to it, in which case the
      * text doesn't repeat the chat's name */
    public static List<Line> lines(Digest d, boolean tagged) {
        List<Line> out = new ArrayList<>();
        SimpleDateFormat time = new SimpleDateFormat("EEE HH:mm", Locale.getDefault());
        SimpleDateFormat day = new SimpleDateFormat("EEE d MMM", Locale.getDefault());
        if (!d.priority.isEmpty()) {
            out.add(new Line(Kind.PRIORITY, "Priority"));
            for (CatchUpText.Item item : d.priority) {
                out.add(message(d, item, -1, tagged, "", " (" + time.format(new Date(item.timeMillis)) + ")"));
            }
        }
        if (!d.needsYou.isEmpty()) {
            out.add(new Line(Kind.HEADING, "Might need a reply"));
            for (CatchUpText.Item item : d.needsYou) {
                out.add(message(d, item, -1, tagged, "", " (" + time.format(new Date(item.timeMillis)) + ")"));
            }
        }
        if (!d.plans.isEmpty()) {
            out.add(new Line(Kind.HEADING, "Coming up"));
            for (Digest.Plan plan : d.plans) {
                out.add(message(d, plan.item, -1, tagged, day.format(new Date(plan.day)) + ", ", ""));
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
                out.add(new Line(Kind.SUBHEADING, label + when));
                for (CatchUpText.Item pick : topic.picks) {
                    // Already under its chat's heading, so the chat isn't named again.
                    out.add(message(d, pick, topic.area, true, "", ""));
                }
            }
            if (chat.topics.isEmpty()) out.add(new Line(Kind.NOTE, "Only short replies or media"));
            else if (chat.otherMessages > 0) out.add(new Line(Kind.NOTE, count(chat.otherMessages, "message") + " in smaller conversations not shown"));
        }
        return out;
    }

    /** @param conversationArea the area to use if the message itself doesn't mention one */
    private static Line message(Digest d, CatchUpText.Item item, int conversationArea, boolean tagged,
                                String before, String after) {
        int area = d.rules.areaOf(item);
        if (area < 0) area = conversationArea;
        boolean direct = item.sender.equals(item.chat);
        String tag = area >= 0 ? d.rules.areaNames.get(area) : direct ? "Direct" : item.chat;
        boolean nameChat = !direct && !(tagged && (area < 0 || conversationArea >= 0));
        return new Line(Kind.QUOTE, before + item.sender + (nameChat ? " in " + item.chat : "") + ": " + cut(item.text) + after,
                item.sender, area, item.chat, tag);
    }

    private static String cut(String text) {
        String s = text.replaceAll("\\s+", " ").trim();
        return s.length() <= MAX_QUOTE ? s : s.substring(0, MAX_QUOTE - 1).trim() + "\u2026";
    }

    private static String count(int n, String noun) { return n + " " + noun + (n == 1 ? "" : "s"); }
}
