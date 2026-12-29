package com.whatsapp.vibrationmonitor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class CatchUpTextTest {
    @Test
    public void unreadCountIsNotPartOfTheChatName() {
        assertEquals("Family", CatchUpText.cleanChatName("Family (3 messages)"));
        assertEquals("Family", CatchUpText.cleanChatName("Family (1 new message)"));
        assertEquals("Team (2026)", CatchUpText.cleanChatName("\u200eTeam (2026)"));
        assertEquals("", CatchUpText.cleanChatName(null));
    }

    @Test
    public void groupsByChatAndSortsByTime() {
        String text = CatchUpText.transcript(Arrays.asList(
                new CatchUpText.Item(1, "Family", "Mum", "second", 120_000),
                new CatchUpText.Item(2, "Work", "Dave", "hello", 60_000),
                new CatchUpText.Item(3, "Family", "Me", "first", 60_000)));
        assertTrue(text.startsWith("=== Family ==="));
        assertTrue(text.indexOf("Me: first") < text.indexOf("Mum: second"));
        assertTrue(text.indexOf("Mum: second") < text.indexOf("=== Work ==="));
    }
}
