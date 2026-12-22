package com.campusrent.util;

import java.security.MessageDigest;

public final class Passwords {

    private static final String SALT = "campus-rental::2026";

    private Passwords() {
    }

    public static String hash(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((SALT + raw).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("口令摘要失败", ex);
        }
    }

    public static boolean matches(String raw, String stored) {
        return stored != null && stored.equals(hash(raw));
    }
}
