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

    /** Linhas de energia em volta do corpo durante a preparação. */
    public static final RegistryObject<SimpleParticleType> AURA = PARTICLES.register("z_aura", () -> new SimpleParticleType(false));
    /** Faísca curta de energia. */
    public static final RegistryObject<SimpleParticleType> SPARK = PARTICLES.register("z_fagulha", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
