package br.modminecraft.client.render;

import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.combat.FighterState;
import br.modminecraft.network.DuelStatePacket.FighterView;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/** Lembra a última postura de cada lutador para que a troca de estado seja uma passagem curta, e não um salto. */
public final class FighterAnimator {
    private static final float BLEND_TICKS = 2;
    private static final float GET_UP_TICKS = 6;
    private static final float SPEED_SMOOTHING = 0.5F;
    /** A partir desta velocidade, em blocos por tick, o corpo já avança sozinho. */
    private static final float ADVANCING_SPEED = 0.12F;
    private static final float NEVER = -1000;
    private static final Map<LivingEntity, Track> TRACKS = new WeakHashMap<>();

    private FighterAnimator() {}

    public static void onWall(LivingEntity victim) {
        TRACKS.computeIfAbsent(victim, e -> new Track()).wallAt = victim.tickCount;
    }

    public static void onBlock(LivingEntity victim) {
        TRACKS.computeIfAbsent(victim, e -> new Track()).blockedAt = victim.tickCount;
    }

    /** Fim do duelo: nenhuma postura nem entidade fica guardada. */
    public static void clear() {
        TRACKS.clear();
    }

    private static final class Track {
        FighterView view;
        float viewAge;
        float age;
        float forward;
        /** Quando o servidor avisou de uma parede ou de um golpe defendido, na idade da entidade. */
        float wallAt = NEVER;
        float blockedAt = NEVER;
        boolean landing;
        FighterPose shown;
        FighterPose from;
    }

    /** @param age idade da entidade com a fração do quadro; chamar de novo no mesmo quadro dá o mesmo resultado */
    static FighterPose pose(LivingEntity entity, float age) {
        FighterView view = ClientDuel.viewOf(entity);
        Track track = TRACKS.computeIfAbsent(entity, e -> new Track());
        if (track.shown != null && track.view == view && track.age == age) {
            return track.shown;
        }
        if (track.view != view) {
            if (track.view != null && isNewMove(track.view, view)) {
                track.from = track.shown;
                track.landing = track.view.state() == FighterState.LAUNCHED && view.state() == FighterState.IDLE;
            }
            track.view = view;
            track.viewAge = age;
        }
        // Conta desde a chegada do pacote, que não coincide com a virada do tick do cliente.
        float ticks = view.stateTicks() + Mth.clamp(age - track.viewAge, 0, 1);

        float yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
        float dx = (float) (entity.getX() - entity.xo);
        float dz = (float) (entity.getZ() - entity.zo);
        float forward = dz * Mth.cos(yaw) - dx * Mth.sin(yaw);
        float right = -dx * Mth.cos(yaw) - dz * Mth.sin(yaw);
        track.forward = Mth.lerp(Mth.clamp((age - track.age) * SPEED_SMOOTHING, 0, 1), track.forward, forward);
        track.age = age;

        FighterPose pose = move(track, view, ticks, age, forward, right)
                .advancing(1 - Mth.clamp(Math.abs(track.forward) / ADVANCING_SPEED, 0, 1));
        if (track.from != null) {
            float duration = view.state() == FighterState.IDLE && track.from.fall() > 0.5F ? GET_UP_TICKS : BLEND_TICKS;
            pose = track.from.towards(pose, FighterPose.smooth(ticks / duration));
            if (ticks >= duration) {
                track.from = null;
            }
        }
        track.shown = pose;
        return pose;
    }

    /** Nocaute vence reação, que vence golpe, que vence guarda: os estados do servidor já se excluem. */
    private static FighterPose move(Track track, FighterView view, float ticks, float age, float forward, float right) {
        FighterState state = view.state();
        float wall = age - track.wallAt;
        float blocked = age - track.blockedAt;
        if ((state == FighterState.LAUNCHED || state == FighterState.HIT_STUN) && wall >= 0 && wall < FighterPose.WALL_TICKS) {
            return FighterPose.wall(wall);
        }
        if (state == FighterState.GUARDING && blocked >= 0 && blocked < FighterPose.BLOCK_KICK_TICKS) {
            return FighterPose.blocked(blocked);
        }
        if (state == FighterState.IDLE && track.landing && ticks < FighterPose.LANDED_TICKS) {
            return FighterPose.landed(ticks);
        }
        return FighterPose.of(state, view.attack(), ticks, age, forward, right);
    }

    static float forwardSpeed(LivingEntity entity) {
        Track track = TRACKS.get(entity);
        return track == null ? 0 : track.forward;
    }

    private static boolean isNewMove(FighterView before, FighterView now) {
        return before.state() != now.state() || before.attack() != now.attack() && now.state() == FighterState.ATTACKING
                || now.stateTicks() < before.stateTicks();
    }
}
