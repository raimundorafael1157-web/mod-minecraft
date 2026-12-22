package br.modminecraft.client.render;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.entity.RivalEntity;
import br.modminecraft.network.DuelStatePacket.FighterView;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Function;

/** Desenha um lutador; jogador e rival usam a mesma animação, só muda a textura. */
public final class FighterRenderer<T extends LivingEntity> extends LivingEntityRenderer<T, FighterModel<T>> {
    private static final ResourceLocation RIVAL_TEXTURE =
            new ResourceLocation(ModMinecraft.MOD_ID, "textures/entity/training_rival.png");
    private static final float PLAYER_SCALE = 0.9375F;
    private static final float FALL_TICKS = 5;
    private final Function<T, ResourceLocation> texture;

    private FighterRenderer(EntityRendererProvider.Context context, boolean slim, Function<T, ResourceLocation> texture) {
        super(context, new FighterModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim), 0.5F);
        this.texture = texture;
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidArmorModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
    }

    public static FighterRenderer<RivalEntity> forRival(EntityRendererProvider.Context context) {
        return new FighterRenderer<>(context, false, rival -> RIVAL_TEXTURE);
    }

    static FighterRenderer<AbstractClientPlayer> forPlayer(EntityRendererProvider.Context context, boolean slim) {
        return new FighterRenderer<>(context, slim, AbstractClientPlayer::getSkinTextureLocation);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture.apply(entity);
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        pose.scale(PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE);
    }

    @Override
    protected boolean shouldShowName(T entity) {
        return false;
    }

    @Override
    protected void setupRotations(T entity, PoseStack pose, float age, float bodyYaw, float partialTick) {
        super.setupRotations(entity, pose, age, bodyYaw, partialTick);
        FighterView view = ClientDuel.viewOf(entity);
        if (view != null && FighterModel.isLyingDown(view)) {
            float p = Math.min(1, (view.stateTicks() + partialTick) / FALL_TICKS);
            pose.translate(0, 0.15F * p, 0);
            pose.mulPose(Axis.XP.rotationDegrees(80 * p));
        }
    }
}
