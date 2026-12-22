package br.modminecraft.client.planet;

import br.modminecraft.planet.Planet;
import br.modminecraft.planet.PlanetGravity;
import br.modminecraft.planet.PlanetPose;
import gravitychanger.api.GravityChangerAPI;
import gravitychanger.util.RotationUtil;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Mostra cada um em pé em relação ao centro do planeta. A física continua em seis direções; como o "para cima" visível é o
 * mesmo antes e depois da troca de lado, ela não aparece.
 */
public final class PlanetView {
    /** Ao trocar de lado, os pés mudam de lugar em volta do corpo. A vista acompanha neste tempo. */
    private static final float SLIDE_MILLIS = 250;

    /** Quem é o dono de cada animação do Gravity Control. */
    private static final Map<Object, State> STATES = new WeakHashMap<>();

    private static final class State {
        private final WeakReference<LivingEntity> entity;
        private Direction direction;
        private Vec3 position;
        private float yaw;
        private Vec3 slideFrom = Vec3.ZERO;
        private long slideStart;

        private State(LivingEntity entity) {
            this.entity = new WeakReference<>(entity);
        }

        private Vec3 slide() {
            float left = 1 - (Util.getMillis() - slideStart) / SLIDE_MILLIS;
            return left <= 0 ? Vec3.ZERO : slideFrom.scale(left * left * (3 - 2 * left));
        }
    }

    private PlanetView() {}

    /** Antes de a direção mudar neste tick. */
    public static void beforeChange(LivingEntity entity) {
        State state = STATES.computeIfAbsent(GravityChangerAPI.getRotationAnimation(entity), key -> new State(entity));
        state.position = entity.position();
        state.yaw = entity.getYRot();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !event.player.level().isClientSide) {
            return;
        }
        Player player = event.player;
        if (player.isLocalPlayer()) {
            PlanetGravity.pullToCenter(player);
        }
        State state = STATES.get(GravityChangerAPI.getRotationAnimation(player));
        if (state == null) {
            return;
        }
        Direction direction = GravityChangerAPI.getGravityDirection(player);
        Planet planet = PlanetPose.planetOf(player);
        if (state.direction != null && direction != state.direction && planet != null) {
            turn(player, state, direction, planet);
        }
        state.direction = direction;
    }

    /** Mantém a vista parada na troca: o mesmo rumo, escrito nos eixos do novo lado. */
    private static void turn(Player player, State state, Direction direction, Planet planet) {
        Vec3 feet = state.position;
        Quaternionf before = PlanetPose.upright(RotationUtil.getWorldRotationQuaternion(state.direction), planet, feet);
        Quaternionf after = PlanetPose.upright(RotationUtil.getWorldRotationQuaternion(direction), planet, feet);
        float yaw = state.yaw * Mth.DEG_TO_RAD;
        Vector3f forward = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw)).rotate(before.conjugate()).rotate(after);
        float turned = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));
        float delta = Mth.wrapDegrees(turned - state.yaw);
        float gap = player.getYRot() - player.yRotO;
        player.setYRot(state.yaw + delta);
        player.yRotO = player.getYRot() - (Math.abs(gap) < 45 ? gap : 0);
        player.yBodyRot += delta;
        player.yBodyRotO += delta;
        player.yHeadRot = player.getYRot();
        player.yHeadRotO = player.yRotO;
        state.slideFrom = state.slide().add(feet.subtract(player.position()));
        state.slideStart = Util.getMillis();
    }

    @SubscribeEvent
    public static void onRender(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        State state = STATES.get(GravityChangerAPI.getRotationAnimation(entity));
        Planet planet = state == null ? null : PlanetPose.planetOf(entity);
        if (planet != null) {
            // O desenho já está nos eixos de quem é desenhado
            Vector3f slide = state.slide().toVector3f().rotate(PlanetPose.rotation(entity, planet, feet(entity, state)));
            event.getPoseStack().translate(slide.x, slide.y, slide.z);
        }
    }

    public static boolean isTilted(Object animation) {
        State state = STATES.get(animation);
        LivingEntity entity = state == null ? null : state.entity.get();
        return entity != null && PlanetPose.planetOf(entity) != null;
    }

    public static Vec3 slide(Object animation) {
        return isTilted(animation) ? STATES.get(animation).slide() : Vec3.ZERO;
    }

    @Nullable
    public static Quaternionf tilt(Object animation, Quaternionf rotation) {
        if (!isTilted(animation)) {
            return null;
        }
        State state = STATES.get(animation);
        LivingEntity entity = state.entity.get();
        return PlanetPose.upright(rotation, PlanetPose.planetOf(entity), feet(entity, state));
    }

    private static Vec3 feet(LivingEntity entity, State state) {
        return entity.getPosition(Minecraft.getInstance().getFrameTime()).add(state.slide());
    }
}
