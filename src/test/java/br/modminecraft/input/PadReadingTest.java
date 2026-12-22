package br.modminecraft.input;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PadReadingTest {
    private static PadState pressing(PadButton... buttons) {
        EnumSet<PadButton> set = EnumSet.noneOf(PadButton.class);
        set.addAll(List.of(buttons));
        return new PadState(set, 0, 0, 0, 0);
    }

    @Test
    void defaultBindingsMatchSpecification() {
        PadBindings b = new PadBindings();
        assertEquals(Set.of(CombatAction.ATTACK, CombatAction.GUARD), b.resolve(pressing(PadButton.X, PadButton.B)));
        assertEquals(PadButton.A, b.get(CombatAction.DODGE));
        assertEquals(PadButton.Y, b.get(CombatAction.KI_BLAST));
        assertEquals(PadButton.LT, b.get(CombatAction.CHARGE_KI));
        assertEquals(PadButton.RT, b.get(CombatAction.TRANSFORM));
        assertEquals(PadButton.RB, b.get(CombatAction.ASCEND));
        assertEquals(PadButton.LB, b.get(CombatAction.DESCEND));
        assertEquals(PadButton.RS, b.get(CombatAction.LOCK_ON));
        assertEquals(PadButton.LS, b.get(CombatAction.FLIGHT));
    }

    @Test
    void everyActionHasAUniqueDefaultButton() {
        assertEquals(CombatAction.values().length,
                java.util.Arrays.stream(CombatAction.values()).map(CombatAction::defaultButton).distinct().count());
    }

    @Test
    void rebindingSwapsConflicts() {
        PadBindings b = new PadBindings();
        b.bind(CombatAction.ATTACK, PadButton.B);
        assertEquals(PadButton.B, b.get(CombatAction.ATTACK));
        assertEquals(PadButton.X, b.get(CombatAction.GUARD));
    }

    @Test
    void bindingsSurviveSaveAndIgnoreGarbage() {
        PadBindings b = new PadBindings();
        b.bind(CombatAction.ATTACK, PadButton.RB);
        b.bind(CombatAction.DODGE, PadButton.LT);
        PadBindings loaded = new PadBindings();
        loaded.deserialize(b.serialize());
        assertEquals(b.serialize(), loaded.serialize());
        loaded.deserialize(List.of("attack=NOPE", "???", "guard=Y"));
        assertEquals(PadButton.X, loaded.get(CombatAction.ATTACK));
        assertEquals(PadButton.Y, loaded.get(CombatAction.GUARD));
    }

    @Test
    void triggerUsesHysteresisAndIgnoresUninitializedAxis() {
        TriggerLatch latch = new TriggerLatch();
        assertFalse(latch.update(-1));
        assertFalse(latch.update(0), "alguns sistemas informam 0 antes do primeiro uso");
        assertTrue(latch.update(1));
        assertTrue(latch.update(0));
        assertFalse(latch.update(-0.5F));
    }

    @Test
    void profileDetection() {
        assertEquals(PadProfile.PLAYSTATION, PadProfile.detect("Wireless", "030000004c050000e60c000000000000"));
        assertEquals(PadProfile.PLAYSTATION, PadProfile.detect("PS4 Controller", null));
        assertEquals(PadProfile.XBOX, PadProfile.detect("XInput Controller", "78696e70757401000000000000000000"));
    }
}
