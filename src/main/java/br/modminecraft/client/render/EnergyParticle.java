package br.modminecraft.client.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;

/** Quadros de energia passados uma vez, parados no ar ou presos a alguém. */
public final class EnergyParticle extends TextureSheetParticle {
    private static final int FRAMES = 8;
    private final SpriteSet sprites;
    private final int ticksPerFrame;
    @Nullable
    private Entity followed;
    private double height;

    private EnergyParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, int ticksPerFrame, float halfSize) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.ticksPerFrame = ticksPerFrame;
        lifetime = FRAMES * ticksPerFrame;
        quadSize = halfSize;
        hasPhysics = false;
        setSprite(sprites.get(0, FRAMES - 1));
    }

    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites, int ticksPerFrame, float halfSize) {
        return (type, level, x, y, z, xSpeed, ySpeed, zSpeed) ->
                new EnergyParticle(level, x, y, z, sprites, ticksPerFrame, halfSize);
    }

    /** Acompanha o corpo de alguém, a uma altura fixa dos pés. */
    public void follow(Entity entity, double fromFeet) {
        followed = entity;
        height = fromFeet;
    }

    @Override
    public void tick() {
        if (++age >= lifetime || followed != null && followed.isRemoved()) {
            remove();
            return;
        }
        xo = x;
        yo = y;
        zo = z;
        if (followed != null) {
            setPos(followed.getX(), followed.getY() + height, followed.getZ());
        }
        setSprite(sprites.get(age / ticksPerFrame, FRAMES - 1));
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
