package br.modminecraft.client.screen.rpg;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NumberTextTest {
    private static String shorten(String value) {
        return NumberText.shorten(new BigInteger(value), ',');
    }

    @Test
    void shortensWithoutRoundingUp() {
        assertEquals("0", shorten("0"));
        assertEquals("999", shorten("999"));
        assertEquals("1,00K", shorten("1000"));
        assertEquals("99,9K", shorten("99999"));
        assertEquals("999K", shorten("999999"));
        assertEquals("1,00M", shorten("1000000"));
        assertEquals("2,14B", shorten("2147483648"));
        assertEquals("999B", shorten("999999999999"));
        assertEquals("9,22e18", shorten("9223372036854775808"));
    }

    @Test
    void fullKeepsEveryDigit() {
        assertEquals("7", NumberText.full(BigInteger.valueOf(7), '.'));
        assertEquals("999", NumberText.full(BigInteger.valueOf(999), '.'));
        assertEquals("1.000.005", NumberText.full(BigInteger.valueOf(1000005), '.'));
    }
}
