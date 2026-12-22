package br.modminecraft.client.duel;

import br.modminecraft.ModMinecraft;
import br.modminecraft.camera.CameraMath;
import br.modminecraft.client.ClientConfig;
import br.modminecraft.client.input.ClientInput;
import br.modminecraft.client.render.ImpactEffects;
import br.modminecraft.combat.CombatBalance;
import br.modminecraft.input.StickMath;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Câmera do duelo. Com o alvo travado, fica atrás do jogador na linha dos dois lutadores e o
 * analógico direito (ou o mouse) apenas desvia o ângulo; destravada, segue a visão do jogador.
 */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class DuelCamera {
    private static final double PIVOT_HEIGHT = 1.5;
    /** A câmera fica à esquerda: jogador à direita da tela, rival à esquerda. */
    private static final double SHOULDER = 2;
    /** Campo de visão só do duelo, proporcional ao que o jogador configurou. */
    private static final double FOV_SCALE = 0.75;
    private static final float BASE_PITCH = 14;
    private static final float MAX_ORBIT_YAW = 80;
    private static final float MAX_ORBIT_PITCH = 40;
    private static final double ORBIT_RETURN_SPEED = 1.5;
    private static final double TURN_SPEED = 14;
    private static final double MAX_TURN = 720;
    private static final double CAMERA_SPEED = 7;
    private static final double WALL_MARGIN = 0.2;
    private static final double WALL_RELEASE_SPEED = 5;
    private static final double DISTANCE_SPEED = 6;
    /** Muito perto, a direção até o alvo oscila; abaixo disto o giro do jogador e o da câmera param. */
    private static final double MIN_TURN_DISTANCE = 0.4;
    private static final double MIN_CAMERA_TURN_DISTANCE = 0.9;

    private static boolean ready;
    private static float yaw;
    private static float pitch;
    private static double distance;
    private static double focusBlend;
    private static float orbitYaw;
    private static float orbitPitch;
    private static float lineYaw;
    /** Parte do caminho até a posição ideal que estava livre de obstáculos no último quadro. */
    private static double freeFraction;
    private static float frameSeconds;
    private static float expectedYaw;
    private static float expectedPitch;

    private DuelCamera() {}

    static void reset() {
        ready = false;
        orbitYaw = 0;
        orbitPitch = 0;
    }

    /** Chamado a cada quadro, antes da renderização. */
    public static void updateFrame(float seconds, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!ClientDuel.isActive() || player == null || mc.isPaused()) {
            return;
        }
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        frameSeconds = seconds;
        Entity target = ClientDuel.lockedTarget();
        Entity rival = ClientDuel.rival();
        float targetYaw;
        float targetPitch;
        double targetDistance = CombatBalance.CAMERA_DEFAULT_DISTANCE;
        double maxTurn = MAX_TURN;
        if (target != null) {
            readOrbit(player, seconds);
            Vec3 toTarget = target.getPosition(partialTick).subtract(player.getPosition(partialTick));
            double separation = toTarget.horizontalDistance();
            float directYaw = yaw(toTarget, player.getYRot());
            if (separation > MIN_TURN_DISTANCE && ClientDuel.playerIsControlled()) {
                turnPlayer(player, directYaw, seconds);
            }
            if (separation > MIN_CAMERA_TURN_DISTANCE || !ready) {
                lineYaw = directYaw;
            }
            targetDistance = CameraMath.desiredDistance(player.distanceTo(target), orbitYaw);
            maxTurn = CameraMath.lockedTurnLimit(separation);
            targetYaw = lineYaw + (float) CameraMath.sideAngle(separation) + orbitYaw;
            float heightAngle = (float) -Math.toDegrees(Math.atan2(toTarget.y, Math.max(3, separation)));
            targetPitch = Mth.clamp(BASE_PITCH + heightAngle * 0.6F + orbitPitch, -60, 75);
        } else {
            orbitYaw = 0;
            orbitPitch = 0;
            targetYaw = player.getYRot();
            targetPitch = player.getXRot();
        }
        expectedYaw = player.getYRot();
        expectedPitch = player.getXRot();
        if (!ready) {
            if (rival == null) {
                return;
            }
            ready = true;
            yaw = targetYaw;
            pitch = targetPitch;
            distance = targetDistance;
            freeFraction = 1;
            focusBlend = target == null ? 0 : 1;
            return;
        }
        double speed = target == null ? CAMERA_SPEED * 3 : CAMERA_SPEED;
        yaw = CameraMath.approachAngle(yaw, targetYaw, speed, maxTurn, seconds);
        pitch = CameraMath.approachAngle(pitch, targetPitch, speed, CameraMath.MAX_LOCKED_TURN, seconds);
        distance = CameraMath.approach(distance, targetDistance, DISTANCE_SPEED, seconds);
        focusBlend = CameraMath.approach(focusBlend, target == null ? 0 : 1, 6, seconds);
    }

    /** O giro do mouse chega como rotação do jogador; com o alvo travado ele vira desvio da câmera. */
    private static void readOrbit(LocalPlayer player, float seconds) {
        float mouseYaw = ready ? Mth.wrapDegrees(player.getYRot() - expectedYaw) : 0;
        float mousePitch = ready ? player.getXRot() - expectedPitch : 0;
        StickMath.Axis2 look = StickMath.lookDelta(ClientInput.get().lookStick(), ClientConfig.sensitivityPercent() / 100F, seconds);
        if (Minecraft.getInstance().screen != null) {
            look = StickMath.Axis2.ZERO;
        }
        boolean idle = look.isZero() && Math.abs(mouseYaw) < 0.01F && Math.abs(mousePitch) < 0.01F;
        orbitYaw = Mth.clamp(orbitYaw + mouseYaw + look.x(), -MAX_ORBIT_YAW, MAX_ORBIT_YAW);
        orbitPitch = Mth.clamp(orbitPitch + mousePitch + look.y(), -MAX_ORBIT_PITCH, MAX_ORBIT_PITCH);
        if (idle) {
            orbitYaw = (float) CameraMath.approach(orbitYaw, 0, ORBIT_RETURN_SPEED, seconds);
            orbitPitch = (float) CameraMath.approach(orbitPitch, 0, ORBIT_RETURN_SPEED, seconds);
        }
        rotate(player, -mouseYaw, -mousePitch);
    }

    private static void turnPlayer(LocalPlayer player, float targetYaw, float seconds) {
        float next = CameraMath.approachAngle(player.getYRot(), targetYaw, TURN_SPEED, MAX_TURN, seconds);
        float nextPitch = CameraMath.approachAngle(player.getXRot(), 0, TURN_SPEED, MAX_TURN, seconds);
        rotate(player, next - player.getYRot(), nextPitch - player.getXRot());
    }

    private static void rotate(LocalPlayer player, float deltaYaw, float deltaPitch) {
        player.setYRot(player.getYRot() + deltaYaw);
        player.yRotO += deltaYaw;
        player.setXRot(player.getXRot() + deltaPitch);
        player.xRotO += deltaPitch;
    }

    private static float yaw(Vec3 direction, float fallback) {
        return direction.horizontalDistanceSqr() < 1.0e-4 ? fallback
                : (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
    }

    private static float pitch(Vec3 direction) {
        return (float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
    }

    /** Só altera o quadro atual: ao sair do duelo o campo de visão configurado volta sozinho. */
    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (ready && ClientDuel.isActive() && event.usedConfiguredFov()) {
            event.setFOV(Minecraft.getInstance().options.fov().get() * FOV_SCALE);
        }
    }

    /** Sem o contorno do bloco mirado: junto do limite ele desenharia as barreiras invisíveis. */
    @SubscribeEvent
    public static void onBlockOutline(RenderHighlightEvent.Block event) {
        if (ClientDuel.isActive()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ready || !ClientDuel.isActive() || mc.player == null || event.getCamera().getEntity() != mc.player) {
            return;
        }
        float partial = (float) event.getPartialTick();
        Vec3 pivot = mc.player.getPosition(partial).add(0, PIVOT_HEIGHT, 0);
        Vec3 view = Vec3.directionFromRotation(pitch, yaw);
        Vec3 left = Vec3.directionFromRotation(0, yaw - 90);
        Vec3 offset = left.scale(SHOULDER).subtract(view.scale(distance));
        // O desvio lateral não pode levar a câmera além da distância máxima.
        offset = offset.scale(Math.min(1, CombatBalance.CAMERA_MAX_DISTANCE / offset.length()));
        Vec3 position = clip(mc, pivot, pivot.add(offset));

        Vec3 ahead = pivot.add(view.scale(8)).subtract(position);
        float lookYaw = yaw(ahead, yaw);
        float lookPitch = pitch(ahead);
        Entity rival = ClientDuel.rival();
        if (rival != null && focusBlend > 0.001) {
            // Mira no meio do ângulo entre os dois, para ficarem um de cada lado do centro.
            Vec3 toPlayer = pivot.subtract(0, 0.5, 0).subtract(position);
            Vec3 toRival = rival.getPosition(partial).add(0, 1, 0).subtract(position);
            float playerYaw = yaw(toPlayer, yaw);
            float middleYaw = playerYaw + CameraMath.wrap(yaw(toRival, yaw) - playerYaw) / 2;
            float middlePitch = (pitch(toPlayer) + pitch(toRival)) / 2;
            lookYaw += CameraMath.wrap(middleYaw - lookYaw) * (float) focusBlend;
            lookPitch += (middlePitch - lookPitch) * (float) focusBlend;
        }
        float shake = ImpactEffects.shake();
        lookYaw += shake;
        lookPitch -= shake / 2;
        event.getCamera().setPosition(position);
        event.getCamera().setRotation(lookYaw, lookPitch);
        event.setYaw(lookYaw);
        event.setPitch(lookPitch);
    }

    /** Traz a câmera para perto do jogador se houver parede no caminho; ao liberar, ela recua aos poucos. */
    private static Vec3 clip(Minecraft mc, Vec3 from, Vec3 to) {
        Vec3 path = to.subtract(from);
        double length = path.length();
        double allowed = length;
        for (int i = 0; i < 8; i++) {
            Vec3 corner = new Vec3((i & 1) * 2 - 1, (i >> 1 & 1) * 2 - 1, (i >> 2 & 1) * 2 - 1).scale(WALL_MARGIN);
            HitResult hit = mc.level.clip(new SightContext(from.add(corner), to.add(corner), mc.player));
            if (hit.getType() != HitResult.Type.MISS) {
                allowed = Math.min(allowed, Math.max(0, hit.getLocation().distanceTo(from.add(corner)) - 0.05));
            }
        }
        freeFraction = Math.min(allowed / length, CameraMath.approach(freeFraction, 1, WALL_RELEASE_SPEED, frameSeconds));
        return from.add(path.scale(freeFraction));
    }

    /** Ignora as barreiras invisíveis da arena: perto do limite elas colariam a câmera nas costas do jogador. */
    private static final class SightContext extends ClipContext {
        private SightContext(Vec3 from, Vec3 to, Entity entity) {
            super(from, to, Block.VISUAL, Fluid.NONE, entity);
        }

        @Override
        public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(Blocks.BARRIER) ? Shapes.empty() : super.getBlockShape(state, level, pos);
        }
    }
}
