package br.modminecraft.mixin;

import br.modminecraft.planet.Planet;
import br.modminecraft.planet.PlanetPose;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Olhos e mira seguem a inclinação mostrada na tela. A prioridade baixa faz estas respostas virem antes das do Gravity Control. */
@Mixin(value = Entity.class, priority = 500)
public abstract class EntityViewMixin {
    @Inject(method = "calculateViewVector", at = @At("HEAD"), cancellable = true)
    private void modminecraft$view(float pitch, float yaw, CallbackInfoReturnable<Vec3> callback) {
        Entity self = (Entity) (Object) this;
        Planet planet = PlanetPose.planetOf(self);
        if (planet != null) {
            callback.setReturnValue(PlanetPose.view(self, planet, pitch, yaw));
        }
    }

    @Inject(method = "getEyePosition()Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private void modminecraft$eyes(CallbackInfoReturnable<Vec3> callback) {
        Entity self = (Entity) (Object) this;
        Planet planet = PlanetPose.planetOf(self);
        if (planet != null) {
            callback.setReturnValue(PlanetPose.eyes(self, planet, self.position()));
        }
    }

    @Inject(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private void modminecraft$eyes(float partialTick, CallbackInfoReturnable<Vec3> callback) {
        Entity self = (Entity) (Object) this;
        Planet planet = PlanetPose.planetOf(self);
        if (planet != null) {
            callback.setReturnValue(PlanetPose.eyes(self, planet, self.getPosition(partialTick)));
        }
    }
}
