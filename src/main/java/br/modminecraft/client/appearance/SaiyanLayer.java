package br.modminecraft.client.appearance;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.HairFit;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Cabelo preso à cabeça e cauda presa ao tronco, no desenho comum e no duelo, sem ocupar espaço de equipamento. */
public final class SaiyanLayer<M extends PlayerModel<AbstractClientPlayer>> extends RenderLayer<AbstractClientPlayer, M> {
    private static final ResourceLocation HAIR = model("hair_base");
    private static final ResourceLocation HAIR_HIGH = model("hair_base_high");
    private static final ResourceLocation TAIL = model("tail_base");
    /** Modelos que nenhum item usa e por isso precisam ser pedidos ao jogo. */
    public static final List<ResourceLocation> MODELS = List.of(HAIR, HAIR_HIGH, TAIL);

    public SaiyanLayer(RenderLayerParent<AbstractClientPlayer, M> parent) {
        super(parent);
    }

    private static ResourceLocation model(String name) {
        return new ResourceLocation(ModMinecraft.MOD_ID, "item/saiyan/" + name);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        Appearance appearance = ClientAppearance.of(player);
        if (player.isInvisible() || player.isSpectator()) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        // Com elmo, abóbora ou cabeça equipados, as mechas atravessariam o item.
        if (appearance.hasHair() && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            BakedModel hair = baked(appearance.fit() == HairFit.HIGH ? HAIR_HIGH : HAIR);
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            CustomHeadLayer.translateToHead(pose, false);
            hair.getTransforms().getTransform(ItemDisplayContext.HEAD).apply(false, pose);
            pose.translate(-0.5, -0.5, -0.5);
            draw(hair, pose, buffers, light, overlay);
            pose.popPose();
        }
        if (appearance.tail()) {
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            // O modelo foi guardado com y para cima; o tronco usa y para baixo.
            pose.translate(-0.5, 1, 0.5);
            pose.mulPose(Axis.XP.rotationDegrees(180));
            draw(baked(TAIL), pose, buffers, light, overlay);
            pose.popPose();
        }
    }

    private static BakedModel baked(ResourceLocation id) {
        return Minecraft.getInstance().getModelManager().getModel(id);
    }

    private static void draw(BakedModel model, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft.getInstance().getItemRenderer().renderModelLists(model, ItemStack.EMPTY, light, overlay, pose,
                buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS)));
    }
}
