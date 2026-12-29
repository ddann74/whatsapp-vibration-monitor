package com.whatsapp.vibrationmonitor;

/** The colours for areas and chats, and for people. Red is left out because it marks
  * priority messages. */
public final class DigestColors {

    private static final int[] TAGS = {0xFFFFA040, 0xFF64B5F6, 0xFF81C784, 0xFFBA9BE8,
            0xFFFFE066, 0xFFBC8F6F, 0xFFE8E8E8};
    // The same colours as emoji, for notifications, where Android decides the text colour.
    private static final String[] SQUARES = {"\uD83D\uDFE7", "\uD83D\uDFE6", "\uD83D\uDFE9", "\uD83D\uDFEA",
            "\uD83D\uDFE8", "\uD83D\uDFEB", "\u2B1C"};
    private static final int[] PEOPLE = {0xFF80D8FF, 0xFFFFD180, 0xFFFF9E9E, 0xFFB9F6CA,
            0xFFE1BEE7, 0xFFFFF59D, 0xFFA7FFEB, 0xFFFFCCBC, 0xFFC5CAE9, 0xFFF8BBD0};

    private DigestColors() {}

    public static int tag(int number) { return TAGS[number % TAGS.length]; }

    public static String square(int number) { return SQUARES[number % SQUARES.length]; }

    public static int person(int number) { return PEOPLE[number % PEOPLE.length]; }
}
