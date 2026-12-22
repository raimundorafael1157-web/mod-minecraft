package br.modminecraft.input;

import br.modminecraft.input.ActionHub.Edge;
import br.modminecraft.input.ActionHub.Source;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static br.modminecraft.input.CombatAction.*;
import static org.junit.jupiter.api.Assertions.*;

class ActionHubTest {
    private final ActionHub hub = new ActionHub();

    @Test
    void pressAndReleaseEmitOneEdgeEach() {
        hub.update(Source.GAMEPAD, Set.of(ATTACK));
        hub.update(Source.GAMEPAD, Set.of(ATTACK));
        hub.update(Source.GAMEPAD, Set.of());
        assertEquals(List.of(new Edge(ATTACK, true), new Edge(ATTACK, false)), hub.drain());
        assertTrue(hub.drain().isEmpty());
    }

    @Test
    void sameActionFromBothSourcesIsNotDuplicated() {
        hub.update(Source.GAMEPAD, Set.of(ATTACK));
        hub.update(Source.KEYBOARD, Set.of(ATTACK));
        hub.update(Source.GAMEPAD, Set.of());
        assertEquals(List.of(new Edge(ATTACK, true)), hub.drain());
        assertTrue(hub.isDown(ATTACK));
        hub.update(Source.KEYBOARD, Set.of());
        assertEquals(List.of(new Edge(ATTACK, false)), hub.drain());
    }

    @Test
    void disconnectReleasesOnlyThatSource() {
        hub.update(Source.GAMEPAD, Set.of(GUARD));
        hub.update(Source.KEYBOARD, Set.of(DESCEND));
        hub.drain();
        hub.disconnect(Source.GAMEPAD);
        assertEquals(List.of(new Edge(GUARD, false, true)), hub.drain(), "solta marcada como cancelada");
        assertTrue(hub.isDown(DESCEND));
        hub.update(Source.GAMEPAD, Set.of(GUARD));
        assertEquals(List.of(new Edge(GUARD, true)), hub.drain(), "funciona de novo ao reconectar");
    }

    @Test
    void heldButtonAfterContextSwitchNeedsANewPress() {
        hub.suspend(Source.GAMEPAD, Set.of(DODGE));
        hub.update(Source.GAMEPAD, Set.of(DODGE));
        assertTrue(hub.drain().isEmpty());
        hub.update(Source.GAMEPAD, Set.of());
        hub.update(Source.GAMEPAD, Set.of(DODGE));
        assertEquals(List.of(new Edge(DODGE, true)), hub.drain());
    }

    @Test
    void openingAScreenCancelsInsteadOfReleasing() {
        hub.update(Source.KEYBOARD, Set.of(ATTACK));
        hub.drain();
        hub.suspend(Source.KEYBOARD, Set.of(ATTACK));
        assertEquals(List.of(new Edge(ATTACK, false, true)), hub.drain());
    }

    @Test
    void losingOneDeviceKeepsActionHeldByTheOther() {
        hub.update(Source.GAMEPAD, Set.of(GUARD));
        hub.update(Source.KEYBOARD, Set.of(GUARD));
        hub.drain();
        hub.disconnect(Source.GAMEPAD);
        assertTrue(hub.drain().isEmpty());
        assertTrue(hub.isDown(GUARD));
        assertFalse(hub.isDown(Source.GAMEPAD, GUARD));
    }

    @Test
    void tapShorterThanAPollIsKept() {
        hub.update(Source.KEYBOARD, Set.of(), Set.of(ATTACK));
        assertEquals(List.of(new Edge(ATTACK, true), new Edge(ATTACK, false)), hub.drain());
        assertFalse(hub.isDown(ATTACK));
    }

    @Test
    void newPressIsNotDuplicatedByTheTapRecord() {
        hub.update(Source.KEYBOARD, Set.of(ATTACK), Set.of(ATTACK));
        assertEquals(List.of(new Edge(ATTACK, true)), hub.drain());
    }

    @Test
    void quickRepressBetweenPollsCountsAgain() {
        hub.update(Source.KEYBOARD, Set.of(ATTACK, GUARD));
        hub.drain();
        hub.update(Source.KEYBOARD, Set.of(ATTACK, GUARD), Set.of(ATTACK));
        assertEquals(List.of(new Edge(ATTACK, false), new Edge(ATTACK, true)), hub.drain());
        assertTrue(hub.isDown(GUARD));
    }

    @Test
    void distinguishesTapFromHold() {
        hub.update(Source.GAMEPAD, Set.of(ATTACK));
        for (int i = 0; i < 12; i++) hub.tick();
        assertEquals(12, hub.heldTicks(ATTACK));
        hub.update(Source.GAMEPAD, Set.of());
        assertEquals(0, hub.heldTicks(ATTACK));
    }
}
