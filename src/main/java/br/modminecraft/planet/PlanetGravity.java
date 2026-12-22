package br.modminecraft.planet;

import br.modminecraft.client.planet.PlanetView;
import br.modminecraft.world.ModDimensions;
import com.mojang.logging.LogUtils;
import gravitychanger.api.GravityChangerAPI;
import gravitychanger.api.GravityUpdateEvent;
import gravitychanger.api.RotationParameters;
import gravitychanger.util.EntityGravityData;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;

/**
 * Liga os planetas ao Gravity Control. Só é carregada com ele instalado.
 * Jogo e servidor calculam a mesma direção a partir da posição, então nada precisa ser sincronizado.
 */
public final class PlanetGravity {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final UUID STEP = UUID.fromString("5c1f6d0e-6a0b-4a51-9a53-0f6a3c1d7e01");
    private static final UUID SPEED = UUID.fromString("5c1f6d0e-6a0b-4a51-9a53-0f6a3c1d7e02");
    /** Acima do que as placas do próprio Gravity Control usam. */
    private static final double PRIORITY = 100;
    /** Sobe um bloco andando: a superfície é uma escada. */
    private static final double STEP_ADDITION = 0.6;
    /** Onde três lados se encontram, a escada tem degraus de dois blocos. */
    private static final double CORNER_STEP_ADDITION = 1.6;
    private static final double CORNER_ALIGNMENT = 0.68;

    /** Sem a animação própria dele: a vista já é contínua ({@link PlanetView}). */
    private static final RotationParameters INSTANT = new RotationParameters(true, true, 0);

    /** No alto, trocar de lado não pode desviar a queda. */
    private static final RotationParameters KEEP_SPEED = new RotationParameters(false, true, 0);
    /** Altura em que a força passa a apontar exatamente para o centro. Andando, a escada fica abaixo disso. */
    private static final double FREE_FALL_HEIGHT = 2;
    private static final double GRAVITY = 0.08;

    static double speed = 1;
    static boolean trace;

    private PlanetGravity() {}

    static void setWeight(ServerLevel level, double gravity, double walk) {
        GravityChangerAPI.setDimensionGravityStrength(level, gravity);
        speed = walk;
    }

    @SubscribeEvent
    public static void onGravity(GravityUpdateEvent event) {
        var entity = event.getEntity();
        if (entity.level().dimension() != ModDimensions.KAIO) {
            return;
        }
        Vec3 middle = entity.getBoundingBox().getCenter();
        Direction current = ((EntityGravityData) event.getGravity()).getPrevGravityDirection();
        Planet planet = Planet.around(middle, current != Direction.DOWN);
        if (planet != null) {
            Direction pull = planet.pull(middle, current);
            event.getGravity().applyGravityDirectionEffect(pull, isFalling(entity, planet) ? KEEP_SPEED : INSTANT, PRIORITY);
            if (entity.level().isClientSide && entity instanceof LivingEntity living) {
                PlanetView.beforeChange(living);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Planet planet = player.level().dimension() == ModDimensions.KAIO ? Planet.around(player.position()) : null;
        modify(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP, step(player, planet), AttributeModifier.Operation.ADDITION);
        modify(player, Attributes.MOVEMENT_SPEED, SPEED, planet == null ? 0 : speed - 1, AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (planet != null) {
            // Longe do chão por causa da gravidade própria: a proteção contra voo do servidor não vale aqui
            player.connection.aboveGroundTickCount = 0;
        }
        if (trace && planet != null) {
            Vec3 offset = player.position().subtract(planet.center());
            LOGGER.info("[KAIO] {} {} {} {} {} {}", player.tickCount, GravityChangerAPI.getGravityDirection(player), player.onGround(),
                    offset.x, offset.y, offset.z);
        }
    }

    private static boolean isFalling(Entity entity, Planet planet) {
        return !entity.onGround() && entity.position().distanceTo(planet.center()) > planet.radius() + FREE_FALL_HEIGHT;
    }

    /** Troca a força de um dos seis lados pela que aponta para o centro. Chamado onde o movimento é decidido: no próprio jogo. */
    public static void pullToCenter(Player player) {
        Planet planet = player.level().dimension() == ModDimensions.KAIO ? Planet.around(player.position()) : null;
        if (planet == null || player.getAbilities().flying || !isFalling(player, planet)) {
            return;
        }
        Vec3 toCenter = planet.center().subtract(player.position()).normalize();
        Vec3 applied = Vec3.atLowerCornerOf(GravityChangerAPI.getGravityDirection(player).getNormal());
        double force = GRAVITY * GravityChangerAPI.getGravityStrength(player);
        GravityChangerAPI.setWorldVelocity(player, GravityChangerAPI.getWorldVelocity(player).add(toCenter.subtract(applied).scale(force)));
    }

    private static double step(ServerPlayer player, Planet planet) {
        if (planet == null) {
            return 0;
        }
        double alignment = planet.alignment(player.position(), GravityChangerAPI.getGravityDirection(player));
        return alignment < CORNER_ALIGNMENT ? CORNER_STEP_ADDITION : STEP_ADDITION;
    }

    private static void modify(LivingEntity entity, Attribute attribute, UUID id, double amount, AttributeModifier.Operation operation) {
        var instance = entity.getAttribute(attribute);
        AttributeModifier current = instance.getModifier(id);
        if (current == null ? amount == 0 : current.getAmount() == amount) {
            return;
        }
        instance.removeModifier(id);
        if (amount != 0) {
            instance.addTransientModifier(new AttributeModifier(id, "planeta", amount, operation));
        }
    }
}
