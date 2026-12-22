package com.campusrent.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class Dates {

    private Dates() {
    }

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter DATETIME_SHORT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    public static String format(LocalDate date) {
        return date == null ? "" : date.format(DATE);
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(DATETIME);
    }

    public static String shortTime(String text) {
        if (text == null || text.length() < 16) {
            return text == null ? "" : text;
        }
        return text.substring(5, 16);
    }

    public static LocalDate parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim(), DATE);
        } catch (Exception ex) {
            return null;
        }
    }

    public static LocalDateTime parseDateTime(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(text.trim(), DATETIME);
        } catch (Exception ex) {
            return null;
        }
    }

    public static String now() {
        return LocalDateTime.now().format(DATETIME);
    }

    public static String today() {
        return LocalDate.now().format(DATE);
    }
}
