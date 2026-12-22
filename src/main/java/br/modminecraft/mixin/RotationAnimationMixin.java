package br.modminecraft.mixin;

import br.modminecraft.client.planet.PlanetView;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** O Gravity Control só conhece seis direções; aqui a câmera e o corpo ganham a inclinação que falta. */
@Pseudo
@Mixin(targets = "gravitychanger.RotationAnimation", remap = false)
public abstract class RotationAnimationMixin {
    @Inject(method = "getCurrentGravityRotation", at = @At("RETURN"), cancellable = true, remap = false)
    private void modminecraft$tilt(Direction direction, long time, CallbackInfoReturnable<Quaternionf> callback) {
        Quaternionf tilted = PlanetView.tilt(this, callback.getReturnValue());
        if (tilted != null) {
            callback.setReturnValue(tilted);
        }
    }

    @Inject(method = "getEyeOffset", at = @At("RETURN"), cancellable = true, remap = false)
    private void modminecraft$slide(Quaternionf rotation, Vec3 eye, Direction direction, CallbackInfoReturnable<Vec3> callback) {
        // O original gira em volta do ponto da última animação, que aqui não existe: a câmera sairia dos olhos
        if (PlanetView.isTilted(this)) {
            Vec3 upright = new Vec3(eye.toVector3f().rotate(new Quaternionf(rotation).conjugate()));
            callback.setReturnValue(upright.add(PlanetView.slide(this)));
        }
    }

    /** Sem isto, com a gravidade para baixo ele usaria a câmera comum, sem inclinar. */
    @Inject(method = "isInAnimation", at = @At("RETURN"), cancellable = true, remap = false)
    private void modminecraft$active(CallbackInfoReturnable<Boolean> callback) {
        if (PlanetView.isTilted(this)) {
            callback.setReturnValue(true);
        }
    }
}
