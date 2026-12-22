package br.modminecraft.planet;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Bola de blocos que puxa para o centro. */
public record Planet(Vec3 center, int radius) {
    /** Protótipo: um planeta de cada tamanho, para comparar. */
    public static final List<Planet> ALL = List.of(at(0, 10), at(1, 16), at(2, 24), at(3, 32), at(4, 48));
    /** O lado só troca quando o outro eixo passa deste fator; sem folga, ele oscilaria na divisa. */
    private static final double SWITCH_MARGIN = 1.12;

    private static final double HOLD = 3;

    private static Planet at(int index, int radius) {
        return new Planet(new Vec3(index * 256 + 0.5, 128.5, 0.5), radius);
    }

    /** Até onde a gravidade alcança. */
    public double reach() {
        return radius * 1.5 + 24;
    }

    @Nullable
    public static Planet around(Vec3 position) {
        return around(position, false);
    }

    /** @param held já está sendo puxado; a folga evita entrar e sair a cada tick no limite do alcance */
    @Nullable
    public static Planet around(Vec3 position, boolean held) {
        for (Planet planet : ALL) {
            if (planet.center.distanceTo(position) < planet.reach() + (held ? HOLD : 0)) {
                return planet;
            }
        }
        return null;
    }

    /** Lado para onde se cai: o eixo que mais aponta para o centro. */
    public Direction pull(Vec3 position, Direction current) {
        Vec3 toCenter = center.subtract(position);
        Direction best = Direction.getNearest(toCenter.x, toCenter.y, toCenter.z);
        return along(toCenter, current) * SWITCH_MARGIN >= along(toCenter, best) ? current : best;
    }

    /** 1 no meio de um lado, 0,71 na divisa entre dois, 0,58 onde três se encontram. */
    public double alignment(Vec3 position, Direction pull) {
        return along(center.subtract(position).normalize(), pull);
    }

    private static double along(Vec3 vector, Direction direction) {
        return vector.x * direction.getStepX() + vector.y * direction.getStepY() + vector.z * direction.getStepZ();
    }
}
