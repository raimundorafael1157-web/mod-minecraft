package br.modminecraft.client.render;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.duel.ClientDuel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Troca o desenho do jogador pelo do lutador, só enquanto ele está em duelo. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class DuelPlayerRendering {
    private static FighterRenderer<AbstractClientPlayer> wide;
    private static FighterRenderer<AbstractClientPlayer> slim;

    private DuelPlayerRendering() {}

    public static void createRenderers(EntityRendererProvider.Context context) {
        wide = FighterRenderer.forPlayer(context, false);
        slim = FighterRenderer.forPlayer(context, true);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (wide == null || ClientDuel.viewOf(event.getEntity()) == null || !(event.getEntity() instanceof AbstractClientPlayer player)) {
            return;
        }
        event.setCanceled(true);
        var renderer = "slim".equals(player.getModelName()) ? slim : wide;
        renderer.render(player, player.getViewYRot(event.getPartialTick()), event.getPartialTick(),
                event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }
}
