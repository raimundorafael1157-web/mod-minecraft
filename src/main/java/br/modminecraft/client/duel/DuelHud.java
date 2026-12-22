package br.modminecraft.client.duel;

import br.modminecraft.client.input.ClientInput;
import br.modminecraft.combat.CombatBalance;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.input.CombatAction;
import br.modminecraft.network.DuelStatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** Barras de vida espelhadas com o relógio no centro, combo e avisos de início e fim. */
public final class DuelHud {
    private static final int MARGIN = 10;
    private static final int TOP = 12;
    private static final int BAR_HEIGHT = 8;
    private static final int CLOCK_WIDTH = 44;
    private static final int GO_TICKS = 20;
    private static float shownPlayer = CombatBalance.MAX_HEALTH;
    private static float shownRival = CombatBalance.MAX_HEALTH;

    private DuelHud() {}

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        DuelStatePacket state = ClientDuel.state();
        if (state == null || Minecraft.getInstance().options.hideGui) {
            return;
        }
        Font font = gui.getFont();
        shownPlayer = trail(shownPlayer, state.player().health());
        shownRival = trail(shownRival, state.rival().health());
        int barWidth = (width - CLOCK_WIDTH) / 2 - MARGIN;
        bar(graphics, MARGIN, barWidth, state.player().health(), shownPlayer, false);
        bar(graphics, width - MARGIN - barWidth, barWidth, state.rival().health(), shownRival, true);

        graphics.fill(width / 2 - CLOCK_WIDTH / 2 + 3, TOP - 4, width / 2 + CLOCK_WIDTH / 2 - 3, TOP + BAR_HEIGHT + 4, 0xC0202428);
        graphics.drawCenteredString(font, clock(state.fightTicks()), width / 2, TOP, 0xFFFFFF);

        Component name = Minecraft.getInstance().player.getDisplayName();
        Component rivalName = Component.translatable("entity.modminecraft.training_rival");
        graphics.drawString(font, name, MARGIN, TOP + BAR_HEIGHT + 4, 0xFFFFFF);
        graphics.drawString(font, rivalName, width - MARGIN - font.width(rivalName), TOP + BAR_HEIGHT + 4, 0xFFFFFF);

        if (ClientDuel.lockedTarget() == null && state.phase() == DuelMatch.Phase.FIGHTING) {
            Component hint = Component.translatable("hud.modminecraft.unlocked", ClientInput.get().prompt(CombatAction.LOCK_ON));
            graphics.drawCenteredString(font, hint, width / 2, TOP + BAR_HEIGHT + 8, 0xC0C0C0);
        }
        if (state.combo() >= 2) {
            big(graphics, font, Component.translatable("hud.modminecraft.combo", state.combo()), MARGIN + 6, height / 3, 2, 0xFFC83C, false);
        }
        renderPhase(graphics, font, state, width, height);
    }

    private static void renderPhase(GuiGraphics graphics, Font font, DuelStatePacket state, int width, int height) {
        int middle = height / 3;
        switch (state.phase()) {
            case COUNTDOWN -> {
                int seconds = Mth.ceil((CombatBalance.COUNTDOWN_TICKS - state.phaseTicks()) / 20F);
                big(graphics, font, Component.literal(String.valueOf(seconds)), width / 2, middle, 5, 0xFFFFFF, true);
                renderControls(graphics, font, width, height);
            }
            case FIGHTING -> {
                if (state.phaseTicks() < GO_TICKS) {
                    big(graphics, font, Component.translatable("hud.modminecraft.fight"), width / 2, middle, 4, 0xFFC83C, true);
                }
            }
            case KNOCKOUT -> big(graphics, font, Component.translatable("hud.modminecraft.ko"), width / 2, middle, 7, 0xFF5A3C, true);
            case RESULTS -> { }
        }
    }

    private static void renderControls(GuiGraphics graphics, Font font, int width, int height) {
        ClientInput input = ClientInput.get();
        CombatAction[] shown = {CombatAction.ATTACK, CombatAction.GUARD, CombatAction.DODGE, CombatAction.LOCK_ON, CombatAction.MENU};
        var line = Component.empty();
        for (CombatAction action : shown) {
            if (action != shown[0]) {
                line.append("   ");
            }
            line.append(input.prompt(action)).append(" ").append(Component.translatable(action.translationKey()));
        }
        int y = height - 24;
        int half = font.width(line) / 2 + 6;
        graphics.fill(width / 2 - half, y - 5, width / 2 + half, y + 13, 0x90000000);
        graphics.drawCenteredString(font, line, width / 2, y, 0xFFFFFF);
    }

    private static float trail(float shown, float actual) {
        return shown <= actual ? actual : Math.max(actual, shown - Math.max(0.15F, (shown - actual) * 0.06F));
    }

    /** Vida cheia encosta no relógio; o dano esvazia a partir das pontas externas, como nos jogos de luta. */
    private static void bar(GuiGraphics graphics, int x, int width, float health, float trail, boolean mirrored) {
        graphics.fill(x - 2, TOP - 2, x + width + 2, TOP + BAR_HEIGHT + 2, 0xC0202428);
        graphics.fill(x, TOP, x + width, TOP + BAR_HEIGHT, 0xFF3A1A1A);
        segment(graphics, x, width, trail, mirrored, 0xFFF0F0F0, 0xFFC8C8C8);
        boolean low = health <= CombatBalance.MAX_HEALTH * 0.25F;
        segment(graphics, x, width, health, mirrored, low ? 0xFFFFB03C : 0xFF7CF070, low ? 0xFFE0501E : 0xFF1FA040);
    }

    private static void segment(GuiGraphics graphics, int x, int width, float value, boolean mirrored, int top, int bottom) {
        int filled = Math.round(width * value / CombatBalance.MAX_HEALTH);
        int from = mirrored ? x : x + width - filled;
        graphics.fillGradient(from, TOP, from + filled, TOP + BAR_HEIGHT, top, bottom);
    }

    private static void big(GuiGraphics graphics, Font font, Component text, int x, int y, float scale, int color, boolean centered) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, centered ? -font.width(text) / 2 : 0, -4, color, true);
        graphics.pose().popPose();
    }

    public static String clock(int ticks) {
        int seconds = ticks / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
