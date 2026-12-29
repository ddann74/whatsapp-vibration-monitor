package com.whatsapp.vibrationmonitor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A summary made on the phone without any AI. It never writes a sentence of its own: it
  * splits each chat into conversations, scores every message, and quotes the ones that
  * best stand for the rest. No Android dependencies, so it can be unit tested on a plain
  * JVM (and only uses calls that exist on Android 5, the oldest version supported). */
public final class Digest {

    public static final class Topic {
        public String label;              // the words that set this conversation apart
        public long from;
        public int messages;
        public final List<CatchUpText.Item> picks = new ArrayList<>();
    }

    public static final class Chat {
        public String name;
        public int messages;
        public int people;
        public int media;
        public int otherMessages;         // in conversations too minor to show
        public final List<Topic> topics = new ArrayList<>();
    }

    public static final class Plan {
        public long day;
        public CatchUpText.Item item;
    }

    public final List<CatchUpText.Item> priority = new ArrayList<>();
    public final List<CatchUpText.Item> needsYou = new ArrayList<>();
    public final List<Plan> plans = new ArrayList<>();
    public final List<Chat> chats = new ArrayList<>();
    public int messages;

    private static final long MINUTE = 60_000L;
    private static final long TURN_GAP = 3 * MINUTE;
    private static final long CONVERSATION_GAP = 60 * MINUTE;
    private static final int MAX_PRIORITY = 12;
    private static final int MAX_NEEDS = 8;
    private static final int MAX_PLANS = 8;
    private static final int MAX_CENTRALITY = 150; // comparing all pairs is quadratic

    private static final Set<String> STOP = new HashSet<>(Arrays.asList(("a about after again all also am an and any are "
            + "aren't as at be because been before being both but by can can't come could couldn't did didn't do does "
            + "doesn't doing don't down each even every few for from get getting go going gonna got had has have haven't "
            + "having he he's her here hers him his how i i'd i'll i'm i've if in into is isn't it it's its just know let "
            + "let's like lol make me more most much my need no nor not now of off ok okay on one only or other our out over "
            + "own please really right said same say see she she's should so some still such sure take than thank thanks "
            + "that that's the their them then there there's these they they're thing think this those though through "
            + "to too up us very want was wasn't way we we'll we're we've well went were what what's when where which "
            + "while who why will with won't would yeah yep yes yet you you'll you're you've your haha hahaha hey hi hello "
            + "good great nice cool omg oh ah um im dont cant ive thats whats today tonight tomorrow everyone guys anyone").split(" ")));

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N}']*");
    private static final Pattern MEDIA = Pattern.compile("^\\s*(\\p{So}\\S*\\s*)(photo|video|gif|sticker|voice message|audio|document)\\b.*",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern DECISION = Pattern.compile("\\b(confirmed?|cancel\\w*|postponed?|resched\\w*|moved to|moving to|changed? to|"
            + "instead|decided|agreed|booked|sorted|settled|going with|final|approved|rejected|passed away|born|engaged|pregnant|"
            + "accident|hospital|emergency|urgent|important|asap|deadline|due|broken?|down|failed|fixed|sold|bought|quit|hired|fired|"
            + "delayed|late|sick|lost|found|stolen|starts?|finish(ed)?|reminder|heads up|announce\\w*|update)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern AMOUNT = Pattern.compile("[$\u00a3\u20ac]\\s?\\d|\\b\\d+([.,]\\d+)?\\s?(kg|km|hours?|hrs?|mins?|minutes|days|weeks|%|bags|people|dollars|bucks)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern LINK = Pattern.compile("https?://\\S+", Pattern.CASE_INSENSITIVE);
    private static final Pattern REQUEST = Pattern.compile("\\?|\\b(can|could|would|will) (you|u|someone|anyone|everyone)\\b|\\bplease\\b|\\bpls\\b|\\blet me know\\b|"
            + "\\bneed (you|everyone|someone)\\b|\\bdon'?t forget\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TO_ALL = Pattern.compile("@(all|everyone)\\b|\\b(everyone|everybody|anyone|anybody|someone|all of you|you all|y'all|guys|who's|who is|who can|who wants)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TIME = Pattern.compile("\\b\\d{1,2}([:.]\\d{2})?\\s?(am|pm)\\b|\\b([01]?\\d|2[0-3]):[0-5]\\d\\b|\\bnoon\\b|\\bmidday\\b|\\bmidnight\\b",
            Pattern.CASE_INSENSITIVE);
    private static final String[] DAYS = {"sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday"};
    private static final String[] MONTHS = {"jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec"};
    private static final Pattern WEEKDAY = Pattern.compile("(last |every |yesterday )?\\b(sunday|monday|tuesday|wednesday|thursday|friday|saturday)\\b", Pattern.CASE_INSENSITIVE);
    private static final String MONTH_NAMES = "(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*";
    private static final Pattern DAY_MONTH = Pattern.compile("\\b(\\d{1,2})(?:st|nd|rd|th)?(?: of)? " + MONTH_NAMES + "\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern MONTH_DAY = Pattern.compile("\\b" + MONTH_NAMES + " (\\d{1,2})(?:st|nd|rd|th)?\\b", Pattern.CASE_INSENSITIVE);

    /** Consecutive messages from one person, scored as a unit: people often split one
      * thought over several messages. */
    private static final class Turn {
        final List<CatchUpText.Item> items = new ArrayList<>();
        final Map<String, String> words = new LinkedHashMap<>(); // stem -> as written
        String text = "";
        double score;
        CatchUpText.Item first() { return items.get(0); }
        CatchUpText.Item last() { return items.get(items.size() - 1); }
    }

    public final DigestRules rules;
    private final Map<Long, Integer> areas = new HashMap<>();

    /** The message's own area, else its conversation's, else -1 (see DigestRules). */
    public int areaOf(CatchUpText.Item item) {
        Integer area = areas.get(item.id);
        return area == null ? rules.areaOf(item) : area;
    }

    private Digest(DigestRules rules) { this.rules = rules; }

    /** @param perChat the most conversations to show for one chat */
    public static Digest of(List<CatchUpText.Item> items, DigestRules rules, long now, int perChat) {
        Digest digest = new Digest(rules);
        digest.messages = items.size();
        Map<String, List<CatchUpText.Item>> byChat = new LinkedHashMap<>();
        for (CatchUpText.Item item : items) {
            List<CatchUpText.Item> list = byChat.get(item.chat);
            if (list == null) { list = new ArrayList<>(); byChat.put(item.chat, list); }
            list.add(item);
        }
        Pattern me = namePattern(rules.names);
        for (Map.Entry<String, List<CatchUpText.Item>> entry : byChat.entrySet()) {
            Collections.sort(entry.getValue(), (a, b) -> a.timeMillis != b.timeMillis
                    ? Long.compare(a.timeMillis, b.timeMillis) : Long.compare(a.id, b.id));
            digest.chats.add(digest.chat(entry.getKey(), entry.getValue(), me, now, perChat));
        }
        Collections.sort(digest.chats, (a, b) -> b.messages - a.messages);
        Collections.sort(digest.priority, (a, b) -> Long.compare(b.timeMillis, a.timeMillis));
        trim(digest.priority, MAX_PRIORITY);
        Collections.sort(digest.needsYou, (a, b) -> Long.compare(b.timeMillis, a.timeMillis));
        trim(digest.needsYou, MAX_NEEDS);
        Collections.sort(digest.plans, (a, b) -> Long.compare(a.day, b.day));
        trim(digest.plans, MAX_PLANS);
        return digest;
    }

    private Chat chat(String name, List<CatchUpText.Item> items, Pattern me, long now, int perChat) {
        Chat chat = new Chat();
        chat.name = name;
        chat.messages = items.size();
        Set<String> people = new HashSet<>();
        List<Turn> turns = new ArrayList<>();
        long myLast = Long.MIN_VALUE;
        boolean direct = true;
        for (CatchUpText.Item item : items) {
            people.add(item.sender);
            if (item.sender.equals("Me")) myLast = item.timeMillis;
            else if (!item.sender.equals(name)) direct = false;
            if (MEDIA.matcher(item.text).matches()) { chat.media++; continue; }
            Turn turn = turns.isEmpty() ? null : turns.get(turns.size() - 1);
            if (turn == null || !turn.first().sender.equals(item.sender)
                    || item.timeMillis - turn.last().timeMillis > TURN_GAP) {
                turn = new Turn();
                turns.add(turn);
            }
            turn.items.add(item);
            turn.text = turn.text.isEmpty() ? item.text : turn.text + "\n" + item.text;
        }
        chat.people = people.size();
        for (Turn turn : turns) readWords(turn, people);

        findNeedsAndPlans(items, me, direct, myLast, now);

        List<List<Turn>> conversations = split(turns);
        Map<String, Integer> spread = new HashMap<>(); // in how many conversations a word appears
        for (List<Turn> conversation : conversations) {
            for (String word : wordsOf(conversation).keySet()) spread.put(word, count(spread, word) + 1);
        }
        List<Topic> topics = new ArrayList<>();
        final Map<Topic, Double> weight = new HashMap<>();
        for (List<Turn> conversation : conversations) {
            int area = mainArea(conversation);
            for (Turn turn : conversation) for (CatchUpText.Item item : turn.items) {
                int own = rules.areaOf(item);
                areas.put(item.id, own >= 0 ? own : area);
            }
            score(conversation, me);
            Topic topic = topic(conversation, spread, conversations.size());
            if (topic == null) continue;
            double best = 0;
            for (Turn turn : conversation) best = Math.max(best, turn.score);
            weight.put(topic, best + 0.35 * Math.log(1 + conversation.size()));
            topics.add(topic);
        }
        Collections.sort(topics, (a, b) -> Double.compare(weight.get(b), weight.get(a)));
        trim(topics, perChat);
        Collections.sort(topics, (a, b) -> Long.compare(a.from, b.from));
        chat.topics.addAll(topics);
        chat.otherMessages = chat.messages;
        for (Topic topic : topics) chat.otherMessages -= topic.messages;
        return chat;
    }

    // ---- conversations -------------------------------------------------------------

    /** A long silence starts a new conversation, unless the words show that people came
      * back to the same subject. */
    private static List<List<Turn>> split(List<Turn> turns) {
        List<List<Turn>> parts = new ArrayList<>();
        for (Turn turn : turns) {
            List<Turn> current = parts.isEmpty() ? null : parts.get(parts.size() - 1);
            if (current == null || turn.first().timeMillis
                    - current.get(current.size() - 1).last().timeMillis > CONVERSATION_GAP) {
                current = new ArrayList<>();
                parts.add(current);
            }
            current.add(turn);
        }
        for (int i = 1; i < parts.size(); ) {
            boolean near = parts.get(i).get(0).first().timeMillis
                    - parts.get(i - 1).get(parts.get(i - 1).size() - 1).last().timeMillis < 12 * 60 * MINUTE;
            if (near && overlap(wordsOf(parts.get(i - 1)).keySet(), wordsOf(parts.get(i)).keySet()) >= 0.3) {
                parts.get(i - 1).addAll(parts.remove(i));
            } else {
                i++;
            }
        }
        return parts;
    }

    private static Topic topic(List<Turn> conversation, Map<String, Integer> spread, int conversations) {
        List<Turn> ranked = new ArrayList<>();
        for (Turn turn : conversation) if (turn.score > 0) ranked.add(turn);
        if (ranked.isEmpty()) return null; // nothing but greetings and one-word replies
        Collections.sort(ranked, (a, b) -> Double.compare(b.score, a.score));

        Topic topic = new Topic();
        topic.from = conversation.get(0).first().timeMillis;
        for (Turn turn : conversation) topic.messages += turn.items.size();
        int wanted = Math.max(1, Math.min(4, (int) Math.round(Math.sqrt(ranked.size()))));
        List<Turn> chosen = new ArrayList<>();
        for (Turn turn : ranked) {
            if (chosen.size() == wanted) break;
            boolean repeat = false;
            for (Turn other : chosen) repeat |= overlap(turn.words.keySet(), other.words.keySet()) > 0.6;
            if (!repeat) chosen.add(turn);
        }
        Collections.sort(chosen, (a, b) -> Long.compare(a.first().timeMillis, b.first().timeMillis));
        for (Turn turn : chosen) {
            CatchUpText.Item first = turn.first();
            topic.picks.add(new CatchUpText.Item(first.id, first.chat, first.sender,
                    turn.text.replace('\n', ' '), first.timeMillis));
        }

        final Map<String, Double> strength = new HashMap<>();
        Map<String, String> written = new HashMap<>();
        for (Turn turn : conversation) {
            for (Map.Entry<String, String> word : turn.words.entrySet()) {
                if (Character.isDigit(word.getKey().charAt(0))) continue;
                Double soFar = strength.get(word.getKey());
                strength.put(word.getKey(), (soFar == null ? 0 : soFar)
                        + Math.log(1.5 + (double) conversations / count(spread, word.getKey())));
                if (!written.containsKey(word.getKey())) written.put(word.getKey(), word.getValue());
            }
        }
        List<String> top = new ArrayList<>(strength.keySet());
        Collections.sort(top, (a, b) -> {
            int c = Double.compare(strength.get(b), strength.get(a));
            return c != 0 ? c : b.length() != a.length() ? b.length() - a.length() : a.compareTo(b);
        });
        StringBuilder label = new StringBuilder();
        for (String word : top.subList(0, Math.min(3, top.size()))) {
            if (label.length() > 0) label.append(", ");
            label.append(written.get(word));
        }
        topic.label = label.toString();
        return topic;
    }

    /** The area most of a conversation's messages belong to, so that "ok, on my way" is
      * coloured with the breakdown it answers. */
    private int mainArea(List<Turn> conversation) {
        int[] hits = new int[rules.areaNames.size()];
        int best = -1;
        for (Turn turn : conversation) for (CatchUpText.Item item : turn.items) {
            int area = rules.areaOf(item);
            if (area >= 0) hits[area]++;
        }
        for (int i = 0; i < hits.length; i++) if (hits[i] > 0 && (best < 0 || hits[i] > hits[best])) best = i;
        return best;
    }

    // ---- scoring -------------------------------------------------------------------

    /** How well a turn stands for its conversation: how much its words are shared by the
      * other turns (the idea behind LexRank), plus signs that something was decided,
      * dated, priced, asked or widely answered. */
    private static void score(List<Turn> conversation, Pattern me) {
        int n = conversation.size();
        Map<String, Integer> df = new HashMap<>();
        for (Turn turn : conversation) for (String w : turn.words.keySet()) df.put(w, count(df, w) + 1);
        for (int i = 0; i < n; i++) {
            Turn turn = conversation.get(i);
            int size = turn.words.size();
            boolean signal = DECISION.matcher(turn.text).find() || AMOUNT.matcher(turn.text).find()
                    || TIME.matcher(turn.text).find();
            if (size < 2 && !signal) { turn.score = 0; continue; }
            double shared = 0;
            if (n <= MAX_CENTRALITY) {
                for (int j = 0; j < n; j++) {
                    if (j != i) shared += overlap(turn.words.keySet(), conversation.get(j).words.keySet());
                }
                shared = n > 1 ? Math.min(1, shared / Math.sqrt(n)) : 0;
            } else {
                for (String w : turn.words.keySet()) shared += (double) (df.get(w) - 1) / n;
                shared = Math.min(1, shared);
            }
            double s = 0.6 * shared + 0.6 * Math.min(1, size / 8.0);
            if (DECISION.matcher(turn.text).find()) s += 0.35;
            if (TIME.matcher(turn.text).find() || WEEKDAY.matcher(turn.text).find()) s += 0.25;
            if (AMOUNT.matcher(turn.text).find()) s += 0.2;
            if (LINK.matcher(turn.text).find()) s += 0.1;
            if (me != null && me.matcher(turn.text).find()) s += 0.4;
            Set<String> repliers = new HashSet<>();
            for (int j = i + 1; j < n && conversation.get(j).first().timeMillis
                    - turn.last().timeMillis < 10 * MINUTE; j++) repliers.add(conversation.get(j).first().sender);
            repliers.remove(turn.first().sender);
            s += 0.08 * Math.min(3, repliers.size());
            // Openers set the subject, and closers tend to carry the outcome.
            if (i == 0) s += 0.1;
            if (n > 3 && i >= n - 2) s += 0.1;
            turn.score = s;
        }
    }

    // ---- things to act on ----------------------------------------------------------

    private void findNeedsAndPlans(List<CatchUpText.Item> items, Pattern me, boolean direct, long myLast, long now) {
        Set<String> planned = new HashSet<>();
        for (int i = items.size() - 1; i >= 0; i--) { // newest first: a later message replaces an earlier plan
            CatchUpText.Item item = items.get(i);
            if (item.text.length() > 600 && !rules.isPriority(item)) continue; // forwarded articles and the like
            boolean mine = item.sender.equals("Me");
            if (!mine && rules.isPriority(item)) {
                priority.add(item); // listed once, even if it also asks for something
            } else if (!mine && item.timeMillis > myLast) {
                boolean request = REQUEST.matcher(item.text).find();
                boolean named = me != null && me.matcher(item.text).find();
                if (named || (request && (direct || TO_ALL.matcher(item.text).find()))) needsYou.add(item);
            }
            long day = dayMentioned(item.text, item.timeMillis);
            if (day >= startOfDay(now) && planned.add(day + "|" + topWord(item.text))) {
                Plan plan = new Plan();
                plan.day = day;
                plan.item = item;
                plans.add(plan);
            }
        }
    }

    private static String topWord(String text) {
        String best = "";
        Matcher m = WORD.matcher(text.toLowerCase(Locale.ROOT));
        while (m.find()) {
            String w = m.group();
            if (w.length() > best.length() && !STOP.contains(w) && !Arrays.asList(DAYS).contains(w)) best = w;
        }
        return best;
    }

    /** The day a message talks about, worked out from when it was sent, or -1. */
    static long dayMentioned(String text, long sentAt) {
        String lower = text.toLowerCase(Locale.ROOT);
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(startOfDay(sentAt));
        Matcher dm = DAY_MONTH.matcher(lower), md = MONTH_DAY.matcher(lower);
        boolean dayFirst = dm.find();
        if (dayFirst || md.find()) {
            int day = Integer.parseInt(dayFirst ? dm.group(1) : md.group(2));
            int month = Arrays.asList(MONTHS).indexOf(dayFirst ? dm.group(2) : md.group(1));
            if (day >= 1 && day <= 31) {
                c.set(c.get(Calendar.YEAR), month, day);
                if (c.getTimeInMillis() < sentAt - 60L * 24 * 60 * MINUTE) c.add(Calendar.YEAR, 1);
                return startOfDay(c.getTimeInMillis());
            }
        }
        if (Pattern.compile("\\b(tomorrow|tmrw|tmr|tomoz)\\b").matcher(lower).find()) {
            c.add(Calendar.DAY_OF_MONTH, 1);
            return c.getTimeInMillis();
        }
        Matcher weekday = WEEKDAY.matcher(lower);
        while (weekday.find()) {
            if (weekday.group(1) != null) continue; // "last Friday", "every Friday"
            int target = Arrays.asList(DAYS).indexOf(weekday.group(2)) + 1;
            int ahead = (target - c.get(Calendar.DAY_OF_WEEK) + 7) % 7;
            c.add(Calendar.DAY_OF_MONTH, ahead);
            return c.getTimeInMillis();
        }
        boolean today = Pattern.compile("\\b(tonight|this (morning|arvo|afternoon|evening))\\b").matcher(lower).find()
                || (lower.contains("today") && TIME.matcher(lower).find());
        return today ? c.getTimeInMillis() : -1;
    }

    static long startOfDay(long time) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(time);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    // ---- words ---------------------------------------------------------------------

    private static void readWords(Turn turn, Set<String> people) {
        Set<String> names = new HashSet<>();
        for (String person : people) {
            Matcher m = WORD.matcher(person.toLowerCase(Locale.ROOT));
            while (m.find()) names.add(m.group());
        }
        Matcher m = WORD.matcher(LINK.matcher(turn.text.replace('\u2019', '\'')).replaceAll(" "));
        while (m.find()) {
            String lower = m.group().toLowerCase(Locale.ROOT);
            if (lower.length() < 3 || STOP.contains(lower) || names.contains(lower)) continue;
            String stem = stem(lower);
            if (!turn.words.containsKey(stem)) turn.words.put(stem, lower);
        }
    }

    /** Just enough to match "hall" with "halls" and "book" with "booked". */
    static String stem(String w) {
        if (w.endsWith("'s")) w = w.substring(0, w.length() - 2);
        if (w.length() > 5 && w.endsWith("ing")) return w.substring(0, w.length() - 3);
        if (w.length() > 4 && w.endsWith("ies")) return w.substring(0, w.length() - 3) + "y";
        if (w.length() > 4 && w.endsWith("ed")) return w.substring(0, w.length() - 2);
        if (w.length() > 3 && w.endsWith("s") && !w.endsWith("ss")) return w.substring(0, w.length() - 1);
        return w;
    }

    private static Map<String, String> wordsOf(List<Turn> turns) {
        Map<String, String> all = new HashMap<>();
        for (Turn turn : turns) all.putAll(turn.words);
        return all;
    }

    /** Shared words as a part of what the shorter side could share, dampened by length. */
    private static double overlap(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> small = a.size() <= b.size() ? a : b;
        Set<String> large = small == a ? b : a;
        int shared = 0;
        for (String w : small) if (large.contains(w)) shared++;
        return shared / Math.sqrt((double) a.size() * b.size());
    }

    private static Pattern namePattern(List<String> names) {
        StringBuilder any = new StringBuilder();
        for (String name : names) {
            if (name.trim().isEmpty()) continue;
            if (any.length() > 0) any.append('|');
            any.append(Pattern.quote(name.trim()));
        }
        return any.length() == 0 ? null
                : Pattern.compile("(?<![\\p{L}\\p{N}])(" + any + ")(?![\\p{L}\\p{N}])", Pattern.CASE_INSENSITIVE);
    }

    private static int count(Map<String, Integer> map, String key) {
        Integer n = map.get(key);
        return n == null ? 0 : n;
    }

    private static void trim(List<?> list, int max) {
        while (list.size() > max) list.remove(list.size() - 1);
    }
}
