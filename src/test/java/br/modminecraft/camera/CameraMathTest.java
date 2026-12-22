package br.modminecraft.camera;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CameraMathTest {
    @Test
    void distanceStartsAtFiveAndStaysBetweenThreeAndTen() {
        assertEquals(5, CameraMath.desiredDistance(10), 1e-9);
        assertEquals(3, CameraMath.desiredDistance(0), 1e-9);
        assertEquals(10, CameraMath.desiredDistance(40), 1e-9);
    }

    @Test
    void cameraOpensMoreToTheSideWhenClose() {
        assertEquals(35, CameraMath.sideAngle(0), 1e-9);
        assertEquals(35, CameraMath.sideAngle(1.5), 1e-9);
        assertEquals(23.5, CameraMath.sideAngle(3.25), 1e-9);
        assertEquals(12, CameraMath.sideAngle(5), 1e-9);
        assertEquals(12, CameraMath.sideAngle(40), 1e-9);
    }

    @Test
    void sideOrbitNeedsMoreDistanceButNeverMoreThanTen() {
        assertEquals(5, CameraMath.desiredDistance(10, 0), 1e-9);
        assertEquals(8.5, CameraMath.desiredDistance(10, 90), 1e-9);
        assertEquals(CameraMath.desiredDistance(6, 50), CameraMath.desiredDistance(6, -50), 1e-9);
        assertEquals(10, CameraMath.desiredDistance(20, 80), 1e-9);
    }

    @Test
    void cameraTurnsSlowerWhenFightersOverlap() {
        assertEquals(91, CameraMath.lockedTurnLimit(0), 1e-9);
        assertEquals(260, CameraMath.lockedTurnLimit(2), 1e-9);
        assertEquals(260, CameraMath.lockedTurnLimit(20), 1e-9);
    }

    @Test
    void anglesTakeTheShortWay() {
        assertTrue(CameraMath.approachAngle(170, -170, 10, 1000, 0.05) > 170);
        assertTrue(CameraMath.approachAngle(-170, 170, 10, 1000, 0.05) < -170);
    }

    @Test
    void rotationSpeedIsLimitedEvenWhenTargetFlips() {
        float next = CameraMath.approachAngle(0, 179, 50, 260, 1 / 60.0);
        assertTrue(next <= 260 / 60F + 1e-3);
    }

    @Test
    void smoothingDoesNotDependOnFrameRate() {
        double slow = CameraMath.approach(0, 10, 7, 0.1);
        double fast = 0;
        for (int i = 0; i < 10; i++) fast = CameraMath.approach(fast, 10, 7, 0.01);
        assertEquals(slow, fast, 1e-9);
    }
}
