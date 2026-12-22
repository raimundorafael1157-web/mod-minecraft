package br.modminecraft;

import br.modminecraft.client.ClientConfig;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.registry.ModBlocks;
import br.modminecraft.registry.ModEntities;
import br.modminecraft.registry.ModItems;
import br.modminecraft.registry.ModParticles;
import br.modminecraft.registry.ModSounds;
import br.modminecraft.registry.ModTabs;
import br.modminecraft.registry.ModWorldgen;
import br.modminecraft.transformation.FormConfig;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(ModMinecraft.MOD_ID)
public class ModMinecraft {
    /** Precisa ser igual a mod_id em gradle.properties. */
    public static final String MOD_ID = "modminecraft";

    public ModMinecraft(FMLJavaModLoadingContext context) {
        var modBus = context.getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModTabs.TABS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModWorldgen.register(modBus);
        modBus.addListener(ModEntities::registerAttributes);
        ModNetwork.register();
        context.registerConfig(ModConfig.Type.COMMON, FormConfig.SPEC);
        // O servidor dedicado não precisa carregar as opções do cliente
        if (FMLEnvironment.dist.isClient()) {
            context.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        }
    }
}
