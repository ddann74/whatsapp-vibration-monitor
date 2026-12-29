package com.whatsapp.vibrationmonitor;

import static org.junit.Assert.assertEquals;

import java.util.Calendar;
import java.util.TimeZone;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ReportTimesTest {
    private TimeZone before;

    @Before
    public void useZoneWithDaylightSaving() {
        before = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Australia/Melbourne"));
    }

    @After
    public void restoreZone() { TimeZone.setDefault(before); }

    private static long at(int month, int day, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, month - 1, day, hour, minute);
        return c.getTimeInMillis();
    }

    @Test
    public void dailyIsTodayOnceTheTimeHasPassed() {
        assertEquals(at(12, 30, 7, 0), ReportTimes.lastDaily(at(12, 30, 7, 0), 7, 0));
        assertEquals(at(12, 29, 7, 0), ReportTimes.lastDaily(at(12, 30, 6, 59), 7, 0));
        assertEquals(at(12, 31, 7, 0), ReportTimes.next(at(12, 30, 7, 0), 7, 0));
        assertEquals(at(12, 30, 7, 0), ReportTimes.next(at(12, 30, 6, 59), 7, 0));
    }

    @Test
    public void weeklyIsTheMostRecentSunday() {
        assertEquals(at(12, 27, 7, 0), ReportTimes.lastSunday(at(12, 30, 9, 0), 7, 0));
        assertEquals(at(12, 27, 7, 0), ReportTimes.lastSunday(at(12, 27, 7, 0), 7, 0));
        assertEquals(at(12, 20, 7, 0), ReportTimes.lastSunday(at(12, 27, 6, 0), 7, 0));
    }

    @Test
    public void clockTimeHoldsAcrossDaylightSaving() { // clocks go forward on 4 October 2026
        assertEquals(at(10, 3, 7, 0), ReportTimes.daysBefore(at(10, 4, 7, 0), 1));
        assertEquals(at(9, 27, 7, 0), ReportTimes.daysBefore(at(10, 4, 7, 0), 7));
        assertEquals(at(10, 4, 7, 0), ReportTimes.next(at(10, 3, 12, 0), 7, 0));
    }
}
