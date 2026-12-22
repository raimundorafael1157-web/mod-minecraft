package br.modminecraft.client.input;

import br.modminecraft.input.CombatAction;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

import java.util.EnumSet;
import java.util.Set;

/** Teclas do mod. Ataque, defesa, subir e descer reaproveitam as teclas vanilla correspondentes. */
public final class ModKeys {
    private static final String CATEGORY = "key.categories.modminecraft";
    public static final KeyMapping DODGE = key("dodge", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyMapping LOCK_ON = key("lock_on", GLFW.GLFW_KEY_R);
    public static final KeyMapping MENU = key("menu", GLFW.GLFW_KEY_K);

    private ModKeys() {}

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.modminecraft." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(DODGE);
        event.register(LOCK_ON);
        event.register(MENU);
    }

    static Set<CombatAction> currentlyDown() {
        EnumSet<CombatAction> down = EnumSet.noneOf(CombatAction.class);
        for (CombatAction action : CombatAction.values()) {
            KeyMapping key = keyFor(action);
            if (key != null && key.isDown()) {
                down.add(action);
            }
        }
        return down;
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
            case MENU -> MENU;
            default -> null;
        };
    }
}
