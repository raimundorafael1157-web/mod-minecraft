package br.modminecraft.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ImpactKindTest {
    @Test
    void flashGrowsWithTheHitAndStops() {
        assertEquals(0.6F, ImpactKind.diameter(0));
        assertEquals(1.4F, ImpactKind.diameter(0.125F), 1.0e-5F);
        assertEquals(2.2F, ImpactKind.diameter(0.25F), 1.0e-5F);
        assertEquals(2.2F, ImpactKind.diameter(1.0e30F), 1.0e-5F);
    }

    @Test
    void eachResultHasItsFamily() {
        assertEquals(ImpactKind.MISS, ImpactKind.of(AttackType.FINISHER, HitResult.EVADED));
        assertEquals(ImpactKind.GUARD, ImpactKind.of(AttackType.CHARGED, HitResult.BLOCKED));
        assertEquals(ImpactKind.LIGHT, ImpactKind.of(AttackType.JAB, HitResult.HIT));
        assertEquals(ImpactKind.HEAVY, ImpactKind.of(AttackType.FINISHER, HitResult.HIT));
        assertEquals(ImpactKind.HEAVY, ImpactKind.of(AttackType.JAB, HitResult.KNOCKOUT));
    }
}
