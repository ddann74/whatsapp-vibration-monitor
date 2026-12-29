package com.whatsapp.vibrationmonitor;

import java.util.Calendar;

/** Date arithmetic for the daily and Sunday reports. Uses Calendar rather than fixed
  * 24-hour steps so the reports stay at the same clock time across daylight saving. No
  * Android dependencies, so it can be unit tested on a plain JVM. */
public final class ReportTimes {

    private ReportTimes() {}

    /** The latest report time that has already passed. */
    public static long lastDaily(long now, int hour, int minute) {
        Calendar c = at(now, hour, minute);
        if (c.getTimeInMillis() > now) c.add(Calendar.DAY_OF_MONTH, -1);
        return c.getTimeInMillis();
    }

    /** The latest Sunday report time that has already passed. */
    public static long lastSunday(long now, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(lastDaily(now, hour, minute));
        while (c.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) c.add(Calendar.DAY_OF_MONTH, -1);
        return c.getTimeInMillis();
    }

    public static long next(long now, int hour, int minute) {
        return daysBefore(lastDaily(now, hour, minute), -1);
    }

    public static long daysBefore(long time, int days) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(time);
        c.add(Calendar.DAY_OF_MONTH, -days);
        return c.getTimeInMillis();
    }

    private static Calendar at(long day, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(day);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }
}
