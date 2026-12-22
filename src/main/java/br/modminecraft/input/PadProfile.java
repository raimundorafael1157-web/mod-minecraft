package br.modminecraft.input;

import java.util.Locale;

/** Família do controle, usada para escolher os ícones exibidos. */
public enum PadProfile {
    AUTO, PLAYSTATION, XBOX;

    /** @param guid identificador do GLFW/SDL; os caracteres 8 a 11 são o fabricante (4c05 = Sony) */
    public static PadProfile detect(String name, String guid) {
        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
        boolean sony = guid != null && guid.length() >= 12 && guid.startsWith("4c05", 8);
        boolean named = lower.contains("ps3") || lower.contains("ps4") || lower.contains("ps5")
                || lower.contains("playstation") || lower.contains("dualshock") || lower.contains("dualsense");
        return sony || named ? PLAYSTATION : XBOX;
    }
}
