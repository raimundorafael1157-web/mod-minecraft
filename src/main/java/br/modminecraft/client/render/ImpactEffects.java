package br.modminecraft.client.render;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.ClientConfig;
import br.modminecraft.combat.ImpactKind;
import br.modminecraft.network.ImpactPacket;
import br.modminecraft.registry.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Clarões, sons, tremor e marcas dos contatos confirmados pelo servidor. Nada aqui muda o resultado da luta. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class ImpactEffects {
    private static final int FRAMES = 10;
    private static final int FRAME_MILLIS = 25;
    private static final int LIFE_MILLIS = FRAMES * FRAME_MILLIS;
    private static final int SHAKE_MILLIS = 80;
    private static final float SHAKE_DEGREES = 1.5F;
    /** Na direção da câmera, para o corpo atingido não esconder o clarão. */
    private static final double TOWARDS_CAMERA = 0.3;
    /** O corpo dos outros é desenhado alguns ticks atrás do servidor; a batida espera por ele. */
    private static final int BODY_LAG_MILLIS = 120;
    private static final int CRACK_TICKS = 40;
    private static final int CRACK_STAGE = 5;

    private record Flash(ImpactPacket impact, long since) {}

    private record Crack(int breaker, BlockPos pos, long until) {}

    private static final List<Flash> FLASHES = new ArrayList<>();
    private static final List<Flash> WAITING = new ArrayList<>();
    private static final List<Crack> CRACKS = new ArrayList<>();
    private static int lastId;

    private ImpactEffects() {}

    /** Fim do duelo: a numeração recomeça no próximo. */
    public static void clear() {
        FLASHES.clear();
        WAITING.clear();
        CRACKS.forEach(crack -> show(crack, -1));
        CRACKS.clear();
        lastId = 0;
    }

    public static void onImpact(ImpactPacket impact) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || impact.id() <= lastId) {
            return;
        }
        lastId = impact.id();
        if (impact.kind() == ImpactKind.WALL && (mc.player == null || impact.target() != mc.player.getId())) {
            WAITING.add(new Flash(impact, Util.getMillis() + BODY_LAG_MILLIS));
        } else {
            start(mc, impact);
        }
    }

    private static void start(Minecraft mc, ImpactPacket impact) {
        play(impact);
        if (impact.kind() == ImpactKind.MISS) {
            return;
        }
        FLASHES.add(new Flash(impact, Util.getMillis()));
        if (mc.level.getEntity(impact.target()) instanceof LivingEntity victim) {
            if (impact.kind() == ImpactKind.WALL) {
                FighterAnimator.onWall(victim);
            } else if (impact.kind() == ImpactKind.GUARD) {
                FighterAnimator.onBlock(victim);
            }
        }
        if (impact.kind() == ImpactKind.WALL) {
            damageSurface(mc, impact);
        }
    }

    private static void play(ImpactPacket impact) {
        Supplier<SoundEvent> sound = switch (impact.kind()) {
            case LIGHT -> ModSounds.IMPACT_PUNCH;
            case GUARD -> ModSounds.IMPACT_BLOCK;
            case HEAVY -> ModSounds.IMPACT_BURST;
            case WALL -> ModSounds.IMPACT_WALL;
            case MISS -> ModSounds.IMPACT_WIND;
        };
        Vec3 at = impact.point();
        Minecraft.getInstance().level.playLocalSound(at.x, at.y, at.z, sound.get(), SoundSource.PLAYERS, 1, 1, false);
    }

    /** Rachadura e detritos do bloco atingido, só no desenho: o mundo não muda. */
    private static void damageSurface(Minecraft mc, ImpactPacket impact) {
        BlockPos pos = BlockPos.containing(impact.point().subtract(impact.normal().scale(0.1)));
        BlockState block = mc.level.getBlockState(pos);
        if (block.getRenderShape() == RenderShape.INVISIBLE) {
            return;
        }
        Crack crack = new Crack(-impact.id(), pos, mc.level.getGameTime() + CRACK_TICKS);
        CRACKS.add(crack);
        show(crack, CRACK_STAGE);
        ClientConfig.Aura settings = ClientConfig.aura();
        if (!settings.stones() || isCalm()) {
            return;
        }
        Vec3 at = impact.point().add(impact.normal().scale(0.1));
        Vec3 speed = impact.normal().scale(0.15);
        for (int i = 0; i < settings.quality().at(0).stones * 2; i++) {
            mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, block), at.x + spread(mc), at.y + spread(mc), at.z + spread(mc),
                    speed.x + spread(mc) * 0.2, 0.1, speed.z + spread(mc) * 0.2);
        }
    }

    private static double spread(Minecraft mc) {
        return (mc.level.random.nextDouble() - 0.5) * 0.8;
    }

    private static void show(Crack crack, int stage) {
        Minecraft.getInstance().levelRenderer.destroyBlockProgress(crack.breaker, crack.pos, stage);
    }

    private static boolean isCalm() {
        return ClientConfig.reducedMotion() || ClientConfig.aura().calm();
    }

    /** Desvio da câmera agora, em graus. */
    public static float shake() {
        if (FLASHES.isEmpty() || !ClientConfig.impactShake() || isCalm()) {
            return 0;
        }
        long now = Util.getMillis();
        float strongest = 0;
        for (Flash flash : FLASHES) {
            float age = now - flash.since;
            if (flash.impact.kind() != ImpactKind.GUARD && age < SHAKE_MILLIS) {
                float left = 1 - age / SHAKE_MILLIS;
                strongest = Math.max(strongest, left * ImpactKind.weight(flash.impact.ratio()) * Mth.abs(Mth.sin(age * 0.12F + 1)));
            }
        }
        return strongest * SHAKE_DEGREES;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || FLASHES.isEmpty() && CRACKS.isEmpty() && WAITING.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            clear();
            return;
        }
        CRACKS.removeIf(crack -> {
            boolean over = mc.level.getGameTime() >= crack.until;
            if (over) {
                show(crack, -1);
            }
            return over;
        });
        long now = Util.getMillis();
        WAITING.removeIf(flash -> {
            boolean due = now >= flash.since;
            if (due) {
                start(mc, flash.impact);
            }
            return due;
        });
        FLASHES.removeIf(flash -> now - flash.since >= LIFE_MILLIS);
        if (FLASHES.isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        Vec3 right = new Vec3(event.getCamera().getLeftVector()).reverse();
        Vec3 up = new Vec3(event.getCamera().getUpVector());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        Matrix4f pose = event.getPoseStack().last().pose();
        for (Flash flash : FLASHES) {
            ImpactPacket impact = flash.impact;
            double half = ImpactKind.diameter(impact.ratio()) / 2;
            ResourceLocation texture = texture(impact.kind(), (int) ((now - flash.since) / FRAME_MILLIS));
            Vec3 at = impact.point().subtract(camera);
            Vec3 near = at.subtract(at.normalize().scale(Math.min(TOWARDS_CAMERA, at.length() / 2)));
            quad(pose, texture, near, right.scale(half), up.scale(half));
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static ResourceLocation texture(ImpactKind kind, int frame) {
        String family = switch (kind) {
            case LIGHT, MISS -> "leve";
            case GUARD -> "guarda";
            case HEAVY -> "forte";
            case WALL -> "parede";
        };
        return new ResourceLocation(ModMinecraft.MOD_ID, String.format(Locale.ROOT, "textures/impacto/%s_%d.png", family, Math.min(FRAMES - 1, frame)));
    }

    private static void quad(Matrix4f pose, ResourceLocation texture, Vec3 at, Vec3 right, Vec3 up) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        vertex(buffer, pose, at.subtract(right).subtract(up), 0, 1);
        vertex(buffer, pose, at.add(right).subtract(up), 1, 1);
        vertex(buffer, pose, at.add(right).add(up), 1, 0);
        vertex(buffer, pose, at.subtract(right).add(up), 0, 0);
        BufferUploader.drawWithShader(buffer.end());
    }

    private static void vertex(BufferBuilder buffer, Matrix4f pose, Vec3 at, float u, float v) {
        buffer.vertex(pose, (float) at.x, (float) at.y, (float) at.z).uv(u, v).endVertex();
    }
}
