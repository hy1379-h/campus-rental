package com.campusrent.util;

import java.util.HashMap;
import java.util.Map;

public final class Pinyin {

    private Pinyin() {
    }

    private static final int[] SECTION_START = {
            0xB0A1, 0xB0C5, 0xB2C1, 0xB4EE, 0xB6EA, 0xB7A2, 0xB8C1, 0xB9FE,
            0xBBF7, 0xBFA6, 0xC0AC, 0xC2E8, 0xC4C3, 0xC5B6, 0xC5BE, 0xC6DA,
            0xC8BB, 0xC8F6, 0xCBFA, 0xCDDA, 0xCEF4, 0xD1B9, 0xD4D1, 0xD7FA
    };
    private static final String LETTERS = "ABCDEFGHJKLMNOPQRSTWXYZ";

    private static final Map<Character, Character> SURNAME_FIX = new HashMap<Character, Character>();

    static {
        SURNAME_FIX.put('曾', 'Z');
        SURNAME_FIX.put('单', 'S');
        SURNAME_FIX.put('解', 'X');
        SURNAME_FIX.put('查', 'Z');
        SURNAME_FIX.put('仇', 'Q');
        SURNAME_FIX.put('区', 'O');
        SURNAME_FIX.put('朴', 'P');
        SURNAME_FIX.put('乐', 'Y');
        SURNAME_FIX.put('覃', 'Q');
        SURNAME_FIX.put('翟', 'Z');
        SURNAME_FIX.put('缪', 'M');
        SURNAME_FIX.put('盖', 'G');
        SURNAME_FIX.put('重', 'C');
        SURNAME_FIX.put('召', 'S');
    }

    public static char firstLetter(String name) {
        if (name == null || name.isEmpty()) {
            return '#';
        }
        char c = name.charAt(0);
        if (c >= 'A' && c <= 'Z') {
            return c;
        }
        if (c >= 'a' && c <= 'z') {
            return Character.toUpperCase(c);
        }
        Character fixed = SURNAME_FIX.get(c);
        if (fixed != null) {
            return fixed;
        }
        try {
            byte[] bytes = String.valueOf(c).getBytes("GBK");
            if (bytes.length != 2) {
                return '#';
            }
            int code = ((bytes[0] & 0xFF) << 8) | (bytes[1] & 0xFF);
            if (code < SECTION_START[0] || code > SECTION_START[SECTION_START.length - 1]) {
                return '#';
            }
            for (int i = SECTION_START.length - 2; i >= 0; i--) {
                if (code >= SECTION_START[i]) {
                    return LETTERS.charAt(i);
                }
            }
        } catch (Exception ignore) {

        }
        return '#';
    }

    public static boolean isLetter(String value) {
        return value != null && value.length() == 1 && value.charAt(0) >= 'A' && value.charAt(0) <= 'Z';
    }
}
