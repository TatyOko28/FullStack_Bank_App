package com.digitalbank.account.validator;

import java.math.BigInteger;
import java.util.Locale;

/** Génère et vérifie des IBAN au format français (clé RIB + clé ISO 7064 modulo 97). */
public final class Iban {

    /** Code banque et guichet fictifs. */
    private static final String BANK = "99999";
    private static final String BRANCH = "00001";
    private static final BigInteger NINETY_SEVEN = BigInteger.valueOf(97);

    private Iban() {
    }

    public static String generate(long accountNumber) {
        String account = String.format("%011d", accountNumber);
        long rib = 97 - (89 * Long.parseLong(BANK) + 15 * Long.parseLong(BRANCH) + 3 * accountNumber) % 97;
        String bban = BANK + BRANCH + account + String.format("%02d", rib);
        int check = 98 - mod97(bban + "FR00");
        return "FR" + String.format("%02d", check) + bban;
    }

    public static boolean isValid(String iban) {
        return iban != null && iban.matches("[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}")
                && mod97(iban.substring(4) + iban.substring(0, 4)) == 1;
    }

    public static String normalize(String iban) {
        return iban.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
    }

    private static int mod97(String value) {
        StringBuilder digits = new StringBuilder();
        value.chars().forEach(c -> digits.append(Character.getNumericValue(c)));
        return new BigInteger(digits.toString()).mod(NINETY_SEVEN).intValue();
    }
}
