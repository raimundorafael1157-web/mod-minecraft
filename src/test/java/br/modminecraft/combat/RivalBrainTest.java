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

    /** Primeira reação a um ataque novo que começa depois de {@code quiet} ticks; -1 se não reagiu. */
    private static int reactionTime(long seed, int quiet) {
        RivalBrain brain = new RivalBrain(new Random(seed));
        Fighter self = new Fighter();
        for (int i = 0; i < quiet + 30; i++) {
            brain.tick(self, new RivalBrain.Sight(i >= quiet), 4);
            if (self.state() != FighterState.IDLE) {
                return i - quiet;
            }
            self.tick(true);
        }
        return -1;
    }

    @Test
    void reactionStaysInsideConfiguredWindow() {
        int reactions = 0;
        for (long seed = 0; seed < 2000; seed++) {
            int time = reactionTime(seed, 20 + (int) (seed % 5));
            if (time >= 0) {
                reactions++;
                assertTrue(time >= CombatBalance.AI_MIN_REACTION && time <= CombatBalance.AI_MAX_REACTION, "reagiu em " + time);
            }
        }
        assertTrue(reactions > 600, "reações: " + reactions);
    }

    @Test
    void eachAttackIsASeparateOpportunity() {
        int guards = 0;
        int trials = 4000;
        for (long seed = 0; seed < trials; seed++) {
            RivalBrain brain = new RivalBrain(new Random(seed));
            Fighter self = new Fighter();
            boolean guarded = false;
            for (int i = 0; i < 40; i++) {
                brain.tick(self, new RivalBrain.Sight(1 + Math.min(1, i / 20)), 4);
                guarded |= self.state() == FighterState.GUARDING;
                self.tick(true);
            }
            if (guarded) guards++;
        }
        // Duas chances de 30%.
        assertEquals(1 - 0.7 * 0.7, guards / (double) trials, 0.04);
    }

    @Test
    void guardIsNotHeldForeverUnderConstantAttack() {
        for (long seed = 0; seed < 300; seed++) {
            RivalBrain brain = new RivalBrain(new Random(seed));
            Fighter self = new Fighter();
            for (int i = 0; i < 2000; i++) {
                brain.tick(self, new RivalBrain.Sight(1 + i / 10), 4);
                self.tick(true);
                assertTrue(self.state() != FighterState.GUARDING || self.stateTicks() < 60, "seed " + seed);
            }
        }
    }

    @Test
    void neverDodgesIntoTheBarrier() {
        int dodges = 0;
        for (long seed = 0; seed < 1000; seed++) {
            boolean leftBlocked = seed % 2 == 0;
            RivalBrain.Room room = leftBlocked ? new RivalBrain.Room(0.5, 20, 20) : new RivalBrain.Room(20, 0.5, 20);
            RivalBrain brain = new RivalBrain(new Random(seed));
            Fighter self = new Fighter();
            for (int i = 0; i < 25; i++) {
                RivalBrain.Move move = brain.tick(self, new RivalBrain.Sight(true), 4, room);
                if (move.dodged()) {
                    dodges++;
                    assertEquals(leftBlocked, move.strafe() < 0, "seed " + seed);
                }
                self.tick(true);
            }
        }
        assertTrue(dodges > 50, "esquivas: " + dodges);
    }

    @Test
    void doesNotSwingAtTargetsOutOfReach() {
        for (long seed = 0; seed < 200; seed++) {
            RivalBrain brain = new RivalBrain(new Random(seed));
            Fighter self = new Fighter();
            for (int i = 0; i < 400; i++) {
                // O alvo fica perto o bastante para provocar o ataque e foge para longe.
                double distance = i % 80 < 6 ? 2 : 7;
                int before = self.attackSerial();
                brain.tick(self, new RivalBrain.Sight(false), distance);
                assertTrue(distance < 3 || self.attackSerial() == before, "bateu no vazio, seed " + seed);
                self.tick(true);
                self.spendStrike();
            }
        }
    }

    @Test
    void chargeTimingVaries() {
        EnumSet<FighterState> seen = EnumSet.noneOf(FighterState.class);
        java.util.Set<Integer> holds = new java.util.HashSet<>();
        for (long seed = 0; seed < 300; seed++) {
            RivalBrain brain = new RivalBrain(new Random(seed));
            Fighter self = new Fighter();
            int held = 0;
            for (int i = 0; i < 300; i++) {
                int before = self.attackSerial();
                brain.tick(self, new RivalBrain.Sight(false), 2);
                seen.add(self.state());
                if (self.attackSerial() != before && self.attack() == AttackType.CHARGED) {
                    holds.add(held);
                }
                self.tick(true);
                held = self.state() == FighterState.CHARGING ? self.stateTicks() : 0;
            }
        }
        assertTrue(seen.contains(FighterState.CHARGING));
        assertTrue(holds.size() >= 8, "tempos de carga: " + holds);
        assertTrue(holds.stream().allMatch(h -> h >= CombatBalance.CHARGE_TICKS), holds.toString());
    }
}
