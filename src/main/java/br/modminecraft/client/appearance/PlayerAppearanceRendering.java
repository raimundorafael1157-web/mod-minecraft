package br.modminecraft.client.appearance;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.duel.ClientDuel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Liga a aparência ao desenho comum do jogador, em terceira pessoa e no braço da primeira pessoa. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class PlayerAppearanceRendering {
    private static ModSkinRenderer wide;
    private static ModSkinRenderer slim;

    private static float nameLift;
    /** Desenhar de novo dispara o mesmo aviso do jogo. */
    private static boolean redrawing;

    private PlayerAppearanceRendering() {}

    public static void createRenderers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getPlayerSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new SaiyanLayer<>(renderer));
            }
        }
        wide = new ModSkinRenderer(event.getContext(), false);
        slim = new ModSkinRenderer(event.getContext(), true);
    }

    private static ModSkinRenderer rendererOf(AbstractClientPlayer player) {
        return ClientAppearance.isSlim(player) ? slim : wide;
    }

    /** No duelo quem desenha é o lutador; aqui, o jogo comum com a skin do mod ou a luz da aura. */
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (redrawing || wide == null || !(event.getEntity() instanceof AbstractClientPlayer player) || ClientDuel.viewOf(player) != null) {
            return;
        }
        int light = ClientAura.light(player, event.getPackedLight());
        boolean modSkin = ClientAppearance.of(player).usesModSkin();
        if (!modSkin && light == event.getPackedLight()) {
            return;
        }
        event.setCanceled(true);
        redrawing = true;
        try {
            (modSkin ? rendererOf(player) : event.getRenderer()).render(player, player.getViewYRot(event.getPartialTick()), event.getPartialTick(),
                    event.getPoseStack(), event.getMultiBufferSource(), light);
        } finally {
            redrawing = false;
        }
    }

    /** O nome é a última coisa desenhada: a subida é desfeita logo depois, para não levar junto a sombra e o fogo. */
    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        // O desenhista do duelo não avisa quando termina.
        if (event.getEntity() instanceof AbstractClientPlayer player && ClientDuel.viewOf(player) == null) {
            nameLift = SaiyanLayer.nameLift(player);
            event.getPoseStack().translate(0, nameLift, 0);
        }
    }

    @SubscribeEvent
    public static void afterRenderPlayer(RenderPlayerEvent.Post event) {
        event.getPoseStack().translate(0, -nameLift, 0);
        nameLift = 0;
    }

    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (wide == null || !ClientAppearance.of(player).usesModSkin()) {
            return;
        }
        event.setCanceled(true);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        PlayerModel<AbstractClientPlayer> model = rendererOf(player).getModel();
        model.attackTime = 0;
        model.crouching = false;
        model.swimAmount = 0;
        model.setupAnim(player, 0, 0, 0, 0, 0);
        ResourceLocation skin = ClientAppearance.skinOf(player);
        drawArm(event, right ? model.rightArm : model.leftArm, RenderType.entitySolid(skin));
        ModelPart sleeve = right ? model.rightSleeve : model.leftSleeve;
        sleeve.visible = player.isModelPartShown(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE);
        drawArm(event, sleeve, RenderType.entityTranslucent(skin));
    }

    private static void drawArm(RenderArmEvent event, ModelPart part, RenderType type) {
        part.xRot = 0;
        part.render(event.getPoseStack(), event.getMultiBufferSource().getBuffer(type), event.getPackedLight(), OverlayTexture.NO_OVERLAY);
    }
}
