package br.modminecraft.client.input;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.ClientConfig;
import br.modminecraft.client.appearance.ClientAura;
import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.client.duel.DuelCamera;
import br.modminecraft.client.duel.DuelClientEvents;
import br.modminecraft.client.screen.TrainingMenuScreen;
import br.modminecraft.client.screen.rpg.ScrollScreen;
import br.modminecraft.client.screen.rpg.ShortcutScreen;
import br.modminecraft.input.ActionHub;
import br.modminecraft.input.CombatAction;
import br.modminecraft.input.StickMath;
import br.modminecraft.network.ChargePacket;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.network.TransformPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Liga o {@link ClientInput} ao ciclo do jogo: câmera por quadro, movimento e ações por tick. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class InputEvents {
    private static final float MAX_FRAME_SECONDS = 0.1F;
    private static final float SNEAK_FACTOR = 0.3F;
    /** Quanto resta do passo de quem carrega Ki. */
    private static final float CHARGE_FACTOR = 0.25F;
    /** LivingEntity#turn multiplica o valor recebido por 0,15. */
    private static final double TURN_SCALE = 0.15;
    private static long lastFrame;

    private InputEvents() {}

    @SubscribeEvent
    public static void onFrame(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        long now = Util.getNanos();
        float seconds = Math.min(MAX_FRAME_SECONDS, (now - lastFrame) / 1.0e9F);
        lastFrame = now;
        ClientInput input = ClientInput.get();
        input.pollFrame();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null && !mc.isPaused() && ClientDuel.lockedTarget() == null) {
            StickMath.Axis2 look = StickMath.lookDelta(input.lookStick(), ClientConfig.sensitivityPercent() / 100F, seconds);
            if (!look.isZero()) {
                mc.player.turn(look.x() / TURN_SCALE, look.y() / TURN_SCALE);
            }
        }
        DuelCamera.updateFrame(seconds, event.renderTickTime);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        ClientInput input = ClientInput.get();
        input.tick();
        // Leitura extra no início do tick: sem ela, a ação esperaria mais um quadro inteiro.
        input.pollFrame();
        Minecraft mc = Minecraft.getInstance();
        for (ActionHub.Edge edge : input.drainEdges()) {
            DuelClientEvents.sendEdge(edge);
            if (edge.action() == CombatAction.CHARGE_KI && mc.player != null) {
                ModNetwork.sendToServer(new ChargePacket(edge.pressed()));
            }
            if (mc.player == null || mc.screen != null || !edge.pressed()) {
                continue;
            }
            if (edge.action() == CombatAction.MENU) {
                mc.setScreen(new TrainingMenuScreen());
            } else if (edge.action() == CombatAction.SCROLL) {
                mc.setScreen(new ScrollScreen());
            } else if (edge.action() == CombatAction.SHORTCUTS) {
                mc.setScreen(new ShortcutScreen());
            } else if (edge.action() == CombatAction.TRANSFORM) {
                ModNetwork.sendToServer(new TransformPacket(input.isDown(CombatAction.DESCEND)));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMovement(MovementInputUpdateEvent event) {
        ClientInput clientInput = ClientInput.get();
        if (Minecraft.getInstance().screen != null) {
            return;
        }
        Input input = event.getInput();
        input.jumping |= clientInput.isPadDown(CombatAction.ASCEND);
        input.shiftKeyDown |= clientInput.isPadDown(CombatAction.DESCEND);
        StickMath.Axis2 stick = clientInput.moveStick();
        if (!stick.isZero()) {
            boolean slow = event.getEntity() instanceof LocalPlayer player && player.isMovingSlowly();
            float factor = slow ? SNEAK_FACTOR : 1.0F;
            input.leftImpulse = -stick.x() * factor;
            input.forwardImpulse = -stick.y() * factor;
            input.up = stick.y() < 0;
            input.down = stick.y() > 0;
            input.left = stick.x() < 0;
            input.right = stick.x() > 0;
        }
        if (ClientAura.isCharging(event.getEntity().getUUID())) {
            input.leftImpulse *= CHARGE_FACTOR;
            input.forwardImpulse *= CHARGE_FACTOR;
            input.jumping = false;
            event.getEntity().setSprinting(false);
        }
    }

    /** Carregando Ki não se ataca nem se quebra bloco. */
    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.isAttack() && mc.player != null && ClientAura.isCharging(mc.player.getUUID())) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        ClientInput.get().markKeyboardUsed();
        if (event.getAction() == GLFW.GLFW_PRESS) {
            ClientInput.get().keyPressed(key -> key.matches(event.getKey(), event.getScanCode()));
        }
    }

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Pre event) {
        ClientInput.get().markKeyboardUsed();
    }

    @SubscribeEvent
    public static void onMouseHandled(InputEvent.MouseButton.Post event) {
        if (event.getAction() == GLFW.GLFW_PRESS) {
            ClientInput.get().keyPressed(key -> key.matchesMouse(event.getButton()));
        }
    }
}
