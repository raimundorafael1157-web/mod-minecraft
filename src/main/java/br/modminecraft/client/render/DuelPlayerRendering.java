package br.modminecraft.client.render;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.appearance.ClientAura;
import br.modminecraft.client.duel.ClientDuel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.player.PlayerModelPart;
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
        applySkinParts(renderer.getModel(), player);
        renderer.render(player, player.getViewYRot(event.getPartialTick()), event.getPartialTick(),
                event.getPoseStack(), event.getMultiBufferSource(), ClientAura.light(player, event.getPackedLight()));
    }

    /** Respeita as camadas da skin que o jogador desligou nas opções. */
    private static void applySkinParts(FighterModel<AbstractClientPlayer> model, AbstractClientPlayer player) {
        model.hat.visible = player.isModelPartShown(PlayerModelPart.HAT);
        model.jacket.visible = player.isModelPartShown(PlayerModelPart.JACKET);
        model.leftSleeve.visible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
        model.rightSleeve.visible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        model.leftPants.visible = player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
        model.rightPants.visible = player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
    }
}
