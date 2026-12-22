package br.modminecraft.client.render;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.ClientConfig;
import br.modminecraft.client.appearance.ClientAura;
import br.modminecraft.transformation.AuraHues;
import br.modminecraft.transformation.SaiyanForm;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Desenha as auras: chamas atrás e à frente do corpo, anéis no chão, faíscas, pedras e raios. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class AuraRenderer {
    private static final double MAX_DETAIL = 48;
    /** O pé das chamas fica a 89,7% da altura da imagem. */
    private static final double FEET = 0.897;
    private static final double CENTER = FEET - 0.5;
    /** Até que altura do piso a base das chamas ainda encosta nele. */
    private static final double FOLD_REACH = 0.3;
    private static final double DEPTH = 0.46;
    private static final float FRONT_ALPHA = 0.9F;
    private static final double GROUND_REACH = 1.2;
    private static final double GROUND_LIFT = 0.025;
    private static final int APPEAR_TICKS = 3;
    private static final double VERTICAL = 1.0e-3;
    /** Cor das faíscas, a mais clara e a média de cada paleta. */
    private static final int[][] SPARKS = {{0xEFFFFF, 0x88FCFF}, {0xFFFDE3, 0xFFEF57}, {0xFFFFED, 0xFFF56A}, {0xFFF7AD, 0xFFD632}};
    /** Última direção válida de cada jogador, para quando a câmera olha de cima. */
    private static final Map<UUID, Vec3> FACING = new HashMap<>();

    private record Ground(Vec3 at, BlockState block) {}

    /** Uma aura neste quadro; os vetores já estão em relação à câmera. */
    private record Scene(ClientAura.Aura aura, AbstractClientPlayer player, Vec3 feet, Vec3 up, double distance, boolean firstPerson) {}

    private AuraRenderer() {}

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || ClientAura.all().isEmpty()) {
            return;
        }
        FACING.keySet().retainAll(ClientAura.all().keySet());
        float partial = event.getPartialTick();
        Vec3 camera = event.getCamera().getPosition();
        List<Scene> scenes = new ArrayList<>();
        ClientAura.all().forEach((id, aura) -> {
            if (mc.level.getPlayerByUUID(id) instanceof AbstractClientPlayer player && !ClientAura.isHidden(player)) {
                Vec3 feet = player.getPosition(partial).subtract(camera);
                scenes.add(new Scene(aura, player, feet, new Vec3(0, 1, 0), feet.length(),
                        player == event.getCamera().getEntity() && !event.getCamera().isDetached()));
            }
        });
        if (scenes.isEmpty()) {
            return;
        }
        scenes.sort(Comparator.comparingDouble(Scene::distance).reversed());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        Matrix4f pose = event.getPoseStack().last().pose();
        double time = mc.level.getGameTime() + (double) partial;
        for (Scene scene : scenes) {
            draw(pose, scene, camera, time);
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void draw(Matrix4f pose, Scene scene, Vec3 camera, double time) {
        ClientConfig.Aura settings = ClientConfig.aura();
        ClientAura.Aura aura = scene.aura;
        AuraMath.Quality quality = settings.quality().at(scene.distance);
        boolean detailed = scene.distance <= MAX_DETAIL;
        float age = aura.age(time);
        float alpha = settings.intensity() / 100F * aura.strength(time) * Math.min(1, age / APPEAR_TICKS);
        SaiyanForm form = aura.form();
        boolean water = scene.player.isInWater();
        Ground ground = detailed && !water ? ground(scene, camera) : null;

        AuraShader.use(aura.hue());
        if (ground != null) {
            rings(pose, scene, ground, settings, quality, time);
        }
        if (scene.firstPerson || alpha <= 0) {
            return;
        }
        Vec3 up = scene.up;
        Vec3 front = facing(scene);
        Vec3 right = up.cross(front).normalize();
        float side = AuraMath.side(form.ordinal(), age, settings.calm());
        Vec3 center = scene.feet.add(up.scale(CENTER * side));
        int frame = AuraMath.frame(age);
        Vec3 halfRight = right.scale(side / 2);
        Vec3 halfUp = up.scale(side / 2);
        boolean standing = ground != null && ground.at.subtract(scene.feet).dot(scene.up) > -FOLD_REACH;
        flame(pose, AuraTextures.back(form, frame), center.subtract(front.scale(DEPTH)), halfRight, halfUp, front, standing, alpha);
        if (detailed) {
            if (water) {
                bubbles(scene.player);
            } else {
                sparks(pose, scene, front, right, quality.sparks, ground == null, time, alpha);
            }
            if (ground != null && settings.stones() && !settings.calm()) {
                stones(pose, scene, ground, right, quality.stones, time, alpha);
            }
        }
        AuraShader.use(aura.hue());
        if (quality.bodyQuads > 1) {
            flame(pose, AuraTextures.front(form, frame), center.add(front.scale(DEPTH)), halfRight, halfUp, front, standing, alpha * FRONT_ALPHA);
        }
        if (detailed && settings.showsBolts() && form.ordinal() >= SaiyanForm.SSJ2.ordinal()) {
            bolts(pose, scene, center.add(front.scale(DEPTH)), halfRight, halfUp, age, alpha);
        }
    }

    /** De pé no chão, o que ficaria enterrado se deita sobre o piso, na direção da câmera. */
    private static void flame(Matrix4f pose, ResourceLocation texture, Vec3 center, Vec3 halfRight, Vec3 halfUp, Vec3 front, boolean standing, float alpha) {
        if (!standing) {
            quad(pose, texture, center, halfRight, halfUp, 0, 1, 0, 1, 0xFFFFFF, alpha);
            return;
        }
        Vec3 up = halfUp.normalize();
        double side = halfUp.length() * 2;
        Vec3 fold = center.subtract(up.scale(CENTER * side - GROUND_LIFT));
        quad(pose, texture, center.add(up.scale(side * (1 - FEET) / 2)), halfRight, halfUp.scale(FEET), 0, 1, 0, (float) FEET, 0xFFFFFF, alpha);
        Vec3 lying = front.scale(-side * (1 - FEET) / 2);
        quad(pose, texture, fold.subtract(lying), halfRight, lying, 0, 1, (float) FEET, 1, 0xFFFFFF, alpha);
    }

    /** Direção para a câmera, deitada no plano do chão. */
    private static Vec3 facing(Scene scene) {
        Vec3 toCamera = scene.feet.reverse();
        Vec3 flat = toCamera.subtract(scene.up.scale(toCamera.dot(scene.up)));
        UUID id = scene.player.getUUID();
        if (flat.lengthSqr() < VERTICAL) {
            return FACING.getOrDefault(id, new Vec3(0, 0, 1));
        }
        Vec3 front = flat.normalize();
        FACING.put(id, front);
        return front;
    }

    private static Ground ground(Scene scene, Vec3 camera) {
        Vec3 from = scene.feet.add(camera).add(scene.up.scale(0.1));
        var hit = scene.player.level().clip(new ClipContext(from, from.subtract(scene.up.scale(GROUND_REACH + 0.1)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, scene.player));
        if (hit.getType() == HitResult.Type.MISS) {
            return null;
        }
        return new Ground(hit.getLocation().add(scene.up.scale(GROUND_LIFT)).subtract(camera), scene.player.level().getBlockState(hit.getBlockPos()));
    }

    private static void rings(Matrix4f pose, Scene scene, Ground ground, ClientConfig.Aura settings, AuraMath.Quality quality, double time) {
        float age = scene.aura.age(time);
        float intensity = settings.intensity() / 100F;
        float pulse = scene.aura.pulseAge(time);
        int left = quality.rings;
        if (left > 0 && pulse >= 0 && pulse < AuraMath.RING_TICKS) {
            ring(pose, scene, ground, pulse / AuraMath.RING_TICKS, intensity);
            left--;
        }
        if (!scene.aura.isLit()) {
            return;
        }
        if (settings.calm()) {
            if (left > 0) {
                ring(pose, scene, ground, 0.35F, intensity);
            }
            return;
        }
        for (int i = 0; i < left; i++) {
            float own = age - i * AuraMath.RING_TICKS / 2F;
            if (own >= 0) {
                ring(pose, scene, ground, own % AuraMath.RING_TICKS / AuraMath.RING_TICKS, intensity);
            }
        }
    }

    private static void ring(Matrix4f pose, Scene scene, Ground ground, float progress, float intensity) {
        float half = AuraMath.ringDiameter(progress) / 2;
        Vec3 x = Math.abs(scene.up.x) < 0.9 ? scene.up.cross(new Vec3(1, 0, 0)).normalize() : scene.up.cross(new Vec3(0, 0, 1)).normalize();
        Vec3 z = scene.up.cross(x);
        int frame = Math.min(AuraMath.FRAMES - 1, (int) (progress * AuraMath.FRAMES));
        quad(pose, AuraTextures.ring(scene.aura.form(), frame), ground.at, x.scale(half), z.scale(half), 0, 1, 0, 1, 0xFFFFFF, intensity * (1 - progress));
    }

    private static void bolts(Matrix4f pose, Scene scene, Vec3 center, Vec3 halfRight, Vec3 halfUp, float age, float alpha) {
        long seed = scene.player.getId();
        int start = AuraMath.boltStart(age, seed);
        if (start < 0) {
            return;
        }
        // Cada imagem traz um arco de cada lado; só um deles aparece por vez.
        int pick = AuraMath.hash(seed, start * 31L + 7);
        int sign = (pick & 8) == 0 ? -1 : 1;
        float from = sign < 0 ? 0 : 0.5F;
        AuraShader.use(AuraHues.DEFAULT);
        quad(pose, AuraTextures.bolt(pick & 7), center.add(halfRight.scale(sign * 0.5)), halfRight.scale(0.5), halfUp, from, from + 0.5F, 0, 1, 0xFFFFFF, alpha);
    }

    /** Riscos que sobem em volta do corpo; no ar, só pelas costas. */
    private static void sparks(Matrix4f pose, Scene scene, Vec3 front, Vec3 right, int count, boolean behind, double time, float alpha) {
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        long seed = scene.player.getId();
        float age = scene.aura.age(time);
        int[] palette = SPARKS[scene.aura.form().ordinal()];
        for (int i = 0; i < count; i++) {
            int life = 10 + AuraMath.hash(seed, i) % 9;
            float clock = age - AuraMath.random(seed, i + 100) * life;
            if (clock < 0) {
                continue;
            }
            int turn = (int) (clock / life);
            float progress = clock / life - turn;
            long own = i + 1000L * (turn + 1);
            // Meia volta pelas costas; com chão, um pouco mais para os lados. Nada passa na frente do corpo.
            double open = behind ? 0 : 0.7;
            double angle = Math.PI - open + AuraMath.random(seed, own) * (Math.PI + 2 * open);
            double radius = 0.7 + 0.7 * AuraMath.random(seed, own + 1_000_000);
            Vec3 at = scene.feet.add(right.scale(Math.cos(angle) * radius)).add(front.scale(Math.sin(angle) * radius))
                    .add(scene.up.scale(0.1 + progress * (1.6 + AuraMath.random(seed, own + 2_000_000))));
            int color = recolor(palette[i & 1], scene.aura.hue());
            corners(buffer, pose, at, right.scale(0.014), scene.up.scale(0.05 + 0.06 * AuraMath.random(seed, own + 3_000_000)), color,
                    alpha * Mth.sin(progress * Mth.PI));
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    private static int recolor(int color, int hue) {
        if (hue == AuraHues.DEFAULT) {
            return color;
        }
        float high = Math.max(color >> 16 & 255, Math.max(color >> 8 & 255, color & 255)) / 255F;
        float low = Math.min(color >> 16 & 255, Math.min(color >> 8 & 255, color & 255)) / 255F;
        return Mth.hsvToRgb(hue / 360F, high == 0 ? 0 : (high - low) / high, high) & 0xFFFFFF;
    }

    /** Pedaços do próprio piso, só no desenho: sobem em espiral e caem. */
    private static void stones(Matrix4f pose, Scene scene, Ground ground, Vec3 right, int count, double time, float alpha) {
        if (count == 0) {
            return;
        }
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        TextureAtlasSprite sprite = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(ground.block);
        BlockPos pos = scene.player.blockPosition();
        int light = LevelRenderer.getLightColor(scene.player.level(), pos);
        float sky = LightTexture.sky(light) * Minecraft.getInstance().level.getSkyDarken(1);
        float bright = Math.max(0.5F, Math.max(LightTexture.block(light), sky) / 15F);
        int gray = Math.round(bright * 255) * 0x010101;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        long seed = scene.player.getId() + 77L;
        float age = scene.aura.age(time);
        Vec3 side = scene.up.cross(right);
        for (int i = 0; i < count; i++) {
            int life = 22 + AuraMath.hash(seed, i) % 10;
            float clock = age - i * 3;
            if (clock < 0) {
                continue;
            }
            float progress = clock % life / life;
            double angle = i * Math.PI * 2 / count + progress * 3;
            double radius = 0.95 + 0.35 * AuraMath.random(seed, i + 50);
            double height = Math.sin(progress * Math.PI) * (0.5 + 0.7 * AuraMath.random(seed, i + 90));
            Vec3 at = ground.at.add(right.scale(Math.cos(angle) * radius)).add(side.scale(Math.sin(angle) * radius)).add(scene.up.scale(0.05 + height));
            double half = 0.035 + 0.03 * AuraMath.random(seed, i + 130);
            float u = sprite.getU(4 + i % 3 * 3);
            float v = sprite.getV(4 + i % 2 * 4);
            textured(buffer, pose, at, right.scale(half), scene.up.scale(half), u, sprite.getU(7 + i % 3 * 3), v, sprite.getV(7 + i % 2 * 4), gray, Math.min(1, alpha * 1.5F));
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    private static void bubbles(AbstractClientPlayer player) {
        if (player.getRandom().nextInt(6) == 0) {
            player.level().addParticle(ParticleTypes.BUBBLE, player.getRandomX(1), player.getRandomY(), player.getRandomZ(1), 0, 0.1, 0);
        }
    }

    private static void quad(Matrix4f pose, ResourceLocation texture, Vec3 center, Vec3 halfRight, Vec3 halfUp,
                             float u0, float u1, float v0, float v1, int color, float alpha) {
        if (alpha <= 0) {
            return;
        }
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        textured(buffer, pose, center, halfRight, halfUp, u0, u1, v0, v1, color, alpha);
        BufferUploader.drawWithShader(buffer.end());
    }

    private static void textured(BufferBuilder buffer, Matrix4f pose, Vec3 at, Vec3 right, Vec3 up, float u0, float u1, float v0, float v1,
                                 int color, float alpha) {
        vertex(buffer, pose, at.subtract(right).subtract(up)).uv(u0, v1).color(red(color), green(color), blue(color), alpha).endVertex();
        vertex(buffer, pose, at.add(right).subtract(up)).uv(u1, v1).color(red(color), green(color), blue(color), alpha).endVertex();
        vertex(buffer, pose, at.add(right).add(up)).uv(u1, v0).color(red(color), green(color), blue(color), alpha).endVertex();
        vertex(buffer, pose, at.subtract(right).add(up)).uv(u0, v0).color(red(color), green(color), blue(color), alpha).endVertex();
    }

    private static void corners(BufferBuilder buffer, Matrix4f pose, Vec3 at, Vec3 right, Vec3 up, int color, float alpha) {
        vertex(buffer, pose, at.subtract(right).subtract(up)).color(red(color), green(color), blue(color), alpha).endVertex();
        vertex(buffer, pose, at.add(right).subtract(up)).color(red(color), green(color), blue(color), alpha).endVertex();
        vertex(buffer, pose, at.add(right).add(up)).color(red(color), green(color), blue(color), alpha).endVertex();
        vertex(buffer, pose, at.subtract(right).add(up)).color(red(color), green(color), blue(color), alpha).endVertex();
    }

    private static com.mojang.blaze3d.vertex.VertexConsumer vertex(BufferBuilder buffer, Matrix4f pose, Vec3 at) {
        return buffer.vertex(pose, (float) at.x, (float) at.y, (float) at.z);
    }

    private static float red(int color) {
        return (color >> 16 & 255) / 255F;
    }

    private static float green(int color) {
        return (color >> 8 & 255) / 255F;
    }

    private static float blue(int color) {
        return (color & 255) / 255F;
    }
}
