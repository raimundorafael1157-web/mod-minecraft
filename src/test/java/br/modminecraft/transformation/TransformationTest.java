package br.modminecraft.transformation;

import br.modminecraft.transformation.Transformation.Step;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.*;

class TransformationTest {
    private static Step tick(Transformation t, int times) {
        Step last = Step.NONE;
        for (int i = 0; i < times; i++) {
            last = t.tick(0);
        }
        return last;
    }

    private static Transformation at(SaiyanForm form) {
        Transformation t = new Transformation(Transformation.FULL);
        while (t.form() != form) {
            assertTrue(t.raise());
            tick(t, Transformation.PREPARATION_TICKS);
        }
        return t;
    }

    @Test
    void visualChangesOnTick15AndPreparationEndsOn20() {
        Transformation t = new Transformation(Transformation.FULL);
        assertTrue(t.raise());
        assertEquals(Step.PREPARING, tick(t, 14));
        assertEquals(SaiyanForm.BASE, t.form());
        assertEquals(Step.CHANGED, t.tick(0));
        assertEquals(SaiyanForm.SSJ, t.form());
        assertEquals(Step.PREPARING, tick(t, 4));
        assertFalse(t.raise(), "subiu durante a preparação");
        assertEquals(Step.READY, t.tick(0));
        assertTrue(t.raise());
        assertEquals(SaiyanForm.SSJ2, t.target());
    }

    @Test
    void eachFormDrainsItsOwnKiPerSecond() {
        int[] left = {98, 96, 92};
        for (int i = 1; i < SaiyanForm.values().length; i++) {
            Transformation t = at(SaiyanForm.values()[i]);
            int before = t.reserve();
            tick(t, 20);
            assertEquals((Transformation.MAX_KI - left[i - 1]) * Transformation.UNIT, before - t.reserve());
        }
    }

    @Test
    void lastFormIsTheLimitAndRunsOutOfKi() {
        Transformation t = at(SaiyanForm.SSJ3);
        assertFalse(t.raise());
        int ticks = 0;
        while (t.tick(0) != Step.EXHAUSTED) {
            assertTrue(++ticks < 2000);
        }
        assertTrue(t.isIdle());
        assertEquals(0, t.ki());
        assertEquals(Step.NONE, tick(t, 100));
        assertEquals(0, t.reserve(), "encheu sozinho");
        assertFalse(t.raise(), "subiu sem Ki");
    }

    @Test
    void releaseKeepsTheKiThatWasLeft() {
        Transformation t = at(SaiyanForm.SSJ);
        tick(t, 40);
        assertEquals(96, t.ki());
        assertTrue(t.raise());
        tick(t, 5);
        assertTrue(t.cancel());
        assertEquals(SaiyanForm.SSJ, t.form());
        assertEquals(96, t.ki());
        assertFalse(t.cancel());
        t.release();
        assertTrue(t.isIdle());
        assertEquals(96, t.ki());
    }

    @Test
    void cancelIsTooLateAfterTheChange() {
        Transformation t = new Transformation(Transformation.FULL);
        t.raise();
        tick(t, Transformation.CHANGE_TICK);
        assertFalse(t.cancel());
        assertEquals(SaiyanForm.SSJ, t.form());
    }

    @Test
    void chargeFollowsTheFormulaAndPaysTheDrain() {
        assertEquals(400, KiCharge.gain(BigInteger.ZERO));
        assertEquals(460, KiCharge.gain(BigInteger.TEN));
        assertEquals(Transformation.FULL, KiCharge.gain(BigInteger.TEN.pow(90)));
        Transformation base = new Transformation(20_000);
        for (int i = 0; i < 40; i++) {
            base.tick(460);
        }
        assertEquals(38_400, base.reserve());
        Transformation t = at(SaiyanForm.SSJ3);
        int before = t.reserve();
        for (int i = 0; i < 20; i++) {
            t.tick(300);
        }
        assertEquals(before + 6_000 - 8_000, t.reserve());
    }

    @Test
    void aHitCallsForAPauseAndANewPress() {
        KiCharge charge = new KiCharge();
        assertTrue(charge.start());
        assertFalse(charge.start());
        assertTrue(charge.hurt());
        charge.tick();
        for (int i = 0; i < KiCharge.DELAY_AFTER_HIT; i++) {
            assertFalse(charge.start(), "tick " + i);
            charge.tick();
        }
        assertFalse(charge.isActive());
        assertTrue(charge.start());
    }

    @Test
    void huesFromOutsideAreChecked() {
        assertArrayEquals(new int[] {-1, 0, 359, -1}, AuraHues.sanitize(new int[] {-9, 0, 359, 360, 5}));
        assertArrayEquals(AuraHues.defaults(), AuraHues.sanitize(new int[0]));
    }
}
