package com.digitalbank.common.util;

import java.security.SecureRandom;

/** Références lisibles, sans caractères ambigus (0/O, 1/I). */
public final class References {

    private static final char[] ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private References() {
    }

    public static String next(String prefix) {
        StringBuilder value = new StringBuilder(prefix).append('-');
        for (int i = 0; i < 12; i++) {
            value.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return value.toString();
    }
}
