package br.modminecraft.combat;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BodySpacingTest {
    private static final Vec3 OTHER = Vec3.ZERO;

    private static double distance(Vec3 v) {
        return v.horizontalDistance();
    }

    @Test
    void farOrLeavingMovementIsUntouched() {
        Vec3 step = new Vec3(0.2, -0.1, 0.28);
        assertEquals(step, BodySpacing.adjust(new Vec3(0, 0, -5), OTHER, step, false));
        assertEquals(step, BodySpacing.adjust(new Vec3(0, 0, 1.5), OTHER, step, false));
        assertEquals(step, BodySpacing.adjust(new Vec3(0, 2, 0.5), OTHER, step, false), "por cima da cabeça");
    }

    @Test
    void fastStepStopsAtTheBody() {
        Vec3 self = new Vec3(0, 0, -1.4);
        Vec3 step = BodySpacing.adjust(self, OTHER, new Vec3(0, 0.3, 3), false);
        assertEquals(BodySpacing.MIN_DISTANCE, distance(self.add(step)), 1.0e-6);
        assertEquals(0.3, step.y);
    }

    @Test
    void forwardDodgeGoesAround() {
        Vec3 self = new Vec3(0, 0, -1.5);
        for (int i = 0; i < CombatBalance.DODGE_TICKS; i++) {
            Vec3 dodge = new Vec3(0, 0, CombatBalance.DODGE_DISTANCE / CombatBalance.DODGE_TICKS);
            Vec3 step = BodySpacing.adjust(self, OTHER, dodge, true);
            assertTrue(distance(step) <= dodge.length() + 1.0e-6, "ficou mais rápido");
            self = self.add(step);
            assertTrue(distance(self) >= BodySpacing.MIN_DISTANCE - 1.0e-6, "atravessou: " + self);
        }
        assertTrue(self.z > 0, "não contornou: " + self);
    }

    /** Jogador correndo contra um rival encurralado: atrito e aceleração do jogo, sem vaivém. */
    @Test
    void pressingAgainstTheBodySettlesWithoutShaking() {
        Vec3 self = new Vec3(0, 0, -3);
        Vec3 velocity = Vec3.ZERO;
        double last = 3;
        for (int i = 0; i < 80; i++) {
            Vec3 moved = BodySpacing.adjust(self, OTHER, velocity, false).add(0, 0, 0.127);
            self = self.add(moved);
            velocity = moved.scale(0.546);
            assertTrue(distance(self) > 0.6, "entrou no corpo: " + self);
            if (i > 40) {
                assertEquals(last, distance(self), 0.005, "tremor no tick " + i);
            }
            last = distance(self);
        }
    }

    @Test
    void overlappingBodiesSeparateSmoothly() {
        Vec3 self = new Vec3(0.05, 0, 0);
        double last = distance(self);
        for (int i = 0; i < 20; i++) {
            self = self.add(BodySpacing.adjust(self, OTHER, Vec3.ZERO, false));
            assertTrue(distance(self) >= last && distance(self) - last <= 0.4, "salto de " + (distance(self) - last));
            last = distance(self);
        }
        assertEquals(BodySpacing.MIN_DISTANCE, last, 0.01);
    }
}
