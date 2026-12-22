package br.modminecraft.duel;

import br.modminecraft.combat.ScriptedMotion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Acompanha um corpo arremessado até ele parar ou bater. Cada arremesso vale uma batida, no máximo, e não causa dano. */
final class WallCrash {
    /** Velocidade de aproximação mínima, em blocos por tick (7,5 por segundo). */
    static final double MIN_SPEED = 7.5 / 20;
    /** A posição do jogador chega com atraso: a procura continua um pouco, enquanto ele ainda se move. */
    private static final int LATE_TICKS = 4;

    record Contact(Vec3 point, Vec3 normal) {}

    private final LivingEntity victim;
    private final ScriptedMotion motion;
    private final float ratio;
    private Vec3 last;
    private int tick;

    WallCrash(LivingEntity victim, ScriptedMotion motion, float ratio) {
        this.victim = victim;
        this.motion = motion;
        this.ratio = ratio;
        last = victim.position();
    }

    LivingEntity victim() {
        return victim;
    }

    float ratio() {
        return ratio;
    }

    boolean isOver() {
        return victim.isRemoved() || tick >= motion.ticks() + LATE_TICKS;
    }

    /** @return a batida deste tick, ou nulo */
    @Nullable
    Contact tick(ServerLevel level) {
        double moved = victim.position().subtract(last).horizontalDistance();
        last = victim.position();
        boolean late = tick >= motion.ticks();
        Vec3 step = motion.velocityAt(Math.min(tick, motion.ticks() - 1));
        tick++;
        return late && moved < MIN_SPEED ? null : sweep(level, victim.getBoundingBox(), step);
    }

    /** Move o volume por um tick e devolve o primeiro obstáculo sólido atingido com força. */
    @Nullable
    static Contact sweep(ServerLevel level, AABB box, Vec3 step) {
        AABB path = box.expandTowards(step).inflate(1);
        if (!level.hasChunksAt(BlockPos.containing(path.minX, path.minY, path.minZ), BlockPos.containing(path.maxX, path.maxY, path.maxZ))) {
            return null;
        }
        Vec3 allowed = Entity.collideBoundingBox(null, step, box, level, List.of());
        Direction.Axis hit = null;
        double first = 1;
        for (Direction.Axis axis : Direction.Axis.values()) {
            double wanted = step.get(axis);
            if (Math.abs(wanted) < MIN_SPEED) {
                continue;
            }
            double reached = allowed.get(axis) / wanted;
            if (reached < first - 1.0e-4) {
                first = reached;
                hit = axis;
            }
        }
        if (hit == null) {
            return null;
        }
        double side = Math.signum(step.get(hit));
        Vec3 normal = Vec3.atLowerCornerOf(Direction.fromAxisAndDirection(hit,
                side > 0 ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE).getNormal());
        Vec3 half = new Vec3(box.getXsize(), box.getYsize(), box.getZsize()).scale(0.5);
        Vec3 point = box.getCenter().add(step.scale(first)).subtract(normal.scale(half.get(hit)));
        return new Contact(point, normal);
    }
}
