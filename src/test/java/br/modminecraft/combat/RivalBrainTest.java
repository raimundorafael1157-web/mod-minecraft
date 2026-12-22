package br.modminecraft.combat;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Lutas simuladas em uma linha: valida as decisões da IA, não a movimentação do jogo. */
class RivalBrainTest {
    private static final double SPEED = 0.2;

    private static final class Simulation {
        final DuelMatch match = new DuelMatch();
        final RivalBrain rival;
        final RivalBrain player;
        final EnumSet<FighterState> rivalStates = EnumSet.noneOf(FighterState.class);
        double distance = CombatBalance.START_DISTANCE;
        int longestPassive;
        private int passive;

        Simulation(long seed, boolean activePlayer) {
            rival = new RivalBrain(new Random(seed));
            player = activePlayer ? new RivalBrain(new Random(seed * 31 + 7)) : null;
        }

        void run(int maxTicks) {
            for (int i = 0; i < maxTicks && match.outcome() == null; i++) {
                step();
            }
        }

        void step() {
            if (match.acceptsInput()) {
                var sightOfPlayer = RivalBrain.Sight.of(match.player());
                var sightOfRival = RivalBrain.Sight.of(match.rival());
                move(match.rival(), rival.tick(match.rival(), sightOfPlayer, distance));
                if (player != null) {
                    move(match.player(), player.tick(match.player(), sightOfRival, distance));
                }
            }
            match.tick(true, true);
            boolean playerHits = match.player().isStriking() && distance <= 3.3;
            boolean rivalHits = match.rival().isStriking() && distance <= 3.3;
            if (playerHits) hit(true);
            if (rivalHits) hit(false);
            match.checkKnockout();
            FighterState s = match.rival().state();
            rivalStates.add(s);
            passive = match.acceptsInput() && s != FighterState.ATTACKING && !s.isReeling() ? passive + 1 : 0;
            longestPassive = Math.max(longestPassive, passive);
        }

        private void hit(boolean byPlayer) {
            AttackType attack = (byPlayer ? match.player() : match.rival()).attack();
            if (match.land(byPlayer, attack, true) == HitResult.HIT) distance += attack.knockback;
        }

        private void move(Fighter f, RivalBrain.Move m) {
            distance = Math.max(0.8, distance - m.forward() * SPEED * f.state().moveFactor);
        }
    }

    @Test
    void defeatsAnIdlePlayer() {
        for (long seed = 0; seed < 50; seed++) {
            Simulation s = new Simulation(seed, false);
            s.run(20 * 120);
            assertEquals(DuelMatch.Outcome.DEFEAT, s.match.outcome(), "seed " + seed);
        }
    }

    @Test
    void canLoseAndUsesEveryResource() {
        int victories = 0;
        int defeats = 0;
        EnumSet<FighterState> seen = EnumSet.noneOf(FighterState.class);
        for (long seed = 0; seed < 200; seed++) {
            Simulation s = new Simulation(seed, true);
            s.run(20 * 180);
            assertNotNull(s.match.outcome(), "luta sem fim, seed " + seed);
            if (s.match.outcome() == DuelMatch.Outcome.VICTORY) victories++;
            if (s.match.outcome() == DuelMatch.Outcome.DEFEAT) defeats++;
            seen.addAll(s.rivalStates);
            assertTrue(s.longestPassive < 160, "parado por " + s.longestPassive + " ticks, seed " + seed);
        }
        assertTrue(victories > 60 && defeats > 60, victories + " x " + defeats);
        assertTrue(seen.containsAll(EnumSet.of(FighterState.ATTACKING, FighterState.GUARDING,
                FighterState.DODGING, FighterState.CHARGING, FighterState.LAUNCHED)), seen.toString());
    }

    @Test
    void neverReactsBeforeMinimumReactionTime() {
        for (long seed = 0; seed < 500; seed++) {
            RivalBrain brain = new RivalBrain(new Random(seed));
            assertTrue(brain.reactionDelay() >= 6 && brain.reactionDelay() <= 12);
            Fighter self = new Fighter();
            // Longe do alcance de ataque, mas perto o bastante para ser ameaçado.
            for (int i = 0; i < 30; i++) {
                brain.tick(self, new RivalBrain.Sight(false), 4);
                self.tick(true);
            }
            for (int i = 0; i < CombatBalance.AI_MIN_REACTION; i++) {
                brain.tick(self, new RivalBrain.Sight(true), 4);
                self.tick(true);
                assertEquals(FighterState.IDLE, self.state(), "reagiu em " + i + " ticks");
            }
        }
    }

    @Test
    void defenseRatesFollowConfiguration() {
        int guards = 0;
        int dodges = 0;
        int trials = 4000;
        for (long seed = 0; seed < trials; seed++) {
            RivalBrain brain = new RivalBrain(new Random(seed));
            Fighter self = new Fighter();
            boolean guarded = false;
            boolean dodged = false;
            for (int i = 0; i < 25; i++) {
                brain.tick(self, new RivalBrain.Sight(true), 4);
                guarded |= self.state() == FighterState.GUARDING;
                dodged |= self.state() == FighterState.DODGING;
                self.tick(true);
            }
            if (guarded) guards++;
            if (dodged) dodges++;
        }
        assertEquals(0.30, guards / (double) trials, 0.03);
        assertEquals(0.15, dodges / (double) trials, 0.03);
    }
}
