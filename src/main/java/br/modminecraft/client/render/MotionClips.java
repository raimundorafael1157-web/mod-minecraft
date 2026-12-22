package br.modminecraft.client.render;

import br.modminecraft.ModMinecraft;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Movimentos do lote 11 (assets/modminecraft/movimentos/golpes.json): chaves de 12 canais, a 20 ticks por segundo.
 * Só desenho: contato e dano são do servidor.
 */
final class MotionClips {
    static final int TORSO_PITCH = 0;
    static final int TORSO_YAW = 1;
    static final int HEAD_PITCH = 2;
    static final int RIGHT_ARM_PITCH = 3;
    static final int LEFT_ARM_PITCH = 4;
    static final int RIGHT_ARM_ROLL = 5;
    static final int LEFT_ARM_ROLL = 6;
    static final int RIGHT_LEG_PITCH = 7;
    static final int LEFT_LEG_PITCH = 8;
    static final int FORWARD = 9;
    static final int UP = 10;
    static final int SIDEWAYS = 11;
    static final int CHANNELS = 12;

    /** @param sync instante de maior ênfase; no golpe, o do contato. Zero se o movimento não tem um */
    record Clip(int ticks, int sync, int[] times, float[][] keys) {
        /** Canais em graus e blocos no instante pedido, com a curva suave s²(3 − 2s) entre as chaves. */
        float[] at(float ticks) {
            float t = Mth.clamp(ticks, 0, this.ticks);
            int next = 1;
            while (next < times.length - 1 && times[next] <= t) {
                next++;
            }
            float p = FighterPose.smooth((t - times[next - 1]) / (times[next] - times[next - 1]));
            float[] value = new float[CHANNELS];
            for (int i = 0; i < CHANNELS; i++) {
                value[i] = Mth.lerp(p, keys[next - 1][i], keys[next][i]);
            }
            return value;
        }

        /**
         * Estica preparação e recuperação separadamente, para a ênfase cair no contato que o servidor confirma.
         *
         * @param from instante do movimento em que a preparação começa
         */
        float[] synced(float ticks, float from, float contact, float end) {
            return at(ticks < contact ? Mth.lerp(Math.max(0, ticks) / contact, from, sync)
                    : sync + (ticks - contact) / (end - contact) * (this.ticks - sync));
        }
    }

    private static final Map<String, Clip> CLIPS = load();

    private MotionClips() {}

    static Clip get(String name) {
        return Objects.requireNonNull(CLIPS.get(name), name);
    }

    static Map<String, Clip> all() {
        return CLIPS;
    }

    private static Map<String, Clip> load() {
        String path = "/assets/" + ModMinecraft.MOD_ID + "/movimentos/golpes.json";
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(MotionClips.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
            Map<String, Clip> clips = new HashMap<>();
            JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("clips").entrySet()
                    .forEach(entry -> clips.put(entry.getKey(), read(entry.getValue().getAsJsonObject())));
            return Map.copyOf(clips);
        } catch (IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    private static Clip read(JsonObject json) {
        JsonArray list = json.getAsJsonArray("keys");
        int[] times = new int[list.size()];
        float[][] keys = new float[list.size()][CHANNELS];
        for (int i = 0; i < times.length; i++) {
            JsonArray key = list.get(i).getAsJsonArray();
            times[i] = key.get(0).getAsInt();
            JsonArray values = key.get(1).getAsJsonArray();
            for (int c = 0; c < CHANNELS; c++) {
                keys[i][c] = values.get(c).getAsFloat();
            }
        }
        return new Clip(json.get("ticks").getAsInt(), json.get("sync").isJsonNull() ? 0 : json.get("sync").getAsInt(), times, keys);
    }
}
