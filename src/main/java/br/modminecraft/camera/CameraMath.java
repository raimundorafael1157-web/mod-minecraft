package br.modminecraft.camera;

import br.modminecraft.combat.CombatBalance;

/** Contas da câmera de combate, separadas do Minecraft para poderem ser testadas. */
public final class CameraMath {
    /** Quanto a câmera se afasta por bloco de separação entre os lutadores. */
    private static final double DISTANCE_PER_BLOCK = 0.3;

    private static final double SIDE_VIEW_DISTANCE_PER_BLOCK = 0.35;
    public static final double MAX_LOCKED_TURN = 260;
    private static final double FULL_TURN_SEPARATION = 2;

    /** A câmera abre um pouco para o lado e, de perto, bem mais, para o jogador não cobrir o rival. */
    private static final double SIDE_ANGLE = 12;
    private static final double CLOSE_SIDE_ANGLE = 35;
    private static final double CLOSE_SIDE_FULL = 1.5;
    private static final double CLOSE_SIDE_END = 5;

    private CameraMath() {}

    /** Graus de abertura lateral: máxima com os lutadores colados, mínima a partir de 5 blocos. */
    public static double sideAngle(double separation) {
        double closeness = clamp((CLOSE_SIDE_END - separation) / (CLOSE_SIDE_END - CLOSE_SIDE_FULL), 0, 1);
        return SIDE_ANGLE + (CLOSE_SIDE_ANGLE - SIDE_ANGLE) * closeness;
    }

    /** 5 blocos na separação inicial; afasta ou aproxima conforme a luta, sempre entre 3 e 10. */
    public static double desiredDistance(double separation) {
        double distance = CombatBalance.CAMERA_DEFAULT_DISTANCE
                + (separation - CombatBalance.START_DISTANCE) * DISTANCE_PER_BLOCK;
        return clamp(distance, CombatBalance.CAMERA_MIN_DISTANCE, CombatBalance.CAMERA_MAX_DISTANCE);
    }

    /** Com a órbita aberta a luta é vista de lado e precisa de mais espaço para caber na tela. */
    public static double desiredDistance(double separation, double orbitYaw) {
        double extra = Math.abs(Math.sin(Math.toRadians(orbitYaw))) * separation * SIDE_VIEW_DISTANCE_PER_BLOCK;
        return Math.min(desiredDistance(separation) + extra, CombatBalance.CAMERA_MAX_DISTANCE);
    }

    /** Graus por segundo com o alvo travado: menos de perto, onde um passo muda muito a direção até o rival. */
    public static double lockedTurnLimit(double separation) {
        return MAX_LOCKED_TURN * clamp(separation / FULL_TURN_SEPARATION, 0.35, 1);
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
