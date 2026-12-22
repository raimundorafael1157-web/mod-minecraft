package br.modminecraft.client.input;

import br.modminecraft.input.CombatAction;
import br.modminecraft.input.StickMath;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

/** Teclas do mod. Ataque, defesa, subir e descer reaproveitam as teclas vanilla correspondentes. */
public final class ModKeys {
    private static final String CATEGORY = "key.categories.modminecraft";
    public static final KeyMapping DODGE = key("dodge", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyMapping LOCK_ON = key("lock_on", GLFW.GLFW_KEY_R);
    public static final KeyMapping TRANSFORM = key("transform", GLFW.GLFW_KEY_G);
    public static final KeyMapping CHARGE_KI = key("charge_ki", GLFW.GLFW_KEY_C);
    public static final KeyMapping MENU = key("menu", GLFW.GLFW_KEY_K);
    public static final KeyMapping SCROLL = key("scroll", GLFW.GLFW_KEY_J);
    public static final KeyMapping SHORTCUTS = key("shortcuts", GLFW.GLFW_KEY_V);

    private ModKeys() {}

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.modminecraft." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(DODGE);
        event.register(LOCK_ON);
        event.register(TRANSFORM);
        event.register(CHARGE_KI);
        event.register(MENU);
        event.register(SCROLL);
        event.register(SHORTCUTS);
    }

    static EnumSet<CombatAction> currentlyDown() {
        EnumSet<CombatAction> down = EnumSet.noneOf(CombatAction.class);
        for (CombatAction action : CombatAction.values()) {
            KeyMapping key = keyFor(action);
            if (key != null && key.isDown()) {
                down.add(action);
            }
        }
        return down;
    }

    /** Ações da tecla que acabou de ser apertada e que o jogo aceitou (sem tela aberta nem atalho de F3). */
    static Set<CombatAction> pressedBy(Predicate<KeyMapping> trigger) {
        EnumSet<CombatAction> pressed = currentlyDown();
        pressed.removeIf(action -> !trigger.test(keyFor(action)));
        return pressed;
    }

    /** Direção pedida pelas teclas de movimento, no mesmo formato do analógico (Y negativo para a frente). */
    static StickMath.Axis2 moveDirection() {
        var options = Minecraft.getInstance().options;
        return new StickMath.Axis2(axis(options.keyRight, options.keyLeft), axis(options.keyDown, options.keyUp));
    }

    private static float axis(KeyMapping positive, KeyMapping negative) {
        return (positive.isDown() ? 1 : 0) - (negative.isDown() ? 1 : 0);
    }

    static Component label(CombatAction action) {
        KeyMapping key = keyFor(action);
        return key == null ? Component.empty() : key.getTranslatedKeyMessage();
    }

    private static KeyMapping keyFor(CombatAction action) {
        var options = Minecraft.getInstance().options;
        return switch (action) {
            case ATTACK -> options.keyAttack;
            case GUARD -> options.keyUse;
            case ASCEND -> options.keyJump;
            case DESCEND -> options.keyShift;
            case DODGE -> DODGE;
            case LOCK_ON -> LOCK_ON;
            case TRANSFORM -> TRANSFORM;
            case CHARGE_KI -> CHARGE_KI;
            case MENU -> MENU;
            case SCROLL -> SCROLL;
            case SHORTCUTS -> SHORTCUTS;
            default -> null;
        };
    }
}
