package br.modminecraft.planet;

import br.modminecraft.world.ModDimensions;
import gravitychanger.api.GravityChangerAPI;
import gravitychanger.util.RotationUtil;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Quem está no planeta fica em pé em relação ao centro, e não a um dos seis lados. A câmera, o corpo, os olhos e a mira usam
 * esta mesma conta, no jogo e no servidor.
 */
public final class PlanetPose {
    private static final boolean AVAILABLE = ModList.get().isLoaded("gravitychanger");

    private PlanetPose() {}

    /** O planeta que puxa esta entidade, ou nulo se a gravidade é a comum. */
    @Nullable
    public static Planet planetOf(Entity entity) {
        return AVAILABLE && entity.level().dimension() == ModDimensions.KAIO ? Planet.around(entity.position()) : null;
    }

    /** Rotação do mundo para os eixos de quem está em pé neste ponto. */
    public static Quaternionf rotation(Entity entity, Planet planet, Vec3 feet) {
        return upright(RotationUtil.getWorldRotationQuaternion(GravityChangerAPI.getGravityDirection(entity)), planet, feet);
    }

    /** Completa a rotação de um dos seis lados até o "para cima" sair do centro do planeta. */
    public static Quaternionf upright(Quaternionf side, Planet planet, Vec3 feet) {
        Vector3f up = feet.subtract(planet.center()).normalize().toVector3f().rotate(side);
        return new Quaternionf().rotationTo(up, new Vector3f(0, 1, 0)).mul(side);
    }

    public static Vec3 eyes(Entity entity, Planet planet, Vec3 feet) {
        return feet.add(new Vec3(new Vector3f(0, entity.getEyeHeight(), 0).rotate(rotation(entity, planet, feet).conjugate())));
    }

    public static Vec3 view(Entity entity, Planet planet, float pitch, float yaw) {
        float up = -pitch * Mth.DEG_TO_RAD;
        float around = -yaw * Mth.DEG_TO_RAD;
        Vector3f local = new Vector3f(Mth.sin(around) * Mth.cos(up), Mth.sin(up), Mth.cos(around) * Mth.cos(up));
        return new Vec3(local.rotate(rotation(entity, planet, entity.position()).conjugate()));
    }
}
