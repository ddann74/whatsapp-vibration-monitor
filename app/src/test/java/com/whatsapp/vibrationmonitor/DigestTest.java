package com.whatsapp.vibrationmonitor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import org.junit.Test;

public class DigestTest {
    private static final long NOW = at(30, 7, 0); // a Wednesday
    private final List<CatchUpText.Item> items = new ArrayList<>();

    private static long at(int day, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.DECEMBER, day, hour, minute);
        return c.getTimeInMillis();
    }

    private void say(String chat, int day, int hour, int minute, String who, String text) {
        items.add(new CatchUpText.Item(items.size() + 1, chat, who, text, at(day, hour, minute)));
    }

    private void party() {
        say("Birthday crew", 29, 17, 2, "Priya", "Bad news, the hall has double booked us for Saturday");
        say("Birthday crew", 29, 17, 4, "Mei", "oh no");
        say("Birthday crew", 29, 17, 9, "Tom", "We could do the party at ours? The garden fits 30 people");
        say("Birthday crew", 29, 17, 15, "Priya", "Yes! Party moved to Tom's garden, same time, 2pm Saturday");
        say("Birthday crew", 29, 17, 16, "Mei", "haha amazing");
        say("Birthday crew", 29, 18, 40, "Mei", "Sam can you still bring the speaker?");
        say("Birthday crew", 29, 19, 5, "Tom", "\uD83D\uDCF7 Photo");
        say("Birthday crew", 29, 21, 30, "Mei", "Cake is ordered, everyone please send me $20 by Friday");
        say("Birthday crew", 29, 21, 31, "Priya", "ok");
    }

    private Digest digest(String... names) { return Digest.of(items, new DigestRules(names.length > 0 ? names[0] : "", "", "", ""), NOW, 4); }

    private static String picks(Digest.Chat chat) {
        StringBuilder all = new StringBuilder();
        for (Digest.Topic topic : chat.topics) for (CatchUpText.Item pick : topic.picks) all.append(pick.text).append('\n');
        return all.toString();
    }

    @Test
    public void quotesTheOutcomeAndSkipsTheChatter() {
        party();
        Digest.Chat chat = digest("Sam").chats.get(0);
        String picks = picks(chat);
        assertTrue(picks, picks.contains("Party moved to Tom's garden"));
        assertTrue(picks, picks.contains("Cake is ordered"));
        assertFalse(picks, picks.contains("haha"));
        assertEquals(1, chat.media);
        assertEquals(9, chat.messages);
        assertEquals(3, chat.people);
    }

    @Test
    public void findsWhatIsAimedAtTheUser() {
        party();
        assertEquals(2, digest("Sam").needsYou.size()); // by name, and "everyone please"
        assertEquals(1, digest("Sa").needsYou.size());  // part of a word is not a name
        say("Birthday crew", 29, 22, 0, "Me", "will do both");
        assertTrue(digest("Sam").needsYou.isEmpty());
    }

    @Test
    public void aDirectQuestionNeedsNoName() {
        say("Dave", 29, 9, 0, "Dave", "are you around later?");
        say("Dave", 29, 9, 1, "Dave", "nice weather");
        assertEquals(1, digest().needsYou.size());
    }

    @Test
    public void plansKeepOnlyDaysStillAhead() {
        party();
        say("Work", 27, 9, 0, "Al", "meeting tomorrow at 9am"); // the 28th: over
        List<Digest.Plan> plans = digest().plans;
        for (Digest.Plan plan : plans) assertFalse(plan.item.text.contains("meeting"));
        assertEquals(at(32, 0, 0), plans.get(0).day);
        assertEquals(at(33, 0, 0), plans.get(plans.size() - 1).day);
    }

    @Test
    public void readsDays() {
        long sent = at(29, 12, 0); // Tuesday
        assertEquals(at(30, 0, 0), Digest.dayMentioned("see you tomorrow", sent));
        assertEquals(at(33, 0, 0), Digest.dayMentioned("Saturday works", sent));
        assertEquals(-1, Digest.dayMentioned("last friday was fun", sent));
        assertEquals(at(31 + 12, 0, 0), Digest.dayMentioned("booked for 12th January", sent));
        assertEquals(at(31 + 12, 0, 0), Digest.dayMentioned("Jan 12 it is", sent));
        assertEquals(-1, Digest.dayMentioned("nothing here", sent));
    }

    @Test
    public void priorityWordsAllowEndingsAndTyposButNotNegation() {
        say("Work", 29, 9, 0, "Al", "water leaking in bay 4");
        say("Work", 29, 9, 5, "Al", "this is urgnet");
        say("Work", 29, 9, 9, "Al", "not urgent, whenever you can");
        say("Work", 29, 9, 12, "Jo", "the detergent is here");
        say("Work", 29, 9, 20, "Boss", "morning");
        Digest d = Digest.of(items, new DigestRules("", "leak, urgent", "boss", ""), NOW, 4);
        assertEquals(3, d.priority.size());
        assertEquals("Boss", d.priority.get(0).sender);
        assertTrue(DigestText.headline(d).contains("3 priority"));
        assertEquals(DigestText.Kind.PRIORITY, DigestText.lines(d, true).get(0).kind);
    }

    @Test
    public void areasMatchWordsThenChatAndColourTheConversation() {
        DigestRules rules = new DigestRules("", "", "", "Line 2: belt\nFamily: Birthday crew\n\nLine 3");
        assertEquals(3, rules.areaNames.size());
        say("Work", 29, 9, 0, "Al", "New belt needed for the conveyor");
        say("Work", 29, 9, 1, "Jo", "On my way with the spare parts now");
        say("Work", 29, 9, 9, "Jo", "line 3 is fine");
        assertEquals(0, rules.areaOf(items.get(0)));
        assertEquals(-1, rules.areaOf(items.get(1)));
        assertEquals(2, rules.areaOf(items.get(2)));
        say("Birthday crew", 29, 9, 0, "Mei", "hello all");
        assertEquals(1, rules.areaOf(items.get(3)));
        assertEquals(0, Digest.of(items.subList(0, 2), rules, NOW, 4).areaOf(items.get(1))); // from the conversation
    }

    @Test
    public void everyMessageShownHasATagAndASender() {
        party();
        say("Dave", 29, 9, 0, "Dave", "are you still selling the trailer on Friday?");
        Digest d = Digest.of(items, new DigestRules("Sam", "cake", "", "Venue: hall, garden"), NOW, 4);
        for (boolean tagged : new boolean[]{true, false}) {
            int messages = 0;
            for (DigestText.Line line : DigestText.lines(d, tagged)) {
                if (line.kind != DigestText.Kind.QUOTE) continue;
                messages++;
                assertTrue(line.text, line.tag != null && line.chat != null);
                assertTrue(line.text, line.text.contains(line.sender));
            }
            assertTrue(messages > 6);
        }
    }

    @Test
    public void copesWithNothingAndWithALot() {
        assertEquals(0, digest().chats.size());
        for (int i = 0; i < 5000; i++) {
            items.add(new CatchUpText.Item(i, "Big", "P" + i % 9, "message number " + i % 50 + " about pallets", at(29, 0, 0) + i * 9000L));
        }
        long start = System.currentTimeMillis();
        assertEquals(5000, digest().messages);
        assertTrue(System.currentTimeMillis() - start < 5000);
    }
}
