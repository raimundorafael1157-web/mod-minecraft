package br.modminecraft.campaign;

import br.modminecraft.combat.DuelMatch.Outcome;
import org.junit.jupiter.api.Test;

import static br.modminecraft.combat.AttackType.*;
import static br.modminecraft.combat.HitResult.*;
import static br.modminecraft.transformation.SaiyanForm.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TrialGoalTest {
    @Test
    void comboNeedsTheFourHitsInARow() {
        TrialGoal goal = new TrialGoal(QuestEvent.COMBO4);
        assertEquals(0, goal.onPlayerStrike(JAB, 1, HIT) + goal.onPlayerStrike(CROSS, 2, HIT) + goal.onPlayerStrike(KICK, 3, HIT));
        assertEquals(1, goal.onPlayerStrike(FINISHER, 4, HIT));
        assertEquals(0, goal.onPlayerStrike(FINISHER, 5, HIT));
        // O chute errou: o número pula e a sequência não vale.
        goal.onPlayerStrike(JAB, 6, HIT);
        goal.onPlayerStrike(CROSS, 7, HIT);
        assertEquals(0, goal.onPlayerStrike(FINISHER, 9, HIT));
        // Um golpe defendido no meio também não vale.
        goal.onPlayerStrike(JAB, 10, HIT);
        goal.onPlayerStrike(CROSS, 11, BLOCKED);
        goal.onPlayerStrike(KICK, 12, HIT);
        assertEquals(0, goal.onPlayerStrike(FINISHER, 13, HIT));
    }

    @Test
    void guardAndDodge() {
        TrialGoal guard = new TrialGoal(QuestEvent.GUARD);
        assertEquals(1, guard.onRivalStrike(BLOCKED, false));
        assertEquals(0, guard.onRivalStrike(GUARD_BROKEN, false) + guard.onRivalStrike(HIT, false) + guard.onRivalStrike(EVADED, true));
        TrialGoal dodge = new TrialGoal(QuestEvent.DODGE);
        assertEquals(1, dodge.onRivalStrike(EVADED, true));
        assertEquals(0, dodge.onRivalStrike(EVADED, false), "proteção de quem levantou não é esquiva");
    }

    @Test
    void counterHasOneChanceInTwentyTicks() {
        TrialGoal goal = new TrialGoal(QuestEvent.COUNTER);
        assertEquals(0, goal.onPlayerStrike(JAB, 1, HIT));
        goal.onRivalStrike(EVADED, true);
        for (int i = 0; i < TrialGoal.COUNTER_WINDOW; i++) {
            goal.tick(BASE);
        }
        assertEquals(1, goal.onPlayerStrike(JAB, 2, HIT));
        assertEquals(0, goal.onPlayerStrike(CROSS, 3, HIT));
        goal.onRivalStrike(EVADED, true);
        for (int i = 0; i <= TrialGoal.COUNTER_WINDOW; i++) {
            goal.tick(BASE);
        }
        assertEquals(0, goal.onPlayerStrike(JAB, 4, HIT));
    }

    @Test
    void knockoutsLookAtTheForm() {
        assertEquals(1, new TrialGoal(QuestEvent.KO).onFinish(Outcome.VICTORY, SSJ2));
        assertEquals(0, new TrialGoal(QuestEvent.KO).onFinish(Outcome.DRAW, BASE) + new TrialGoal(QuestEvent.KO).onFinish(Outcome.DEFEAT, BASE));
        TrialGoal base = new TrialGoal(QuestEvent.BASE_KO);
        base.tick(SSJ);
        base.tick(BASE);
        assertEquals(0, base.onFinish(Outcome.VICTORY, BASE));
        base.newRound();
        base.tick(BASE);
        assertEquals(1, base.onFinish(Outcome.VICTORY, BASE));
        assertEquals(1, new TrialGoal(QuestEvent.SSJ_KO).onFinish(Outcome.VICTORY, SSJ));
        assertEquals(0, new TrialGoal(QuestEvent.SSJ_KO).onFinish(Outcome.VICTORY, SSJ2));
    }
}
