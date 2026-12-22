package br.modminecraft.client.input;

import br.modminecraft.client.ClientConfig;
import br.modminecraft.client.screen.PadScreen;
import br.modminecraft.input.ActionHub;
import br.modminecraft.input.CombatAction;
import br.modminecraft.input.PadBindings;
import br.modminecraft.input.PadButton;
import br.modminecraft.input.PadProfile;
import br.modminecraft.input.PadState;
import br.modminecraft.input.StickMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Ponto central da entrada no cliente: lê os dispositivos a cada quadro e alimenta o {@link ActionHub}. */
public final class ClientInput {
    private static final int SCAN_INTERVAL_TICKS = 20;
    private static final ClientInput INSTANCE = new ClientInput();

    private final ActionHub hub = new ActionHub();
    private final PadBindings bindings = new PadBindings();
    private final GamepadSource source;
    private GamepadSource.Device device;
    private PadState pad = PadState.EMPTY;
    private Set<PadButton> previousButtons = EnumSet.noneOf(PadButton.class);
    private boolean bindingsLoaded;
    private boolean gamepadActive;
    private boolean wasInGame;
    private int scanTimer;

    private ClientInput() {
        String simulated = System.getProperty(SimulatedGamepadSource.PROPERTY);
        source = simulated == null ? new GlfwGamepadSource() : new SimulatedGamepadSource(Path.of(simulated));
    }

    public static ClientInput get() {
        return INSTANCE;
    }

    public PadBindings bindings() {
        return bindings;
    }

    public boolean isDown(CombatAction action) {
        return hub.isDown(action);
    }

    public List<ActionHub.Edge> drainEdges() {
        return hub.drain();
    }

    /** Verdadeiro se o último dispositivo usado foi o controle. */
    public boolean isGamepadActive() {
        return device != null && gamepadActive;
    }

    public void markKeyboardUsed() {
        gamepadActive = false;
    }

    public Component deviceName() {
        return device == null ? Component.translatable("gui.modminecraft.no_gamepad") : Component.literal(device.name());
    }

    public PadProfile profile() {
        PadProfile configured = ClientConfig.profile();
        if (configured != PadProfile.AUTO) {
            return configured;
        }
        return device == null ? PadProfile.XBOX : device.profile();
    }

    /** Botão ou tecla da ação, conforme o dispositivo em uso. */
    public Component prompt(CombatAction action) {
        return isGamepadActive() ? ButtonGlyphs.of(bindings.get(action), profile()) : ModKeys.label(action);
    }

    public StickMath.Axis2 moveStick() {
        return StickMath.applyDeadZone(pad.leftX(), pad.leftY(), ClientConfig.deadZonePercent() / 100F);
    }

    public StickMath.Axis2 lookStick() {
        return StickMath.applyDeadZone(pad.rightX(), pad.rightY(), ClientConfig.deadZonePercent() / 100F);
    }

    public void tick() {
        if (!bindingsLoaded) {
            bindingsLoaded = true;
            ClientConfig.loadBindings(bindings);
        }
        if (device == null && --scanTimer <= 0) {
            scanTimer = SCAN_INTERVAL_TICKS;
            device = source.findDevice();
            if (device != null) {
                notifyDevice("gui.modminecraft.gamepad_connected", device.name());
            }
        }
        hub.tick();
    }

    public void pollFrame() {
        Minecraft mc = Minecraft.getInstance();
        pollGamepad(mc);
        boolean inGame = mc.player != null && mc.screen == null && mc.isWindowActive();
        Set<CombatAction> padDown = bindings.resolve(pad);
        if (inGame && !wasInGame) {
            // Botões ainda apertados da tela que acabou de fechar não podem virar golpe ou esquiva.
            hub.suspend(ActionHub.Source.GAMEPAD, padDown);
            hub.suspend(ActionHub.Source.KEYBOARD, ModKeys.currentlyDown());
        } else if (inGame) {
            hub.update(ActionHub.Source.GAMEPAD, padDown);
            hub.update(ActionHub.Source.KEYBOARD, ModKeys.currentlyDown());
        } else {
            hub.disconnect(ActionHub.Source.GAMEPAD);
            hub.disconnect(ActionHub.Source.KEYBOARD);
        }
        wasInGame = inGame;
        dispatchToScreen(mc);
    }

    private void pollGamepad(Minecraft mc) {
        if (device == null) {
            return;
        }
        PadState next = source.read();
        if (next == null) {
            String name = device.name();
            device = null;
            pad = PadState.EMPTY;
            gamepadActive = false;
            hub.disconnect(ActionHub.Source.GAMEPAD);
            notifyDevice("gui.modminecraft.gamepad_disconnected", name);
            return;
        }
        pad = mc.isWindowActive() ? next : PadState.EMPTY;
        if (!pad.buttons().isEmpty() || !moveStick().isZero() || !lookStick().isZero()) {
            gamepadActive = true;
        }
    }

    private void dispatchToScreen(Minecraft mc) {
        Set<PadButton> now = pad.buttons();
        if (mc.screen instanceof PadScreen screen) {
            for (PadButton button : now) {
                if (!previousButtons.contains(button)) {
                    screen.padPressed(button);
                }
            }
            if (mc.screen == screen) {
                screen.padStick(moveStick());
            }
        }
        previousButtons = now.isEmpty() ? EnumSet.noneOf(PadButton.class) : EnumSet.copyOf(now);
    }

    private static void notifyDevice(String key, String name) {
        SystemToast.addOrUpdate(Minecraft.getInstance().getToasts(), SystemToast.SystemToastIds.PERIODIC_NOTIFICATION,
                Component.translatable(key), Component.literal(name));
    }
}
