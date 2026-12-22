package br.modminecraft.client.geo;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Modelo no formato de geometria Bedrock (.geo.json), com uma textura por face, como sai do Blockbench. O jogo não lê esse formato.
 * Desenha no espaço dos modelos de criatura do Minecraft: y para baixo, com os pés em 24.
 */
public final class GeoModel {
    private static final float FEET = 24;
    private static final float PIXEL = 1 / 16F;

    /** Vértices de um lado, já com a textura; a normal vale para os quatro. */
    private record Quad(Vector3f[] corners, float[] u, float[] v, Vector3f normal) {}

    private static final class Bone {
        private final Vector3f pivot;
        private final Vector3f rotation;
        private final List<Quad> quads = new ArrayList<>();
        private final List<Bone> children = new ArrayList<>();
        private final String name;

        private Bone(String name, Vector3f pivot, Vector3f rotation) {
            this.name = name;
            this.pivot = pivot;
            this.rotation = rotation;
        }
    }

    private final List<Bone> roots = new ArrayList<>();
    private final Map<String, Bone> bones = new HashMap<>();

    private GeoModel() {}

    public static GeoModel parse(JsonObject file) {
        JsonObject geometry = file.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonObject description = geometry.getAsJsonObject("description");
        float width = description.get("texture_width").getAsFloat();
        float height = description.get("texture_height").getAsFloat();
        GeoModel model = new GeoModel();
        for (JsonElement element : geometry.getAsJsonArray("bones")) {
            JsonObject json = element.getAsJsonObject();
            String name = json.get("name").getAsString();
            Bone bone = new Bone(name, flipped(vector(json, "pivot")), vector(json, "rotation"));
            if (json.has("cubes")) {
                json.getAsJsonArray("cubes").forEach(cube -> addCube(bone.quads, cube.getAsJsonObject(), width, height));
            }
            model.bones.put(name, bone);
            if (json.has("parent")) {
                Bone parent = model.bones.get(json.get("parent").getAsString());
                if (parent == null) {
                    throw new IllegalArgumentException("osso " + name + " vem antes do pai");
                }
                parent.children.add(bone);
            } else {
                model.roots.add(bone);
            }
        }
        return model;
    }

    static Vector3f vector(JsonObject json, String key) {
        if (!json.has(key)) {
            return new Vector3f();
        }
        JsonArray values = json.getAsJsonArray(key);
        return new Vector3f(values.get(0).getAsFloat(), values.get(1).getAsFloat(), values.get(2).getAsFloat());
    }

    private static Vector3f flipped(Vector3f bedrock) {
        return new Vector3f(bedrock.x, FEET - bedrock.y, bedrock.z);
    }

    private static void addCube(List<Quad> quads, JsonObject cube, float width, float height) {
        Vector3f from = vector(cube, "origin");
        Vector3f to = vector(cube, "size").add(from);
        float left = from.x, right = to.x, front = from.z, back = to.z;
        float top = FEET - to.y, bottom = FEET - from.y;
        JsonObject uv = cube.getAsJsonObject("uv");
        // Cantos na ordem: esquerda-topo, direita-topo, direita-base, esquerda-base de quem olha o lado de fora.
        face(quads, uv, "north", width, height, 0, 0, -1,
                left, top, front, right, top, front, right, bottom, front, left, bottom, front);
        face(quads, uv, "south", width, height, 0, 0, 1,
                right, top, back, left, top, back, left, bottom, back, right, bottom, back);
        face(quads, uv, "west", width, height, -1, 0, 0,
                left, top, back, left, top, front, left, bottom, front, left, bottom, back);
        face(quads, uv, "east", width, height, 1, 0, 0,
                right, top, front, right, top, back, right, bottom, back, right, bottom, front);
        // Em cima e embaixo o formato conta a partir do canto da frente, à direita.
        face(quads, uv, "up", width, height, 0, -1, 0,
                right, top, front, left, top, front, left, top, back, right, top, back);
        face(quads, uv, "down", width, height, 0, 1, 0,
                right, bottom, front, left, bottom, front, left, bottom, back, right, bottom, back);
    }

    private static void face(List<Quad> quads, JsonObject uv, String side, float width, float height,
                             float nx, float ny, float nz, float... c) {
        if (!uv.has(side)) {
            return;
        }
        JsonObject json = uv.getAsJsonObject(side);
        float u = json.getAsJsonArray("uv").get(0).getAsFloat() / width;
        float v = json.getAsJsonArray("uv").get(1).getAsFloat() / height;
        float u2 = u + json.getAsJsonArray("uv_size").get(0).getAsFloat() / width;
        float v2 = v + json.getAsJsonArray("uv_size").get(1).getAsFloat() / height;
        Vector3f[] corners = new Vector3f[4];
        for (int i = 0; i < 4; i++) {
            corners[i] = new Vector3f(c[i * 3], c[i * 3 + 1], c[i * 3 + 2]);
        }
        quads.add(new Quad(corners, new float[]{u, u2, u2, u}, new float[]{v, v, v2, v2}, new Vector3f(nx, ny, nz)));
    }

    public boolean hasBone(String name) {
        return bones.containsKey(name);
    }

    /** @param rotations rotação extra de cada osso, em graus */
    public void render(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha,
                       Function<String, Vector3f> rotations) {
        for (Bone root : roots) {
            render(root, pose, buffer, light, overlay, red, green, blue, alpha, rotations);
        }
    }

    private static void render(Bone bone, PoseStack pose, VertexConsumer buffer, int light, int overlay,
                               float red, float green, float blue, float alpha, Function<String, Vector3f> rotations) {
        pose.pushPose();
        Vector3f turn = rotations.apply(bone.name).add(bone.rotation, new Vector3f()).mul(Mth.DEG_TO_RAD);
        pose.rotateAround(new Quaternionf().rotationZYX(turn.z, turn.y, turn.x),
                bone.pivot.x * PIXEL, bone.pivot.y * PIXEL, bone.pivot.z * PIXEL);
        Matrix4f position = pose.last().pose();
        Matrix3f direction = pose.last().normal();
        for (Quad quad : bone.quads) {
            Vector3f normal = direction.transform(quad.normal, new Vector3f());
            for (int i = 0; i < 4; i++) {
                Vector3f corner = quad.corners[i];
                Vector4f at = position.transform(new Vector4f(corner.x * PIXEL, corner.y * PIXEL, corner.z * PIXEL, 1));
                buffer.vertex(at.x, at.y, at.z, red, green, blue, alpha, quad.u[i], quad.v[i], overlay, light, normal.x, normal.y, normal.z);
            }
        }
        for (Bone child : bone.children) {
            render(child, pose, buffer, light, overlay, red, green, blue, alpha, rotations);
        }
        pose.popPose();
    }
}
