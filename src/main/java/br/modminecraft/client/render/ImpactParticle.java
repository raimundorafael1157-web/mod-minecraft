package br.modminecraft.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Clarão de impacto: um quadro por tick, sempre de frente para a câmera e um pouco à frente do corpo atingido. */
public final class ImpactParticle extends TextureSheetParticle {
    private static final int FRAMES = 5;
    private static final float HALF_SIZE = 1.3F;
    private static final double TOWARDS_CAMERA = 0.5;
    private final SpriteSet sprites;

    private ImpactParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        lifetime = FRAMES;
        quadSize = HALF_SIZE;
        hasPhysics = false;
        roll = random.nextFloat() * Mth.TWO_PI;
        oRoll = roll;
        setSprite(sprites.get(0, FRAMES - 1));
    }

    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        return (type, level, x, y, z, xSpeed, ySpeed, zSpeed) -> new ImpactParticle(level, x, y, z, sprites);
    }

    @Override
    public void tick() {
        if (++age >= lifetime) {
            remove();
        } else {
            setSprite(sprites.get(age, FRAMES - 1));
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 center = new Vec3(x, y, z);
        Vec3 near = center.add(camera.getPosition().subtract(center).normalize().scale(TOWARDS_CAMERA));
        setPos(near.x, near.y, near.z);
        xo = x;
        yo = y;
        zo = z;
        super.render(buffer, camera, partialTick);
        setPos(center.x, center.y, center.z);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
