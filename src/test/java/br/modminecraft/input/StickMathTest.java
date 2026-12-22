package br.modminecraft.input;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StickMathTest {
    @Test
    void insideDeadZoneIsZero() {
        assertTrue(StickMath.applyDeadZone(0.10F, 0.10F, 0.15F).isZero());
        assertTrue(StickMath.applyDeadZone(0.15F, 0, 0.15F).isZero());
        assertTrue(StickMath.applyDeadZone(0, 0, 0).isZero());
    }

    @Test
    void leavesDeadZoneWithoutJumpAndReachesFullRange() {
        assertTrue(StickMath.applyDeadZone(0.16F, 0, 0.15F).x() < 0.02F);
        assertEquals(1.0F, StickMath.applyDeadZone(1, 0, 0.15F).x(), 1e-5);
        assertEquals(-1.0F, StickMath.applyDeadZone(0, -1, 0.40F).y(), 1e-5);
    }

    @Test
    void diagonalNeverExceedsUnitLength() {
        assertEquals(1.0F, StickMath.applyDeadZone(1, 1, 0.15F).length(), 1e-5);
    }

    @Test
    void deadZoneIsClampedToAllowedRange() {
        assertFalse(StickMath.applyDeadZone(0.5F, 0, 0.9F).isZero());
        assertFalse(StickMath.applyDeadZone(0.01F, 0, -1F).isZero());
    }

    @Test
    void sensitivityScalesAndClamps() {
        var full = new StickMath.Axis2(1, 0);
        assertEquals(StickMath.LOOK_DEGREES_PER_SECOND, StickMath.lookDelta(full, 1, 1).x(), 1e-3);
        assertEquals(StickMath.LOOK_DEGREES_PER_SECOND * 2, StickMath.lookDelta(full, 99, 1).x(), 1e-3);
        assertEquals(StickMath.LOOK_DEGREES_PER_SECOND / 4, StickMath.lookDelta(full, 0, 1).x(), 1e-3);
    }
}
