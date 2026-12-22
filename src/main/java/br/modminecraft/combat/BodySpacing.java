package br.modminecraft.combat;

import net.minecraft.world.phys.Vec3;

/**
 * Impede que um lutador atravesse o outro. Cada lado corrige só o próprio movimento: o cliente cuida do
 * jogador e o servidor cuida do rival, com esta mesma conta.
 */
public final class BodySpacing {
    /** Distância mínima entre os centros. Menor que a de parada dos golpes, para não mudar o alcance dos combos. */
    public static final double MIN_DISTANCE = 1.0;
    private static final double BODY_HEIGHT = 1.8;
    /** Parte da sobreposição desfeita por tick; baixa o bastante para não tremer. */
    private static final double PUSH = 0.4;

    private BodySpacing() {}

    public static boolean isSolid(FighterState a, FighterState b) {
        return a != FighterState.KNOCKED_OUT && b != FighterState.KNOCKED_OUT;
    }

    /**
     * @param velocity deslocamento pretendido neste tick
     * @param glide    contorna o outro sem perder velocidade (esquiva) em vez de parar nele
     * @return deslocamento corrigido; a parte vertical não muda
     */
    public static Vec3 adjust(Vec3 self, Vec3 other, Vec3 velocity, boolean glide) {
        if (Math.abs(self.y - other.y) >= BODY_HEIGHT) {
            return velocity;
        }
        Vec3 away = new Vec3(self.x - other.x, 0, self.z - other.z);
        Vec3 step = new Vec3(velocity.x, 0, velocity.z);
        double distance = away.length();
        double free = distance <= MIN_DISTANCE ? 0 : timeToContact(away, step);
        if (free >= 1) {
            return velocity;
        }
        Vec3 contact = away.add(step.scale(free));
        Vec3 normal = contact.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : contact.normalize();
        Vec3 rest = step.scale(1 - free);
        double outward = rest.dot(normal);
        if (outward < 0) {
            Vec3 side = rest.subtract(normal.scale(outward));
            if (glide) {
                Vec3 tangent = side.lengthSqr() < 1.0e-6 ? new Vec3(-normal.z, 0, normal.x) : side.normalize();
                side = tangent.scale(rest.length());
            }
            rest = side;
            outward = 0;
        }
        double push = Math.max(0, MIN_DISTANCE - distance) * PUSH;
        Vec3 result = step.scale(free).add(rest).add(normal.scale(Math.max(0, push - outward)));
        return new Vec3(result.x, velocity.y, result.z);
    }

    /** Fração do passo até encostar no outro; 1 ou mais se não encosta. */
    private static double timeToContact(Vec3 away, Vec3 step) {
        double a = step.lengthSqr();
        double b = away.dot(step);
        double c = away.lengthSqr() - MIN_DISTANCE * MIN_DISTANCE;
        double root = b * b - a * c;
        return a < 1.0e-9 || b >= 0 || root < 0 ? 1 : (-b - Math.sqrt(root)) / a;
    }
}
