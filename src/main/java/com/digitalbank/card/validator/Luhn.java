package com.digitalbank.card.validator;

public final class Luhn {

    private Luhn() {
    }

    public static int checkDigit(String digits) {
        return (10 - sum(digits + "0") % 10) % 10;
    }

    public static boolean isValid(String number) {
        return number != null && number.matches("[0-9]{12,19}") && sum(number) % 10 == 0;
    }

    private static int sum(String number) {
        int sum = 0;
        for (int i = 0; i < number.length(); i++) {
            int digit = number.charAt(number.length() - 1 - i) - '0';
            if (i % 2 == 1) {
                digit = digit * 2 > 9 ? digit * 2 - 9 : digit * 2;
            }
            sum += digit;
        }
        return sum;
    }
}
