package com.example.foundit.util;

/**
 * Checks the optional contact phone typed on the register, profile and report screens.
 * Allowed: digits and spaces, with an optional leading "+", and 6 to 15 digits in total.
 */
public final class PhoneNumbers {

    private static final int MIN_DIGITS = 6;
    private static final int MAX_DIGITS = 15;   // longest international number (E.164)

    private PhoneNumbers() {
    }

    /** Empty counts as valid, because the phone is optional. */
    public static boolean isValidOrEmpty(String phone) {
        String p = clean(phone);
        return p.isEmpty() || isValid(p);
    }

    public static boolean isValid(String phone) {
        String p = clean(phone);
        int digits = 0;
        for (int i = 0; i < p.length(); i++) {
            char ch = p.charAt(i);
            if (ch >= '0' && ch <= '9') {
                digits++;
            } else if (ch == '+') {
                if (i != 0) return false;
            } else if (ch != ' ') {
                return false;
            }
        }
        return digits >= MIN_DIGITS && digits <= MAX_DIGITS;
    }

    /** Trims and collapses repeated spaces: " +389  70 555 " becomes "+389 70 555". */
    public static String clean(String phone) {
        return phone == null ? "" : phone.trim().replaceAll(" +", " ");
    }
}
