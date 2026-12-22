package br.modminecraft.client.screen.rpg;

import java.math.BigInteger;

/** Números de qualquer tamanho como texto. A forma curta nunca arredonda para cima. */
final class NumberText {
    private static final String[] SUFFIXES = {"", "K", "M", "B"};
    private static final int DIGITS = 3;

    private NumberText() {}

    static String shorten(BigInteger value, char decimal) {
        String digits = value.toString();
        if (digits.length() <= DIGITS) {
            return digits;
        }
        int group = (digits.length() - 1) / DIGITS;
        if (group >= SUFFIXES.length) {
            return digits.charAt(0) + "" + decimal + digits.substring(1, DIGITS) + "e" + (digits.length() - 1);
        }
        int whole = digits.length() - group * DIGITS;
        String rest = digits.substring(whole, DIGITS);
        return digits.substring(0, whole) + (rest.isEmpty() ? "" : decimal + rest) + SUFFIXES[group];
    }

    static String full(BigInteger value, char separator) {
        StringBuilder text = new StringBuilder(value.toString());
        for (int i = text.length() - DIGITS; i > 0; i -= DIGITS) {
            text.insert(i, separator);
        }
        return text.toString();
    }
}
