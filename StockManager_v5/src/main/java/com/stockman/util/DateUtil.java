package com.stockman.util;

import java.text.SimpleDateFormat;
import java.sql.Timestamp;
import java.util.Date;

/**
 * Date formatting utilities for consistent display across the application.
 */
public class DateUtil {

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("dd MMM yyyy");
    private static final SimpleDateFormat DATE_TIME_FORMAT = new SimpleDateFormat("dd MMM yyyy, hh:mm a");
    private static final SimpleDateFormat SHORT_FORMAT = new SimpleDateFormat("dd/MM/yyyy");

    private DateUtil() {}

    /** Formats a Timestamp as "06 Oct 2026". */
    public static String formatDate(Timestamp ts) {
        if (ts == null) return "--";
        synchronized (DATE_FORMAT) {
            return DATE_FORMAT.format(ts);
        }
    }

    /** Formats a Date as "06 Oct 2026". */
    public static String formatDate(Date date) {
        if (date == null) return "--";
        synchronized (DATE_FORMAT) {
            return DATE_FORMAT.format(date);
        }
    }

    /** Formats a Timestamp as "06 Oct 2026, 10:30 AM". */
    public static String formatDateTime(Timestamp ts) {
        if (ts == null) return "--";
        synchronized (DATE_TIME_FORMAT) {
            return DATE_TIME_FORMAT.format(ts);
        }
    }

    /** Formats a Timestamp as "06/10/2026". */
    public static String formatShort(Timestamp ts) {
        if (ts == null) return "--";
        synchronized (SHORT_FORMAT) {
            return SHORT_FORMAT.format(ts);
        }
    }

    /** Returns a human-readable relative time string like "2 hours ago". */
    public static String timeAgo(Timestamp ts) {
        if (ts == null) return "--";
        long diff = System.currentTimeMillis() - ts.getTime();
        long seconds = diff / 1000;
        if (seconds < 60) return "Just now";
        long minutes = seconds / 60;
        if (minutes < 60) return minutes + (minutes == 1 ? " minute ago" : " minutes ago");
        long hours = minutes / 60;
        if (hours < 24) return hours + (hours == 1 ? " hour ago" : " hours ago");
        long days = hours / 24;
        if (days < 30) return days + (days == 1 ? " day ago" : " days ago");
        return formatDate(ts);
    }
}
