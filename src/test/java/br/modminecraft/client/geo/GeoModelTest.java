package br.modminecraft.client.geo;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Vector3f;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Os arquivos entregues carregam, e todo osso animado existe no modelo. */
class GeoModelTest {
    private static JsonObject read(String file) throws IOException {
        return JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/modminecraft/geo", file))).getAsJsonObject();
    }

    @ParameterizedTest
    @ValueSource(strings = {"iram", "suri"})
    void animationsMatchTheModel(String name) throws IOException {
        GeoModel model = GeoModel.parse(read(name + ".geo.json"));
        for (String clip : new String[]{"idle", "guard", "jab"}) {
            GeoAnimation animation = GeoAnimation.parse(read(name + ".animation.json"), "animation." + name + "." + clip);
            animation.bones().forEach(bone -> assertTrue(model.hasBone(bone), clip + ": " + bone));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"iram", "suri"})
    void loopsInterpolateAndRepeatWhileTheJabStops(String name) throws IOException {
        JsonObject file = read(name + ".animation.json");
        GeoAnimation idle = GeoAnimation.parse(file, "animation." + name + ".idle");
        assertEquals(new Vector3f(-1, 0, 0), idle.rotation("chest", 0.5F));
        assertEquals(idle.rotation("chest", 0.5F), idle.rotation("chest", 2.5F));
        assertEquals(new Vector3f(), idle.rotation("sem_osso", 1));
        GeoAnimation jab = GeoAnimation.parse(file, "animation." + name + ".jab");
        assertEquals(new Vector3f(-90, 0, 0), jab.rotation("arm_r", 0.2F));
        assertEquals(new Vector3f(-36, 0, 5), jab.rotation("arm_r", 9));
    }
}
