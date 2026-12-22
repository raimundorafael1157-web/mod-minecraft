package br.modminecraft.combat;

import net.minecraft.world.phys.Vec3;

/**
 * Deslocamento imposto por uma mecânica (esquiva, avanço, empurrão, lançamento): velocidade horizontal
 * constante por alguns ticks e trajetória vertical com gravidade. As colisões são as do próprio jogo.
 */
public record ScriptedMotion(Vec3 velocity, double gravity, int ticks) {
    private static final double LAUNCH_LIFT = 0.45;
    private static final double LAUNCH_GRAVITY = 0.08;

    public Vec3 velocityAt(int tick) {
        return new Vec3(velocity.x, velocity.y - gravity * tick, velocity.z);
    }

    public static ScriptedMotion slide(Vec3 direction, double distance, int ticks) {
        Vec3 flat = flat(direction);
        return new ScriptedMotion(flat.scale(distance / ticks), 0, ticks);
    }

    public static ScriptedMotion launch(Vec3 direction, double distance) {
        int ticks = CombatBalance.LAUNCH_MOTION_TICKS;
        Vec3 v = flat(direction).scale(distance / ticks);
        return new ScriptedMotion(new Vec3(v.x, LAUNCH_LIFT, v.z), LAUNCH_GRAVITY, ticks);
    }

    private static Vec3 flat(Vec3 direction) {
        return new Vec3(direction.x, 0, direction.z).normalize();
    }
}
