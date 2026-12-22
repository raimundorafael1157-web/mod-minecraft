package br.modminecraft.client;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.appearance.PlayerAppearanceRendering;
import br.modminecraft.client.appearance.SaiyanLayer;
import br.modminecraft.client.duel.DuelHud;
import br.modminecraft.client.geo.MasterRenderer;
import br.modminecraft.client.input.ModKeys;
import br.modminecraft.client.render.AuraShader;
import br.modminecraft.client.render.DuelPlayerRendering;
import br.modminecraft.client.render.FighterRenderer;
import br.modminecraft.client.render.ImpactParticle;
import br.modminecraft.registry.ModEntities;
import br.modminecraft.registry.ModParticles;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;

/** Registros que só existem no cliente. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        ModKeys.register(event);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.RIVAL.get(), FighterRenderer::forRival);
        event.registerEntityRenderer(ModEntities.IRAM.get(), context -> new MasterRenderer(context, "iram"));
        event.registerEntityRenderer(ModEntities.SURI.get(), context -> new MasterRenderer(context, "suri"));
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.IMPACT.get(), ImpactParticle::provider);
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        AuraShader.register(event);
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        SaiyanLayer.MODELS.forEach(event::register);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        DuelPlayerRendering.createRenderers(event.getContext());
        PlayerAppearanceRendering.createRenderers(event);
    }

    @SubscribeEvent
    public static void registerHud(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("duel", DuelHud::render);
        event.registerAboveAll("ki", KiHud::render);
    }
}
