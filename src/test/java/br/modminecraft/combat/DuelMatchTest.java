package br.modminecraft.combat;

import org.junit.jupiter.api.Test;

import static br.modminecraft.combat.AttackType.*;
import static org.junit.jupiter.api.Assertions.*;

class DuelMatchTest {
    private final DuelMatch match = new DuelMatch();

    private void tick(int n) {
        for (int i = 0; i < n; i++) match.tick(true, true);
    }

    @Test
    void countdownLastsThreeSecondsWithoutInput() {
        tick(59);
        assertFalse(match.acceptsInput());
        tick(1);
        assertTrue(match.acceptsInput());
        assertEquals(0, match.fightTicks());
    }

    @Test
    void victoryFlowAndStatistics() {
        tick(60);
        for (AttackType a : new AttackType[]{JAB, CROSS, KICK, FINISHER}) {
            assertEquals(HitResult.HIT, match.land(true, a, true));
            tick(1);
        }
        assertEquals(4, match.playerStats().maxCombo());
        assertEquals(24, match.playerStats().damage());
        tick(80);
        assertEquals(0, match.playerStats().combo(), "combo encerra quando o rival se recupera");
        while (!match.rival().isKnockedOut()) match.land(true, CHARGED, true);
        match.checkKnockout();
        assertEquals(DuelMatch.Outcome.VICTORY, match.outcome());
        assertEquals(100, match.playerStats().damage(), 1e-3, "dano não conta além da vida restante");
        assertEquals(DuelMatch.Phase.KNOCKOUT, match.phase());
        int time = match.fightTicks();
        tick(60);
        assertEquals(DuelMatch.Phase.RESULTS, match.phase());
        assertEquals(time, match.fightTicks(), "o relógio para no nocaute");
    }

    @Test
    void defeatAndDraw() {
        tick(60);
        while (!match.player().isKnockedOut()) match.land(false, CHARGED, true);
        match.checkKnockout();
        assertEquals(DuelMatch.Outcome.DEFEAT, match.outcome());

        DuelMatch draw = new DuelMatch();
        for (int i = 0; i < 60; i++) draw.tick(true, true);
        while (!draw.player().isKnockedOut()) {
            draw.land(false, CHARGED, true);
            draw.land(true, CHARGED, true);
        }
        draw.checkKnockout();
        assertEquals(DuelMatch.Outcome.DRAW, draw.outcome());
    }

    @Test
    void rematchStartsClean() {
        tick(60);
        match.land(true, CHARGED, true);
        DuelMatch next = new DuelMatch();
        assertEquals(100, next.rival().health());
        assertEquals(0, next.playerStats().damage());
        assertEquals(DuelMatch.Phase.COUNTDOWN, next.phase());
        assertNull(next.outcome());
    }

    @Test
    void blockedHitsDoNotCountAsCombo() {
        tick(60);
        match.rival().setGuard(true);
        assertEquals(HitResult.BLOCKED, match.land(true, JAB, true));
        assertEquals(0, match.playerStats().maxCombo());
        assertEquals(1, match.playerStats().damage(), 1e-4);
    }

    @Test
    void simultaneousStrikesTradeAndEachLandsOnce() {
        tick(60);
        for (Fighter f : new Fighter[]{match.player(), match.rival()}) {
            f.pressAttack();
            f.releaseAttack();
        }
        int trades = 0;
        for (int i = 0; i < 30; i++) {
            tick(1);
            boolean player = match.player().isStriking();
            boolean rival = match.rival().isStriking();
            assertEquals(player, rival);
            if (player) {
                assertEquals(HitResult.HIT, match.land(true, JAB, true));
                assertEquals(HitResult.HIT, match.land(false, JAB, true));
                trades++;
            }
        }
        assertEquals(1, trades);
        assertEquals(96, match.player().health());
        assertEquals(96, match.rival().health());
    }

    @Test
    void damageFactorScalesTheHitAndTheStatistics() {
        tick(60);
        match.land(true, JAB, true, 1.5F);
        assertEquals(94, match.rival().health(), 1e-4);
        assertEquals(6, match.playerStats().damage(), 1e-4);
        match.land(false, JAB, true, 0.5F);
        assertEquals(98, match.player().health(), 1e-4);
    }
}
