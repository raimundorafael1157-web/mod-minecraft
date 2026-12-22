package br.modminecraft.entity;

import br.modminecraft.combat.BodySpacing;
import br.modminecraft.combat.ScriptedMotion;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Corpo do Rival de Treinamento. Não decide nada: o duelo informa a velocidade e a direção a cada tick,
 * e a entidade só aplica movimento e colisões.
 */
public class RivalEntity extends PathfinderMob {
    private static final double GRAVITY = 0.08;
    private static final double AIR_DRAG = 0.98;
    /** Sem ordens do duelo por este tempo, a entidade some em vez de ficar órfã no mundo. */
    private static final int ORPHAN_TICKS = 20;

    private Vec3 walk = Vec3.ZERO;
    @Nullable
    private ScriptedMotion motion;
    private int motionTick;
    /** Onde está o corpo que não pode ser atravessado. */
    @Nullable
    private Vec3 obstacle;
    private int ticksWithoutOrders;

    public RivalEntity(EntityType<? extends RivalEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes();
    }

    /** Ordem do duelo para o próximo tick. */
    public void command(Vec3 walkVelocity, float yaw) {
        ticksWithoutOrders = 0;
        walk = walkVelocity;
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    public void avoid(@Nullable Vec3 body) {
        obstacle = body;
    }

    public void play(ScriptedMotion next) {
        motion = next;
        motionTick = 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && ++ticksWithoutOrders > ORPHAN_TICKS) {
            discard();
        }
    }

    @Override
    public void travel(Vec3 ignored) {
        if (!level().isClientSide) {
            Vec3 velocity;
            boolean scripted = motion != null;
            if (motion != null) {
                velocity = motion.velocityAt(motionTick);
                if (++motionTick >= motion.ticks()) {
                    motion = null;
                }
            } else {
                double fall = onGround() ? 0 : getDeltaMovement().y;
                velocity = new Vec3(walk.x, (fall - GRAVITY) * AIR_DRAG, walk.z);
            }
            if (obstacle != null) {
                velocity = BodySpacing.adjust(position(), obstacle, velocity, scripted);
            }
            setDeltaMovement(velocity);
            move(MoverType.SELF, velocity);
        }
        calculateEntityAnimation(false);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
        // O duelo controla a distância entre os lutadores.
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed(net.minecraft.world.entity.player.Player player) {
        return false;
    }
}
