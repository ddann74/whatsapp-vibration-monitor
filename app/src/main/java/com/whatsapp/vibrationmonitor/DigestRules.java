package com.whatsapp.vibrationmonitor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the user has told the digest to look for: their own names, priority words and
  * people, and areas. No Android dependencies, so it can be unit tested on a plain JVM. */
public final class DigestRules {

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N}']*");

    public final List<String> names;
    public final List<String> priorityPeople;
    private final List<List<String>> priorityWords = new ArrayList<>();
    public final List<String> areaNames = new ArrayList<>();
    private final List<List<List<String>>> areaWords = new ArrayList<>();

    /** @param names comma-separated names for the user
      * @param priorityWords comma-separated words or phrases
      * @param priorityPeople comma-separated names of senders or chats
      * @param areas one per line, "Maintenance: breakdown, belt, line 2" */
    public DigestRules(String names, String priorityWords, String priorityPeople, String areas) {
        this.names = split(names);
        this.priorityPeople = split(priorityPeople);
        for (String word : split(priorityWords)) this.priorityWords.add(tokens(word));
        Map<String, List<List<String>>> byName = new LinkedHashMap<>();
        for (String line : areas.split("\n")) {
            int colon = line.indexOf(':');
            String name = (colon < 0 ? line : line.substring(0, colon)).trim();
            if (name.isEmpty()) continue;
            List<List<String>> words = byName.get(name);
            if (words == null) { words = new ArrayList<>(); byName.put(name, words); words.add(tokens(name)); }
            if (colon >= 0) for (String word : split(line.substring(colon + 1))) words.add(tokens(word));
        }
        for (Map.Entry<String, List<List<String>>> area : byName.entrySet()) {
            areaNames.add(area.getKey());
            areaWords.add(area.getValue());
        }
    }

    public boolean isPriority(CatchUpText.Item item) {
        for (String person : priorityPeople) {
            if (person.equalsIgnoreCase(item.sender) || person.equalsIgnoreCase(item.chat)) return true;
        }
        List<String> text = tokens(item.text);
        for (List<String> word : priorityWords) if (contains(text, word, true)) return true;
        return false;
    }

    /** The first area whose words appear in the message, else in the chat's name, else -1. */
    public int areaOf(CatchUpText.Item item) {
        int area = areaIn(item.text);
        return area >= 0 ? area : areaIn(item.chat);
    }

    private int areaIn(String s) {
        List<String> text = tokens(s);
        for (int i = 0; i < areaWords.size(); i++) {
            for (List<String> word : areaWords.get(i)) if (contains(text, word, false)) return i;
        }
        return -1;
    }

    private static boolean contains(List<String> text, List<String> phrase, boolean skipNegated) {
        if (phrase.isEmpty()) return false;
        for (int i = 0; i + phrase.size() <= text.size(); i++) {
            boolean all = true;
            for (int j = 0; all && j < phrase.size(); j++) all = similar(text.get(i + j), phrase.get(j));
            if (!all) continue;
            String before = i > 0 ? text.get(i - 1) : "";
            boolean negated = before.equals("not") || before.equals("isn't") || before.equals("isnt") || before.equals("no");
            if (!(skipNegated && negated)) return true;
        }
        return false;
    }

    /** Same word allowing for its ending ("leak", "leaking") or, in longer words, one typo
      * ("urgent", "urgnet"). Short words and numbers must match, or "line 2" would match
      * "line 3". */
    static boolean similar(String word, String wanted) {
        if (word.equals(wanted) || Digest.stem(word).equals(Digest.stem(wanted))) return true;
        if (wanted.length() < 5 || word.charAt(0) != wanted.charAt(0)) return false;
        if (word.startsWith(wanted)) return true;
        return wanted.length() >= 6 && word.length() >= 5 && oneTypo(word, wanted);
    }

    /** One letter added, missing or changed, or two neighbours swapped. */
    private static boolean oneTypo(String a, String b) {
        int i = 0, endA = a.length(), endB = b.length();
        if (Math.abs(endA - endB) > 1) return false;
        while (i < endA && i < endB && a.charAt(i) == b.charAt(i)) i++;
        while (endA > i && endB > i && a.charAt(endA - 1) == b.charAt(endB - 1)) { endA--; endB--; }
        int restA = endA - i, restB = endB - i;
        if (restA <= 1 && restB <= 1) return true;
        return restA == 2 && restB == 2 && a.charAt(i) == b.charAt(i + 1) && a.charAt(i + 1) == b.charAt(i);
    }

    private static List<String> tokens(String s) {
        List<String> out = new ArrayList<>();
        Matcher m = WORD.matcher(s.toLowerCase(Locale.ROOT).replace('\u2019', '\''));
        while (m.find()) out.add(m.group());
        return out;
    }

    private static List<String> split(String s) {
        List<String> out = new ArrayList<>();
        for (String part : s.split("[,\n]")) if (!part.trim().isEmpty()) out.add(part.trim());
        return out;
    }
}
