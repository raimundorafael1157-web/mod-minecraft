package br.modminecraft.client.screen.rpg;

import br.modminecraft.ModMinecraft;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Peças do Pergaminho dos Mestres: painéis em nove fatias, ícones tingidos e textos sem sombra. */
final class ScrollArt {
    static final int INK = 0xFF342533;
    static final int BROWN = 0xFF704839;
    static final int RED = 0xFFAA3125;
    static final int TEAL = 0xFF1B655B;
    static final int CREAM = 0xFFFFF5DA;
    static final int GOLD = 0xFFEFB951;
    static final int DARK = 0xFF2B2130;
    static final int TAB = 0xFFEDCA90;
    static final int TRACK = 0xFFDFBB86;
    static final int RULE = 0xFFCC965C;
    private static final int ICON = 16;

    /** Texturas de moldura: tamanho do arquivo e borda que não estica. */
    enum Frame {
        PERGAMINHO(32, 32, 10), PAINEL(32, 20, 8), LINHA(32, 20, 4), BOTAO_NORMAL(32, 20, 8),
        BOTAO_FOCO(32, 20, 8), BOTAO_PRESSIONADO(32, 20, 8), BOTAO_BLOQUEADO(32, 20, 8);

        private final ResourceLocation texture = ScrollArt.texture(name().toLowerCase(java.util.Locale.ROOT));
        private final int width;
        private final int height;
        private final int border;

        Frame(int width, int height, int border) {
            this.width = width;
            this.height = height;
            this.border = border;
        }
    }

    private ScrollArt() {}

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(ModMinecraft.MOD_ID, "textures/gui/pergaminho/" + name + ".png");
    }

    static void frame(GuiGraphics graphics, Frame frame, int x, int y, int width, int height) {
        RenderSystem.enableBlend();
        int b = frame.border;
        int[] fromX = {0, b, frame.width - b, frame.width};
        int[] fromY = {0, b, frame.height - b, frame.height};
        int[] toX = {0, b, width - b, width};
        int[] toY = {0, b, height - b, height};
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                graphics.blit(frame.texture, x + toX[column], y + toY[row], toX[column + 1] - toX[column], toY[row + 1] - toY[row],
                        fromX[column], fromY[row], fromX[column + 1] - fromX[column], fromY[row + 1] - fromY[row], frame.width, frame.height);
            }
        }
    }

    static void icon(GuiGraphics graphics, String name, int x, int y, int color) {
        RenderSystem.enableBlend();
        float[] before = RenderSystem.getShaderColor().clone();
        RenderSystem.setShaderColor(before[0] * (color >> 16 & 255) / 255F, before[1] * (color >> 8 & 255) / 255F,
                before[2] * (color & 255) / 255F, before[3]);
        graphics.blit(texture("icones/" + name), x, y, 0, 0, ICON, ICON, ICON, ICON);
        RenderSystem.setShaderColor(before[0], before[1], before[2], before[3]);
    }

    /** Escreve em até {@code max} pixels; o que passa vira reticências. */
    static void text(GuiGraphics graphics, Font font, Component text, int x, int y, int max, int color) {
        graphics.drawString(font, fit(font, text, max), x, y + 2, color, false);
    }

    static void centered(GuiGraphics graphics, Font font, Component text, int middle, int y, int max, int color) {
        FormattedCharSequence line = fit(font, text, max);
        graphics.drawString(font, line, middle - font.width(line) / 2, y + 2, color, false);
    }

    static void right(GuiGraphics graphics, Font font, Component text, int right, int y, int color) {
        graphics.drawString(font, text, right - font.width(text), y + 2, color, false);
    }

    private static FormattedCharSequence fit(Font font, Component text, int max) {
        if (font.width(text) <= max) {
            return text.getVisualOrderText();
        }
        String cut = font.plainSubstrByWidth(text.getString(), max - font.width("...")) + "...";
        return Component.literal(cut).withStyle(text.getStyle()).getVisualOrderText();
    }

    static void bar(GuiGraphics graphics, int x, int y, int width, float ratio) {
        graphics.fill(x, y, x + width, y + 3, TRACK);
        graphics.fill(x, y, x + Math.round(width * Mth.clamp(ratio, 0, 1)), y + 3, TEAL);
    }

    static void line(GuiGraphics graphics, float x0, float y0, float x1, float y1, int color) {
        int steps = Math.max(1, Math.round(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0))));
        for (int i = 0; i <= steps; i++) {
            dot(graphics, Mth.lerp(i / (float) steps, x0, x1), Mth.lerp(i / (float) steps, y0, y1), 0, color);
        }
    }

    static void dot(GuiGraphics graphics, float x, float y, int radius, int color) {
        int px = Math.round(x);
        int py = Math.round(y);
        graphics.fill(px - radius, py - radius, px + radius + 1, py + radius + 1, color);
    }
}
