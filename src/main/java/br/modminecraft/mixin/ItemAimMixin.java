package br.modminecraft.mixin;

import br.modminecraft.planet.PlanetPose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Baldes, barcos e outros itens calculam a mira por conta própria. */
@Mixin(Item.class)
public abstract class ItemAimMixin {
    @Inject(method = "getPlayerPOVHitResult", at = @At("HEAD"), cancellable = true)
    private static void modminecraft$aim(Level level, Player player, ClipContext.Fluid fluid, CallbackInfoReturnable<BlockHitResult> callback) {
        if (PlanetPose.planetOf(player) != null) {
            Vec3 from = player.getEyePosition();
            Vec3 to = from.add(player.getLookAngle().scale(player.getBlockReach()));
            callback.setReturnValue(level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, fluid, player)));
        }
    }
}
