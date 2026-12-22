package br.modminecraft.client.duel;

import br.modminecraft.client.render.FighterAnimator;
import br.modminecraft.client.render.ImpactEffects;
import br.modminecraft.client.screen.PadScreen;
import br.modminecraft.client.screen.ResultScreen;
import br.modminecraft.combat.BodySpacing;
import br.modminecraft.combat.CombatBalance;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.combat.FighterState;
import br.modminecraft.combat.ScriptedMotion;
import br.modminecraft.network.DuelStatePacket;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;

/** Cópia local do duelo do jogador, atualizada pelo servidor. */
public final class ClientDuel {
    @Nullable
    private static DuelStatePacket state;
    @Nullable
    private static ScriptedMotion motion;
    private static int motionTick;
    private static boolean lockWanted = true;
    @Nullable
    private static CameraType previousCamera;

    private ClientDuel() {}

    @Nullable
    public static DuelStatePacket state() {
        return state;
    }

    public static boolean isActive() {
        return state != null;
    }

    public static void onState(DuelStatePacket next) {
        Minecraft mc = Minecraft.getInstance();
        DuelMatch.Phase previousPhase = state == null ? null : state.phase();
        if (state == null) {
            previousCamera = mc.options.getCameraType();
        }
        state = next;
        if (previousPhase == next.phase()) {
            return;
        }
        if (next.phase() == DuelMatch.Phase.COUNTDOWN) {
            lockWanted = true;
            motion = null;
            DuelCamera.reset();
            closeModScreen(mc);
        } else if (next.phase() == DuelMatch.Phase.RESULTS) {
            mc.setScreen(new ResultScreen());
        }
    }

    public static void onMotion(ScriptedMotion next) {
        motion = next;
        motionTick = 0;
    }

    public static void onEnd() {
        Minecraft mc = Minecraft.getInstance();
        reset();
        closeModScreen(mc);
    }

    /** Também usado ao sair do mundo, quando não há aviso do servidor. */
    public static void reset() {
        state = null;
        motion = null;
        FighterAnimator.clear();
        ImpactEffects.clear();
        if (previousCamera != null) {
            Minecraft.getInstance().options.setCameraType(previousCamera);
            previousCamera = null;
        }
    }

    private static void closeModScreen(Minecraft mc) {
        if (mc.screen instanceof PadScreen) {
            mc.setScreen(null);
        }
    }

    /** Velocidade imposta para este tick, ou nulo se o jogador se move livremente. */
    @Nullable
    static net.minecraft.world.phys.Vec3 nextMotion() {
        if (motion == null) {
            return null;
        }
        if (motionTick >= motion.ticks()) {
            motion = null;
            return net.minecraft.world.phys.Vec3.ZERO;
        }
        return motion.velocityAt(motionTick++);
    }

    /** Quanto o jogador pode andar agora, de 0 a 1. */
    static float moveFactor() {
        if (state == null) {
            return 1;
        }
        return state.phase() == DuelMatch.Phase.FIGHTING && motion == null ? state.player().state().moveFactor : 0;
    }

    static boolean canJump() {
        return state == null || moveFactor() > 0 && state.player().state().canJump();
    }

    static void toggleLock() {
        lockWanted = !lockWanted;
    }

    @Nullable
    public static Entity rival() {
        Minecraft mc = Minecraft.getInstance();
        return state == null || mc.level == null ? null : mc.level.getEntity(state.rivalId());
    }

    /** O rival, se o corpo dele barra o jogador agora. */
    @Nullable
    static Entity solidRival() {
        return state != null && BodySpacing.isSolid(state.player().state(), state.rival().state()) ? rival() : null;
    }

    /** Alvo travado. Além do alcance o travamento se desfaz e volta sozinho quando o rival se aproxima. */
    @Nullable
    public static Entity lockedTarget() {
        Entity rival = rival();
        Minecraft mc = Minecraft.getInstance();
        if (!lockWanted || rival == null || mc.player == null || mc.player.distanceTo(rival) > CombatBalance.LOCK_ON_RANGE) {
            return null;
        }
        return rival;
    }

    /** Estado visual de uma entidade do duelo, ou nulo se ela não participa. */
    @Nullable
    public static DuelStatePacket.FighterView viewOf(Entity entity) {
        if (state == null) {
            return null;
        }
        if (entity.getId() == state.rivalId()) {
            return state.rival();
        }
        return entity == Minecraft.getInstance().player ? state.player() : null;
    }

    static boolean playerIsControlled() {
        return state != null && state.phase() == DuelMatch.Phase.FIGHTING
                && !state.player().state().isReeling() && state.player().state() != FighterState.KNOCKED_OUT;
    }
}
