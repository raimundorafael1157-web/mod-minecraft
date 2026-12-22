package br.modminecraft.combat;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HitDetectionTest {
    private static final Vec3 SOUTH = new Vec3(0, 0, 1);

    private static AABB fighterAt(double x, double y, double z) {
        return new AABB(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
    }

    private static boolean standing(double x, double y, double z) {
        return HitDetection.strikes(Vec3.ZERO, Vec3.ZERO, SOUTH, CombatBalance.REACH, fighterAt(x, y, z), fighterAt(x, y, z));
    }

    @Test
    void reachIsThreeBlocksToTheHurtBox() {
        assertTrue(standing(0, 0, 3.25));
        assertFalse(standing(0, 0, 3.35));
    }

    @Test
    void missesBehindBesideAndAbove() {
        assertFalse(standing(0, 0, -2));
        assertFalse(standing(1.5, 0, 1.5));
        assertFalse(standing(0, 3, 2));
    }

    @Test
    void hitsWhenOverlapping() {
        assertTrue(standing(0, 0, 0));
    }

    @Test
    void fastTargetDoesNotTunnelThroughStrike() {
        assertFalse(standing(-4, 0, 2));
        assertFalse(standing(4, 0, 2));
        assertTrue(HitDetection.strikes(Vec3.ZERO, Vec3.ZERO, SOUTH, CombatBalance.REACH, fighterAt(-4, 0, 2), fighterAt(4, 0, 2)));
    }

    @Test
    void fastAttackerDoesNotTunnelThroughTarget() {
        AABB target = fighterAt(0, 0, 0);
        assertTrue(HitDetection.strikes(new Vec3(0, 0, -6), new Vec3(0, 0, 6), SOUTH, CombatBalance.REACH, target, target));
    }

    @Test
    void frontalCheckUsesDefenderFacing() {
        assertTrue(HitDetection.isFrontal(Vec3.ZERO, 0, new Vec3(0, 0, 2)));
        assertFalse(HitDetection.isFrontal(Vec3.ZERO, 180, new Vec3(0, 0, 2)));
    }

    @Test
    void scriptedMotionsCoverSpecifiedDistances() {
        assertEquals(CombatBalance.DODGE_DISTANCE, horizontal(ScriptedMotion.slide(new Vec3(3, 9, 4), 3, 4)), 1e-9);
        ScriptedMotion launch = ScriptedMotion.launch(SOUTH, CombatBalance.LAUNCH_DISTANCE);
        assertEquals(8, horizontal(launch), 1e-9);
        assertTrue(launch.velocityAt(0).y > 0 && launch.velocityAt(9).y < 0);
    }

    @Test
    void reachIsTheSameDiagonally() {
        Vec3 aim = new Vec3(1, 0, 1).normalize();
        for (double gap = 2.51; gap < 3.5; gap += 0.02) {
            double corner = gap / Math.sqrt(2);
            AABB box = new AABB(corner, 0, corner, corner + 0.6, 1.8, corner + 0.6);
            assertEquals(gap <= CombatBalance.REACH, HitDetection.strikes(Vec3.ZERO, Vec3.ZERO, aim, CombatBalance.REACH, box, box),
                    "distância " + gap);
        }
    }

    @Test
    void sweepCatchesEverySpeedAndPhase() {
        for (double speed = 0.5; speed <= 20; speed += 0.37) {
            for (double phase = 0; phase < 1; phase += 0.05) {
                double from = -speed * phase;
                assertTrue(HitDetection.strikes(Vec3.ZERO, Vec3.ZERO, SOUTH, CombatBalance.REACH,
                        fighterAt(from, 0, 2), fighterAt(from + speed, 0, 2)), speed + " / " + phase);
            }
        }
        // Os dois na mesma velocidade: conta o movimento relativo.
        assertFalse(HitDetection.strikes(Vec3.ZERO, new Vec3(12, 0, 0), SOUTH, CombatBalance.REACH,
                fighterAt(1.5, 0, 2), fighterAt(13.5, 0, 2)));
    }

    @Test
    void airborneTargetIsHitWhenAimed() {
        AABB jumping = fighterAt(0, 1.25, 2);
        assertTrue(HitDetection.strikes(Vec3.ZERO, Vec3.ZERO, SOUTH, CombatBalance.REACH, jumping, jumping));
        AABB high = fighterAt(0, 2.5, 2);
        assertFalse(HitDetection.strikes(Vec3.ZERO, Vec3.ZERO, SOUTH, CombatBalance.REACH, high, high));
        Vec3 aim = high.getCenter().subtract(0, CombatBalance.STRIKE_HEIGHT, 0).normalize();
        assertTrue(HitDetection.strikes(Vec3.ZERO, Vec3.ZERO, aim, CombatBalance.REACH, high, high));
    }

    @Test
    void guardCoversOnlyTheFrontHalf() {
        for (int angle = -179; angle <= 180; angle++) {
            if (Math.abs(angle) == 90) continue;
            Vec3 attacker = Vec3.directionFromRotation(0, angle).scale(2);
            assertEquals(Math.abs(angle) < 90, HitDetection.isFrontal(Vec3.ZERO, 0, attacker), "ângulo " + angle);
        }
    }

    private static double horizontal(ScriptedMotion motion) {
        Vec3 total = Vec3.ZERO;
        for (int i = 0; i < motion.ticks(); i++) total = total.add(motion.velocityAt(i));
        return total.horizontalDistance();
    }
}
