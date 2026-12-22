package br.modminecraft.client.input;

import br.modminecraft.input.PadButton;
import br.modminecraft.input.PadProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Ícones textuais dos botões, com as cores e símbolos de cada família de controle. */
public final class ButtonGlyphs {
    private ButtonGlyphs() {}

    public static MutableComponent of(PadButton button, PadProfile profile) {
        boolean ps = profile == PadProfile.PLAYSTATION;
        return switch (button) {
            case A -> ps ? glyph("✕", 0x8FB4FF) : glyph("A", 0x6CC644);
            case B -> ps ? glyph("○", 0xFF7A7A) : glyph("B", 0xFF5555);
            case X -> ps ? glyph("□", 0xF29AD8) : glyph("X", 0x55A0FF);
            case Y -> ps ? glyph("△", 0x5FE0B0) : glyph("Y", 0xFFD84A);
            case LB -> glyph(ps ? "L1" : "LB", 0xFFFFFF);
            case RB -> glyph(ps ? "R1" : "RB", 0xFFFFFF);
            case LT -> glyph(ps ? "L2" : "LT", 0xFFFFFF);
            case RT -> glyph(ps ? "R2" : "RT", 0xFFFFFF);
            case LS -> glyph(ps ? "L3" : "LS", 0xFFFFFF);
            case RS -> glyph(ps ? "R3" : "RS", 0xFFFFFF);
            case BACK -> glyph(ps ? "Share" : "View", 0xFFFFFF);
            case START -> glyph(ps ? "Options" : "Menu", 0xFFFFFF);
            case GUIDE -> glyph(ps ? "PS" : "Xbox", 0xFFFFFF);
            case DPAD_UP -> glyph("↑", 0xFFFFFF);
            case DPAD_DOWN -> glyph("↓", 0xFFFFFF);
            case DPAD_LEFT -> glyph("←", 0xFFFFFF);
            case DPAD_RIGHT -> glyph("→", 0xFFFFFF);
        };
    }

    private static MutableComponent glyph(String text, int color) {
        return Component.literal(text).withStyle(style -> style.withColor(color));
    }
}
