package br.modminecraft.registry;

import br.modminecraft.ModMinecraft;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ModMinecraft.MOD_ID);

    /** Clarão curto dos golpes fortes: raios laranja e um anel que se abre. */
    public static final RegistryObject<SimpleParticleType> IMPACT = PARTICLES.register("impact", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
