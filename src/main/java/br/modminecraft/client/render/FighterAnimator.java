package br.modminecraft.client.render;

import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.combat.FighterState;
import br.modminecraft.network.DuelStatePacket.FighterView;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/** Lembra a última postura de cada lutador para que a troca de estado seja uma passagem curta, e não um salto. */
final class FighterAnimator {
    private static final float BLEND_TICKS = 2;
    private static final float GET_UP_TICKS = 6;
    private static final float SPEED_SMOOTHING = 0.5F;
    private static final Map<LivingEntity, Track> TRACKS = new WeakHashMap<>();

    private FighterAnimator() {}

    private static final class Track {
        FighterView view;
        float viewAge;
        float age;
        float forward;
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

        FighterPose pose = FighterPose.of(view.state(), view.attack(), ticks, age, forward, right);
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

    static float forwardSpeed(LivingEntity entity) {
        Track track = TRACKS.get(entity);
        return track == null ? 0 : track.forward;
    }

    private static boolean isNewMove(FighterView before, FighterView now) {
        return before.state() != now.state() || before.attack() != now.attack() && now.state() == FighterState.ATTACKING
                || now.stateTicks() < before.stateTicks();
    }
}
