package br.modminecraft.transformation;

import br.modminecraft.transformation.Transformation.Step;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransformationTest {
    private static Step tick(Transformation t, int times) {
        Step last = Step.NONE;
        for (int i = 0; i < times; i++) {
            last = t.tick();
        }
        return last;
    }

    private static Transformation at(SaiyanForm form) {
        Transformation t = new Transformation();
        while (t.form() != form) {
            assertTrue(t.raise());
            tick(t, Transformation.PREPARATION_TICKS);
        }
        return t;
    }

    @Test
    void visualChangesOnTick15AndPreparationEndsOn20() {
        Transformation t = new Transformation();
        assertTrue(t.raise());
        assertEquals(Step.PREPARING, tick(t, 14));
        assertEquals(SaiyanForm.BASE, t.form());
        assertEquals(Step.CHANGED, t.tick());
        assertEquals(SaiyanForm.SSJ, t.form());
        assertEquals(Step.PREPARING, tick(t, 4));
        assertFalse(t.raise(), "subiu durante a preparação");
        assertEquals(Step.READY, t.tick());
        assertTrue(t.raise());
        assertEquals(SaiyanForm.SSJ2, t.target());
    }

    @Test
    void eachFormDrainsItsOwnKiPerSecond() {
        int[] left = {98, 96, 92};
        for (int i = 1; i < SaiyanForm.values().length; i++) {
            Transformation t = at(SaiyanForm.values()[i]);
            assertEquals(Transformation.MAX_KI, t.ki(), "a preparação gastou Ki");
            assertEquals(Step.NONE, tick(t, 19));
            assertEquals(Step.DRAINED, t.tick());
            assertEquals(left[i - 1], t.ki());
        }
    }

    @Test
    void lastFormIsTheLimitAndRunsOutOfKi() {
        Transformation t = at(SaiyanForm.SSJ3);
        assertFalse(t.raise());
        assertEquals(Step.DRAINED, tick(t, 12 * 20));
        assertEquals(4, t.ki());
        assertEquals(Step.EXHAUSTED, tick(t, 20));
        assertTrue(t.isIdle());
        assertEquals(Step.NONE, tick(t, 100));
    }

    @Test
    void releaseCancelsPreparationAndRestoresKi() {
        Transformation t = at(SaiyanForm.SSJ);
        tick(t, 40);
        assertEquals(96, t.ki());
        t.raise();
        tick(t, 5);
        t.release();
        assertTrue(t.isIdle());
        assertEquals(Transformation.MAX_KI, t.ki());
        assertEquals(Step.NONE, tick(t, 30));
        assertEquals(SaiyanForm.BASE, t.form());
    }
}
