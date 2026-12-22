package br.modminecraft.combat;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

import static br.modminecraft.combat.CombatBalance.*;

/**
 * Decisões do Rival de Treinamento. Só enxerga o que o adversário fazia alguns ticks atrás
 * (tempo de reação) e age pelos mesmos comandos do jogador em {@link Fighter}.
 */
public final class RivalBrain {
    /** Ações do adversário visíveis para a IA. */
    public record Sight(boolean threatening) {
        public static Sight of(Fighter opponent) {
            boolean attacking = opponent.state() == FighterState.ATTACKING || opponent.state() == FighterState.CHARGING;
            return new Sight(attacking);
        }
    }

    /** Movimento relativo ao adversário: forward positivo aproxima; strafe positivo circula para a esquerda. */
    public record Move(float forward, float strafe, boolean dodged) {}

    private enum Plan { APPROACH, CIRCLE, COMBO, CHARGE, GUARD, RETREAT }

    private static final double THREAT_RANGE = 4.5;
    private static final double ATTACK_RANGE = 2.4;
    private static final int MAX_PASSIVE_TICKS = 40;

    private final Random random;
    private final Deque<Sight> memory = new ArrayDeque<>();
    private Plan plan = Plan.APPROACH;
    private int planTicks;
    private int passiveTicks;
    private int decisionTimer;
    private int comboLeft;
    private int reactionDelay;
    private float strafe = 1;
    private boolean threatHandled;

    public RivalBrain(Random random) {
        this.random = random;
        this.reactionDelay = rollReaction();
    }

    public Move tick(Fighter self, Sight sight, double distance) {
        memory.addFirst(sight);
        while (memory.size() > AI_MAX_REACTION + 1) {
            memory.removeLast();
        }
        planTicks--;
        passiveTicks = self.state() == FighterState.ATTACKING ? 0 : passiveTicks + 1;
        if (self.state().isReeling()) {
            // Perdeu a sequência: recomeça ao se recuperar.
            self.releaseAll();
            change(Plan.APPROACH, 0);
            return new Move(0, 0, false);
        }
        boolean dodged = false;
        if (--decisionTimer <= 0) {
            decisionTimer = AI_DECISION_INTERVAL;
            dodged = decide(self, distance);
        }
        return new Move(act(self), plan == Plan.CIRCLE || plan == Plan.APPROACH ? strafe * 0.5F : 0, dodged);
    }

    private boolean decide(Fighter self, double distance) {
        Sight seen = delayedSight();
        if (!seen.threatening()) {
            threatHandled = false;
        } else if (!threatHandled && distance < THREAT_RANGE && plan != Plan.COMBO) {
            // Uma única chance de reagir por ameaça percebida.
            threatHandled = true;
            reactionDelay = rollReaction();
            float roll = random.nextFloat();
            if (roll < AI_GUARD_CHANCE) {
                self.releaseAttack();
                self.setGuard(true);
                change(Plan.GUARD, 12 + random.nextInt(12));
                return false;
            }
            if (roll < AI_GUARD_CHANCE + AI_DODGE_CHANCE && self.dodge()) {
                strafe = -strafe;
                change(Plan.CIRCLE, 5);
                return true;
            }
        }
        boolean busy = plan == Plan.COMBO || plan == Plan.CHARGE || planTicks > 0;
        if (busy) {
            return false;
        }
        self.setGuard(false);
        if (distance > ATTACK_RANGE) {
            change(Plan.APPROACH, 0);
        } else {
            chooseAttack(self);
        }
        return false;
    }

    private void chooseAttack(Fighter self) {
        float roll = random.nextFloat();
        if (roll < 0.20F && passiveTicks < MAX_PASSIVE_TICKS) {
            strafe = random.nextBoolean() ? 1 : -1;
            change(Plan.CIRCLE, 8 + random.nextInt(10));
        } else if (roll < 0.35F) {
            self.pressAttack();
            change(Plan.CHARGE, CHARGE_TICKS + random.nextInt(6));
        } else {
            comboLeft = 2 + random.nextInt(3);
            change(Plan.COMBO, 0);
        }
    }

    /** @return quanto avançar neste tick */
    private float act(Fighter self) {
        switch (plan) {
            case APPROACH -> {
                return 1;
            }
            case RETREAT -> {
                return -0.8F;
            }
            case CHARGE -> {
                if (planTicks <= 0) {
                    self.releaseAttack();
                    afterAttack();
                }
                return 1;
            }
            case COMBO -> {
                continueCombo(self);
                return 0.5F;
            }
            default -> {
                return 0;
            }
        }
    }

    private void continueCombo(Fighter self) {
        boolean ready = self.state() == FighterState.IDLE
                || self.state() == FighterState.ATTACKING && self.stateTicks() == self.attack().duration();
        if (!ready) {
            return;
        }
        if (comboLeft <= 0 || random.nextFloat() < AI_COMBO_DROP_CHANCE) {
            afterAttack();
            return;
        }
        comboLeft--;
        self.pressAttack();
        self.releaseAttack();
    }

    private void afterAttack() {
        if (random.nextBoolean()) {
            change(Plan.RETREAT, 10 + random.nextInt(15));
        } else {
            strafe = random.nextBoolean() ? 1 : -1;
            change(Plan.CIRCLE, 6 + random.nextInt(8));
        }
    }

    private Sight delayedSight() {
        int index = 0;
        for (Sight sight : memory) {
            if (index++ == reactionDelay) {
                return sight;
            }
        }
        return new Sight(false);
    }

    private int rollReaction() {
        return AI_MIN_REACTION + random.nextInt(AI_MAX_REACTION - AI_MIN_REACTION + 1);
    }

    private void change(Plan next, int ticks) {
        plan = next;
        planTicks = ticks;
    }

    int reactionDelay() {
        return reactionDelay;
    }
}
