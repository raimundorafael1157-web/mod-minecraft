package br.modminecraft.client.geo;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** Um movimento no formato de animação Bedrock. Só rotações, que é o que os modelos do projeto usam, com passagem linear. */
public final class GeoAnimation {
    private final float length;
    private final boolean loops;
    private final Map<String, TreeMap<Float, Vector3f>> rotations = new HashMap<>();

    private GeoAnimation(float length, boolean loops) {
        this.length = length;
        this.loops = loops;
    }

    /** @param name nome completo, como animation.iram.idle */
    public static GeoAnimation parse(JsonObject file, String name) {
        JsonObject json = file.getAsJsonObject("animations").getAsJsonObject(name);
        if (json == null) {
            throw new IllegalArgumentException("animação ausente: " + name);
        }
        GeoAnimation animation = new GeoAnimation(json.get("animation_length").getAsFloat(),
                json.has("loop") && json.get("loop").getAsBoolean());
        json.getAsJsonObject("bones").entrySet().forEach(bone -> {
            TreeMap<Float, Vector3f> keys = new TreeMap<>();
            bone.getValue().getAsJsonObject().getAsJsonObject("rotation").entrySet().forEach(key -> {
                JsonArray value = key.getValue().getAsJsonArray();
                keys.put(Float.parseFloat(key.getKey()),
                        new Vector3f(value.get(0).getAsFloat(), value.get(1).getAsFloat(), value.get(2).getAsFloat()));
            });
            animation.rotations.put(bone.getKey(), keys);
        });
        return animation;
    }

    public Iterable<String> bones() {
        return rotations.keySet();
    }

    /** @return rotação do osso em graus; um vetor novo, que quem chama pode alterar */
    public Vector3f rotation(String bone, float seconds) {
        TreeMap<Float, Vector3f> keys = rotations.get(bone);
        if (keys == null || keys.isEmpty()) {
            return new Vector3f();
        }
        float time = loops ? seconds % length : Math.min(seconds, length);
        Map.Entry<Float, Vector3f> before = keys.floorEntry(time);
        Map.Entry<Float, Vector3f> after = keys.ceilingEntry(time);
        if (before == null || after == null || before.getKey().equals(after.getKey())) {
            return new Vector3f((before == null ? after : before).getValue());
        }
        float progress = (time - before.getKey()) / (after.getKey() - before.getKey());
        return before.getValue().lerp(after.getValue(), progress, new Vector3f());
    }
}
