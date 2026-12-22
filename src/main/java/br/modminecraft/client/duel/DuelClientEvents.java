package br.modminecraft.client.duel;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.input.ClientInput;
import br.modminecraft.combat.BodySpacing;
import br.modminecraft.input.ActionHub;
import br.modminecraft.input.CombatAction;
import br.modminecraft.input.StickMath;
import br.modminecraft.network.ActionPacket;
import br.modminecraft.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Durante o duelo: envia as ações, limita o movimento conforme o estado e desliga os controles vanilla. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class DuelClientEvents {
    private static final float SPRINT_THRESHOLD = 0.8F;
    private static final Set<ResourceLocation> HIDDEN_OVERLAYS = Stream.of(VanillaGuiOverlay.HOTBAR, VanillaGuiOverlay.PLAYER_HEALTH,
            VanillaGuiOverlay.FOOD_LEVEL, VanillaGuiOverlay.ARMOR_LEVEL, VanillaGuiOverlay.AIR_LEVEL, VanillaGuiOverlay.EXPERIENCE_BAR,
            VanillaGuiOverlay.JUMP_BAR, VanillaGuiOverlay.MOUNT_HEALTH, VanillaGuiOverlay.ITEM_NAME, VanillaGuiOverlay.CROSSHAIR,
            VanillaGuiOverlay.POTION_ICONS, VanillaGuiOverlay.BOSS_EVENT_PROGRESS)
            .map(VanillaGuiOverlay::id).collect(Collectors.toUnmodifiableSet());

    private DuelClientEvents() {}

    public static void sendEdge(ActionHub.Edge edge) {
        if (!ClientDuel.isActive() || edge.action().isReserved()) {
            return;
        }
        if (edge.action() == CombatAction.LOCK_ON) {
            if (edge.pressed()) {
                ClientDuel.toggleLock();
            }
            return;
        }
        if (edge.action() == CombatAction.ATTACK || edge.action() == CombatAction.GUARD || edge.action() == CombatAction.DODGE) {
            // Direção lida agora: a do último tick perderia o analógico ou a tecla apertados junto com a esquiva.
            StickMath.Axis2 move = ClientInput.get().moveDirection();
            ModNetwork.sendToServer(new ActionPacket(edge.action(), edge.pressed(), edge.cancelled(), -move.x(), -move.y()));
        }
    }

    /** Roda depois de teclado e controle já terem preenchido a entrada. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onMovement(MovementInputUpdateEvent event) {
        if (!ClientDuel.isActive()) {
            return;
        }
        Input input = event.getInput();
        float forward = input.forwardImpulse;
        float factor = ClientDuel.moveFactor();
        input.leftImpulse *= factor;
        input.forwardImpulse *= factor;
        input.jumping &= ClientDuel.canJump();
        input.shiftKeyDown = false;
        if (event.getEntity() instanceof LocalPlayer player) {
            player.setSprinting(factor >= 1 && forward > SPRINT_THRESHOLD);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.START && event.player == Minecraft.getInstance().player && ClientDuel.isActive()) {
            Vec3 scripted = ClientDuel.nextMotion();
            Vec3 velocity = scripted != null ? scripted : event.player.getDeltaMovement();
            Entity rival = ClientDuel.solidRival();
            if (rival != null) {
                velocity = BodySpacing.adjust(event.player.position(), rival.position(), velocity, scripted != null);
            }
            event.player.setDeltaMovement(velocity);
        }
    }

    @SubscribeEvent
    public static void onVanillaClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (ClientDuel.isActive()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START && ClientDuel.isActive()) {
            var options = Minecraft.getInstance().options;
            while (options.keyDrop.consumeClick() || options.keySwapOffhand.consumeClick() || options.keyInventory.consumeClick()) {
                // Descarta: esses comandos não existem durante o duelo.
            }
        }
    }

    @SubscribeEvent
    public static void onScreen(ScreenEvent.Opening event) {
        if (ClientDuel.isActive() && event.getNewScreen() instanceof AbstractContainerScreen<?>) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (ClientDuel.isActive() && HIDDEN_OVERLAYS.contains(event.getOverlay().id())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientDuel.reset();
    }
}
