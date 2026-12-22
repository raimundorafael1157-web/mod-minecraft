package br.modminecraft.combat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static br.modminecraft.combat.AttackType.*;
import static org.junit.jupiter.api.Assertions.*;

class FighterTest {
    private final Fighter f = new Fighter();

    private void tick(int n) {
        for (int i = 0; i < n; i++) f.tick(true);
    }

    private void tap() {
        f.pressAttack();
        f.tick(true);
        f.releaseAttack();
    }

    @Test
    void fourTapsPerformTheWholeChain() {
        List<AttackType> performed = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            tap();
            performed.add(f.currentAttack());
            tick(f.attack().duration() + 1);
            assertEquals(FighterState.IDLE, f.state());
        }
        assertEquals(List.of(JAB, CROSS, KICK, FINISHER), performed);
        tap();
        assertEquals(JAB, f.currentAttack(), "a sequência recomeça depois do golpe final");
    }

    @Test
    void mashingBuffersNextHit() {
        tap();
        tick(1);
        f.pressAttack();
        f.releaseAttack();
        tick(JAB.duration());
        assertEquals(CROSS, f.currentAttack());
    }

    @Test
    void comboResetsAfterWindow() {
        tap();
        tick(JAB.duration() + 1);
        tick(CombatBalance.COMBO_WINDOW - 1);
        assertEquals(FighterState.IDLE, f.state());
        tap();
        assertEquals(CROSS, f.currentAttack(), "ainda dentro da janela de 8 ticks");
        tick(CROSS.duration() + 1);
        tick(CombatBalance.COMBO_WINDOW);
        tap();
        assertEquals(JAB, f.currentAttack(), "janela expirada");
    }

    @Test
    void holdingTwelveTicksCharges() {
        f.pressAttack();
        tick(CombatBalance.CHARGE_TICKS - 1);
        f.releaseAttack();
        assertEquals(JAB, f.currentAttack());
        Fighter g = new Fighter();
        g.pressAttack();
        for (int i = 0; i < CombatBalance.CHARGE_TICKS; i++) g.tick(true);
        g.releaseAttack();
        assertEquals(CHARGED, g.currentAttack());
    }

    @Test
    void strikeOnlyDuringActiveFramesAndOnlyOnce() {
        tap();
        int active = 0;
        for (int i = 1; i <= JAB.duration(); i++) {
            f.tick(true);
            assertEquals(i > JAB.startup && i <= JAB.startup + JAB.active, f.isStriking());
            if (f.isStriking()) active++;
        }
        assertEquals(JAB.active, active);
        tap();
        tick(CROSS.startup + 1);
        assertTrue(f.isStriking());
        f.spendStrike();
        tick(1);
        assertFalse(f.isStriking(), "o mesmo golpe não pode causar dano duas vezes");
    }

    @Test
    void damageValuesMatchSpecification() {
        assertEquals(List.of(4F, 4F, 6F, 10F, 15F), List.of(JAB.damage, CROSS.damage, KICK.damage, FINISHER.damage, CHARGED.damage));
        assertEquals(HitResult.HIT, f.receive(KICK, true));
        assertEquals(94, f.health());
    }

    @Test
    void beingHitInterruptsAttackAndCombo() {
        tap();
        tick(JAB.duration() + 1);
        tap();
        f.receive(JAB, true);
        assertEquals(FighterState.HIT_STUN, f.state());
        assertFalse(f.isStriking());
        f.pressAttack();
        f.releaseAttack();
        assertEquals(FighterState.HIT_STUN, f.state(), "não ataca atordoado");
        tick(JAB.hitStun);
        tap();
        assertEquals(JAB, f.currentAttack());
    }

    @Test
    void guardReducesFrontalDamageOnly() {
        f.setGuard(true);
        assertEquals(HitResult.BLOCKED, f.receive(JAB, true));
        assertEquals(99, f.health(), 1e-4);
        assertEquals(HitResult.HIT, f.receive(JAB, false));
        assertEquals(95, f.health(), 1e-4);
    }

    @Test
    void thirdChargedBlockWithinFiveSecondsBreaksGuard() {
        f.setGuard(true);
        assertEquals(HitResult.BLOCKED, f.receive(CHARGED, true));
        tick(50);
        assertEquals(HitResult.BLOCKED, f.receive(CHARGED, true));
        tick(50);
        assertEquals(HitResult.GUARD_BROKEN, f.receive(CHARGED, true));
        assertEquals(FighterState.GUARD_BROKEN, f.state());
    }

    @Test
    void slowChargedBlocksDoNotBreakGuard() {
        f.setGuard(true);
        for (int i = 0; i < 5; i++) {
            assertEquals(HitResult.BLOCKED, f.receive(CHARGED, true));
            tick(60);
        }
    }

    @Test
    void dodgeIsInvulnerableForExactlyFourTicks() {
        assertTrue(f.dodge());
        for (int i = 0; i < CombatBalance.DODGE_INVULNERABILITY; i++) {
            tick(1);
            assertEquals(HitResult.EVADED, f.receive(JAB, true), "tick " + i);
        }
        tick(1);
        assertEquals(HitResult.HIT, f.receive(JAB, true));
    }

    @Test
    void dodgeHasFifteenTickCooldown() {
        assertTrue(f.dodge());
        tick(CombatBalance.DODGE_COOLDOWN - 1);
        assertFalse(f.dodge());
        tick(1);
        assertTrue(f.dodge());
    }

    @Test
    void cannotDodgeOutOfStrikeOrStun() {
        tap();
        tick(1);
        assertFalse(f.dodge());
        f.receive(JAB, true);
        assertFalse(f.dodge());
    }

    @Test
    void finisherLaunchesAndLandingGrantsBriefProtection() {
        assertEquals(HitResult.HIT, f.receive(FINISHER, true));
        assertEquals(FighterState.LAUNCHED, f.state());
        for (int i = 0; i < CombatBalance.LAUNCH_MIN_TICKS + 5; i++) f.tick(false);
        assertEquals(FighterState.LAUNCHED, f.state(), "continua no ar");
        f.tick(true);
        assertEquals(FighterState.IDLE, f.state());
        assertTrue(f.isInvulnerable());
    }

    @Test
    void knockoutIsFinal() {
        for (int i = 0; i < 7; i++) {
            f.receive(CHARGED, true);
        }
        assertEquals(0, f.health());
        assertTrue(f.isKnockedOut());
        tick(200);
        f.pressAttack();
        f.setGuard(true);
        assertFalse(f.dodge());
        assertTrue(f.isKnockedOut());
    }

    @Test
    void cancelledChargeNeverStrikes() {
        f.pressAttack();
        tick(15);
        f.cancelAttack();
        tick(20);
        assertEquals(FighterState.IDLE, f.state());
        assertEquals(0, f.attackSerial());
        f.setGuard(true);
        f.pressAttack();
        f.cancelAttack();
        assertEquals(FighterState.GUARDING, f.state());
    }

    @Test
    void releaseAllDropsHeldCommands() {
        f.setGuard(true);
        f.releaseAll();
        assertEquals(FighterState.IDLE, f.state());
        f.pressAttack();
        f.releaseAll();
        tick(20);
        assertEquals(FighterState.IDLE, f.state());
    }
}
