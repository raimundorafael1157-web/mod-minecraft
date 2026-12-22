package br.modminecraft.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O chão em volta das construções: plano dentro, sem degrau na borda e sem buraco embaixo das ilhas. */
class GroundTest {
    private static final int FLOOR = 80;
    private static final Ground LAND = new Ground(Ground.Kind.LAND, 10, 6, false, 12, 8, 0, 0, 0, 0);
    private static final Ground SEA = new Ground(Ground.Kind.SEA, 20, 20, true, 40, 8, 0, -3, 0, 0);

    @Test
    void floorIsFlatInsideAndNaturalFarAway() {
        assertEquals(FLOOR, LAND.target(0, 0, FLOOR, 70));
        assertEquals(FLOOR, LAND.target(10, -6, FLOOR, 95));
        assertEquals(70, LAND.target(23, 0, FLOOR, 70));
        assertEquals(95, LAND.target(0, 19, FLOOR, 95));
    }

    @Test
    void marginNeverMakesAWall() {
        for (int natural : new int[]{FLOOR - 8, FLOOR + 8}) {
            for (int dx = 10; dx < 24; dx++) {
                int step = Math.abs(LAND.target(dx + 1, 0, FLOOR, natural) - LAND.target(dx, 0, FLOOR, natural));
                assertTrue(step <= 1, "degrau de " + step + " em " + dx);
            }
        }
    }

    @Test
    void turningSwapsTheSides() {
        assertEquals(FLOOR, LAND.turned().target(6, 10, FLOOR, 70));
        assertTrue(LAND.turned().outside(10, 0) > 0);
    }

    @Test
    void islandRestsOnTheSeaFloor() {
        assertEquals(62 - 4, SEA.target(0, 0, 62, 30));
        for (int dx = 21; dx < 45; dx++) {
            int here = SEA.target(dx, 0, 62, 30);
            assertTrue(here >= 30 && here <= SEA.target(dx - 1, 0, 62, 30));
        }
        assertEquals(30, SEA.target(60, 0, 62, 30));
    }
}
