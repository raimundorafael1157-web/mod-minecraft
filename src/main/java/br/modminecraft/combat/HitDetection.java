package br.modminecraft.combat;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Geometria dos golpes: hitbox em cápsula à frente do atacante contra a hurtbox (caixa) do alvo. */
public final class HitDetection {
    private static final double MAX_STEP = 0.2;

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
        double radius = CombatBalance.STRIKE_RADIUS;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 origin = attackerFrom.add(attackerMove.scale(t)).add(0, CombatBalance.STRIKE_HEIGHT, 0);
            AABB hurtBox = targetFrom.move(targetMove.scale(t)).inflate(radius);
            Vec3 tip = origin.add(aim.scale(reach - radius));
            if (hurtBox.contains(origin) || hurtBox.clip(origin, tip).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /** Defesa vale para o semicírculo à frente. */
    public static boolean isFrontal(Vec3 defender, float defenderYaw, Vec3 attacker) {
        Vec3 facing = Vec3.directionFromRotation(0, defenderYaw);
        Vec3 toAttacker = attacker.subtract(defender);
        return facing.x * toAttacker.x + facing.z * toAttacker.z > 0;
    }
}
