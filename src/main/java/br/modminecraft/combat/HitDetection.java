package br.modminecraft.combat;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Geometria dos golpes: hitbox em cápsula à frente do atacante contra a hurtbox (caixa) do alvo. */
public final class HitDetection {
    private static final double MAX_STEP = 0.2;
    private static final int SEARCH_STEPS = 30;

    private HitDetection() {}

    /**
     * Checagem contínua entre o tick anterior e o atual, para que ninguém atravesse o golpe em alta velocidade.
     *
     * @param aim direção do golpe, normalizada
     */
    public static boolean strikes(Vec3 attackerFrom, Vec3 attackerTo, Vec3 aim, double reach, AABB targetFrom, AABB targetTo) {
        Vec3 attackerMove = attackerTo.subtract(attackerFrom);
        Vec3 targetMove = targetTo.getCenter().subtract(targetFrom.getCenter());
        int steps = Math.max(1, (int) Math.ceil(targetMove.subtract(attackerMove).length() / MAX_STEP));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 origin = attackerFrom.add(attackerMove.scale(t)).add(0, CombatBalance.STRIKE_HEIGHT, 0);
            if (capsuleTouches(origin, aim, reach - CombatBalance.STRIKE_RADIUS, targetFrom.move(targetMove.scale(t)))) {
                return true;
            }
        }
        return false;
    }

    /** Distância exata, e não uma caixa inflada: nas quinas ela aumentaria o alcance em até 5%. */
    private static boolean capsuleTouches(Vec3 origin, Vec3 aim, double length, AABB box) {
        double limit = CombatBalance.STRIKE_RADIUS * CombatBalance.STRIKE_RADIUS;
        double near = 0;
        double far = length;
        // A distância até uma caixa é convexa ao longo da linha: a busca ternária acha o ponto mais próximo.
        for (int i = 0; i < SEARCH_STEPS; i++) {
            double third = (far - near) / 3;
            if (distanceSqr(origin.add(aim.scale(near + third)), box) <= distanceSqr(origin.add(aim.scale(far - third)), box)) {
                far -= third;
            } else {
                near += third;
            }
        }
        return distanceSqr(origin.add(aim.scale((near + far) / 2)), box) <= limit;
    }

    private static double distanceSqr(Vec3 point, AABB box) {
        double x = Math.max(0, Math.max(box.minX - point.x, point.x - box.maxX));
        double y = Math.max(0, Math.max(box.minY - point.y, point.y - box.maxY));
        double z = Math.max(0, Math.max(box.minZ - point.z, point.z - box.maxZ));
        return x * x + y * y + z * z;
    }

    /** Defesa vale para o semicírculo à frente. */
    public static boolean isFrontal(Vec3 defender, float defenderYaw, Vec3 attacker) {
        Vec3 facing = Vec3.directionFromRotation(0, defenderYaw);
        Vec3 toAttacker = attacker.subtract(defender);
        return facing.x * toAttacker.x + facing.z * toAttacker.z > 0;
    }
}
