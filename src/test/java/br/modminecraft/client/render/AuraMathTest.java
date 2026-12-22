package br.modminecraft.client.render;

import br.modminecraft.client.render.AuraMath.Quality;
import br.modminecraft.transformation.SaiyanForm;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuraMathTest {
    @Test
    void growsFromEightyPercentIn16Ticks() {
        assertEquals(3.70F * 0.8F, AuraMath.side(0, 0, false), 1e-4);
        assertEquals(3.97F, AuraMath.side(3, 16, false), 1e-4);
        assertEquals(3.97F, AuraMath.side(3, 400, false), 1e-4);
        assertEquals(3.70F, AuraMath.side(0, 0, true), 1e-4);
        assertEquals(0, AuraMath.frame(0));
        assertEquals(15, AuraMath.frame(19));
        assertEquals(0, AuraMath.frame(20));
    }

    @Test
    void boltsLastTwoTicksAndKeepTheirDistance() {
        for (long seed = 0; seed < 50; seed++) {
            List<Integer> starts = new ArrayList<>();
            int lit = 0;
            for (int tick = 0; tick < 1900; tick++) {
                int start = AuraMath.boltStart(tick, seed);
                if (start >= 0) {
                    lit++;
                    if (starts.isEmpty() || starts.get(starts.size() - 1) != start) {
                        starts.add(start);
                    }
                }
            }
            assertEquals(starts.size() * 2, lit);
            for (int i = 1; i < starts.size(); i++) {
                int gap = starts.get(i) - starts.get(i - 1);
                assertTrue(gap >= 7 && gap <= 12, "intervalo " + gap);
            }
        }
    }

    @Test
    void detailFallsWithDistance() {
        assertEquals(Quality.HIGH, Quality.HIGH.at(16));
        assertEquals(Quality.MEDIUM, Quality.HIGH.at(17));
        assertEquals(Quality.LOW, Quality.HIGH.at(33));
        assertEquals(Quality.LOW, Quality.LOW.at(20));
        assertEquals(Quality.MEDIUM, Quality.MEDIUM.at(3));
    }

    @Test
    void everyFrameHasItsPicture() {
        Path art = Path.of("src/main/resources/assets/modminecraft/textures/aura");
        for (SaiyanForm form : SaiyanForm.values()) {
            for (String layer : List.of("costas", "frente", "anel")) {
                for (int i = 0; i < AuraMath.FRAMES; i++) {
                    Path file = art.resolve(form.name().toLowerCase(java.util.Locale.ROOT)).resolve(layer + "_" + i + ".png");
                    assertTrue(Files.isRegularFile(file), file.toString());
                }
            }
        }
        for (int i = 0; i < AuraTextures.BOLTS; i++) {
            assertTrue(Files.isRegularFile(art.resolve("raios/arco_" + i + ".png")));
        }
    }
}
