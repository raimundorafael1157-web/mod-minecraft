package br.modminecraft.client.appearance;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;

/** O desenho comum do jogador com a textura do mod no lugar da textura da conta. */
final class ModSkinRenderer extends PlayerRenderer {
    ModSkinRenderer(EntityRendererProvider.Context context, boolean slim) {
        super(context, slim);
        addLayer(new SaiyanLayer<>(this));
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractClientPlayer player) {
        return ClientAppearance.skinOf(player);
    }
}
