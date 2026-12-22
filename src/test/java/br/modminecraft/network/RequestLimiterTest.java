package br.modminecraft.network;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestLimiterTest {
    @Test
    void floodIsAcceptedOncePerInterval() {
        RequestLimiter<String> limiter = new RequestLimiter<>(20);
        int accepted = 0;
        for (int tick = 0; tick < 100; tick++) {
            for (int i = 0; i < 50; i++) {
                accepted += limiter.allow("a", tick) ? 1 : 0;
            }
        }
        assertTrue(accepted == 5, "aceitos: " + accepted);
    }

    @Test
    void playersDoNotShareTheLimit() {
        RequestLimiter<String> limiter = new RequestLimiter<>(20);
        assertTrue(limiter.allow("a", 0));
        assertFalse(limiter.allow("a", 19));
        assertTrue(limiter.allow("b", 19));
        assertTrue(limiter.allow("a", 20));
    }
}
