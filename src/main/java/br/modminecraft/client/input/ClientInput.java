package br.modminecraft.client.input;

import br.modminecraft.client.ClientConfig;
import br.modminecraft.client.screen.PadScreen;
import br.modminecraft.input.ActionHub;
import br.modminecraft.input.CombatAction;
import br.modminecraft.input.PadBindings;
import br.modminecraft.input.PadButton;
import br.modminecraft.input.PadProfile;
import br.modminecraft.input.PadState;
import br.modminecraft.input.PadSwitcher;
import br.modminecraft.input.StickMath;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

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
    /** Teclas apertadas desde a última leitura, para não perder toques mais curtos que um quadro. */
    private final EnumSet<CombatAction> tapped = EnumSet.noneOf(CombatAction.class);
    @Nullable
    private Screen previousScreen;
    /** Controle recém-conectado ou janela recém-focada: o que já estiver apertado não vale. */
    private boolean padResumed;
    private boolean wasFocused;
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

    /** Só o controle: teclado e mouse já chegam ao movimento pelo próprio Minecraft. */
    public boolean isPadDown(CombatAction action) {
        return hub.isDown(ActionHub.Source.GAMEPAD, action);
    }

    public boolean isDown(CombatAction action) {
        return isPadDown(action) || hub.isDown(ActionHub.Source.KEYBOARD, action);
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

    void keyPressed(Predicate<KeyMapping> trigger) {
        tapped.addAll(ModKeys.pressedBy(trigger));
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

    /** Direção pedida neste instante, pelo analógico ou, sem ele, pelas teclas. */
    public StickMath.Axis2 moveDirection() {
        StickMath.Axis2 stick = moveStick();
        return stick.isZero() ? ModKeys.moveDirection() : stick;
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
                padResumed = true;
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
        if (inGame) {
            // Botões ainda apertados da tela que acabou de fechar não podem virar golpe ou esquiva.
            if (!wasInGame || padResumed) {
                hub.suspend(ActionHub.Source.GAMEPAD, padDown);
            } else {
                hub.update(ActionHub.Source.GAMEPAD, padDown);
            }
            if (!wasInGame) {
                hub.suspend(ActionHub.Source.KEYBOARD, ModKeys.currentlyDown());
            } else {
                hub.update(ActionHub.Source.KEYBOARD, ModKeys.currentlyDown(), tapped);
            }
        } else {
            hub.disconnect(ActionHub.Source.GAMEPAD);
            hub.disconnect(ActionHub.Source.KEYBOARD);
        }
        tapped.clear();
        wasInGame = inGame;
        dispatchToScreen(mc);
        padResumed = false;
    }

    private void pollGamepad(Minecraft mc) {
        boolean focused = mc.isWindowActive();
        padResumed |= focused && !wasFocused;
        wasFocused = focused;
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
        if (focused && !PadSwitcher.isBusy(next)) {
            GamepadSource.Device other = source.switchToUsed();
            PadState otherState = other == null ? null : source.read();
            if (otherState != null) {
                device = other;
                next = otherState;
            }
        }
        pad = focused ? next : PadState.EMPTY;
        if (!pad.buttons().isEmpty() || !moveStick().isZero() || !lookStick().isZero()) {
            gamepadActive = true;
        }
    }

    private void dispatchToScreen(Minecraft mc) {
        Set<PadButton> now = pad.buttons();
        if (padResumed || mc.screen != previousScreen) {
            // O que já estava apertado antes desta tela não pode acionar nada nela.
            previousScreen = mc.screen;
        } else if (mc.screen instanceof PadScreen screen) {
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
