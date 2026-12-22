package br.modminecraft.camera;

import br.modminecraft.combat.CombatBalance;

/** Contas da câmera de combate, separadas do Minecraft para poderem ser testadas. */
public final class CameraMath {
    /** Quanto a câmera se afasta por bloco de separação entre os lutadores. */
    private static final double DISTANCE_PER_BLOCK = 0.3;

    private CameraMath() {}

    /** 5 blocos na separação inicial; afasta ou aproxima conforme a luta, sempre entre 3 e 10. */
    public static double desiredDistance(double separation) {
        double distance = CombatBalance.CAMERA_DEFAULT_DISTANCE
                + (separation - CombatBalance.START_DISTANCE) * DISTANCE_PER_BLOCK;
        return clamp(distance, CombatBalance.CAMERA_MIN_DISTANCE, CombatBalance.CAMERA_MAX_DISTANCE);
    }

    /** Fração do caminho a percorrer neste quadro; independe da taxa de quadros. */
    public static double smoothing(double speed, double seconds) {
        return 1 - Math.exp(-speed * seconds);
    }

    public static double approach(double current, double target, double speed, double seconds) {
        return current + (target - current) * smoothing(speed, seconds);
    }

    /** Aproxima um ângulo pelo lado mais curto, com velocidade máxima para não haver giros bruscos. */
    public static float approachAngle(float current, float target, double speed, double maxDegreesPerSecond, double seconds) {
        double delta = wrap(target - current);
        double limit = maxDegreesPerSecond * seconds;
        return current + (float) clamp(delta * smoothing(speed, seconds), -limit, limit);
    }

    public static float wrap(float degrees) {
        float wrapped = degrees % 360;
        if (wrapped >= 180) {
            wrapped -= 360;
        } else if (wrapped < -180) {
            wrapped += 360;
        }
        return wrapped;
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
