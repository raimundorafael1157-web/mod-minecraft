package br.modminecraft.client.duel;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.input.ClientInput;
import br.modminecraft.client.KiHud;
import br.modminecraft.client.appearance.ClientAppearance;
import br.modminecraft.combat.CombatBalance;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.input.CombatAction;
import br.modminecraft.network.DuelStatePacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.util.List;
import java.util.Locale;

/** Retratos e barras de vida espelhadas com o relógio no centro, combo e avisos de início e fim. */
public final class DuelHud {
    private static final ResourceLocation RIVAL_SKIN =
            new ResourceLocation(ModMinecraft.MOD_ID, "textures/entity/training_rival.png");
    private static final int MARGIN = 6;
    private static final int TOP = 6;
    private static final int PORTRAIT = 24;
    private static final int BAR_TOP = TOP + 3;
    private static final int BAR_HEIGHT = 9;
    /** Inclinação das pontas da barra: um pixel a cada tantas linhas. */
    private static final int SLANT = 2;
    private static final int NAME_TOP = BAR_TOP + BAR_HEIGHT + 5;
    /** A barra de Ki entra entre a vida e o nome, que desce. */
    private static final int KI_TOP = BAR_TOP + BAR_HEIGHT + 4;
    private static final int KI_SHIFT = KiHud.HEIGHT + 2;
    private static final int CLOCK_WIDTH = 42;
    private static final int GO_TICKS = 20;
    private static final int POP_TICKS = 4;
    private static final int COMBO_LINGER_MS = 1000;
    private static final int TRAIL_DELAY_MS = 350;
    private static final float TRAIL_PER_SECOND = 30;

    private static final int FRAME = 0xD0141A22;
    private static final int EMPTY = 0xFF241A20;
    private static final int TRAIL_COLOR = 0xFFF02828;
    private static final int PLAYER_COLOR = 0xFF4FA8FF;
    private static final int RIVAL_COLOR = 0xFFFF7A3C;
    private static final int GOLD = 0xFFC83C;

    private static final Trail PLAYER_TRAIL = new Trail();
    private static final Trail RIVAL_TRAIL = new Trail();
    private static int shownCombo;
    private static long comboHitAt;
    private static long comboSeenAt;

    private DuelHud() {}

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        DuelStatePacket state = ClientDuel.state();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (state == null || player == null || mc.options.hideGui) {
            return;
        }
        Font font = gui.getFont();
        side(graphics, font, width, false, player.getDisplayName(), ClientAppearance.skinOf(player),
                state.player().health(), PLAYER_TRAIL, KiHud.isVisible());
        side(graphics, font, width, true, Component.translatable("entity.modminecraft.training_rival"), RIVAL_SKIN,
                state.rival().health(), RIVAL_TRAIL, false);
        renderClock(graphics, font, state, width / 2);
        updateCombo(state);

        // Com um menu aberto, só as barras continuam: os avisos grandes ficariam atrás dos botões.
        if (mc.screen != null) {
            return;
        }
        if (ClientDuel.lockedTarget() == null && state.phase() == DuelMatch.Phase.FIGHTING) {
            Component hint = Component.translatable("hud.modminecraft.unlocked", ClientInput.get().prompt(CombatAction.LOCK_ON));
            plate(graphics, font, List.of(hint.getVisualOrderText()), width / 2, NAME_TOP + 18 + (KiHud.isVisible() ? KI_SHIFT : 0));
        }
        renderCombo(graphics, font, height);
        renderPhase(graphics, font, state, partialTick, width, height);
    }

    // ---- Topo da tela ----

    private static void side(GuiGraphics graphics, Font font, int width, boolean mirrored, Component name, ResourceLocation skin,
                             float health, Trail trail, boolean ki) {
        boolean low = health > 0 && health <= CombatBalance.MAX_HEALTH * 0.25F;
        int accent = mirrored ? RIVAL_COLOR : PLAYER_COLOR;
        if (low && Util.getMillis() / 250 % 2 == 0) {
            accent = 0xFFFF3030;
        }
        int faceX = mirrored ? width - MARGIN - PORTRAIT : MARGIN;
        graphics.fill(faceX - 2, TOP - 2, faceX + PORTRAIT + 2, TOP + PORTRAIT + 2, FRAME);
        graphics.fill(faceX - 1, TOP - 1, faceX + PORTRAIT + 1, TOP + PORTRAIT + 1, accent);
        PlayerFaceRenderer.draw(graphics, skin, faceX, TOP, PORTRAIT);

        int outer = MARGIN + PORTRAIT + 5;
        int barWidth = (width - CLOCK_WIDTH) / 2 - 3 - outer;
        int x = mirrored ? width - outer - barWidth : outer;
        bar(graphics, x, barWidth, health, trail.update(health), low, mirrored);

        // O nome pode avançar um pouco sob o relógio: é o que deixa caber em janelas pequenas.
        FormattedCharSequence text = fit(font, name, barWidth + 14);
        graphics.drawString(font, text, mirrored ? x + barWidth - font.width(text) : x, ki ? NAME_TOP + KI_SHIFT : NAME_TOP, 0xFFFFFF);
        if (ki) {
            KiHud.bar(graphics, x, KI_TOP);
        }
    }

    /** A vida que resta fica junto do retrato; o dano esvazia do centro da tela para fora. */
    private static void bar(GuiGraphics graphics, int x, int width, float health, float trail, boolean low, boolean mirrored) {
        for (int row = -2; row < BAR_HEIGHT + 2; row++) {
            slice(graphics, x - 2, width + 4, width + 4, row, mirrored, FRAME);
        }
        int filled = filled(width, health);
        int trailing = filled(width, trail);
        int top = low ? 0xFFFFD860 : 0xFF9CF884;
        int bottom = low ? 0xFFE08A18 : 0xFF168A3A;
        for (int row = 0; row < BAR_HEIGHT; row++) {
            slice(graphics, x, width, width, row, mirrored, EMPTY);
            slice(graphics, x, width, trailing, row, mirrored, TRAIL_COLOR);
            slice(graphics, x, width, filled, row, mirrored, FastColor.ARGB32.lerp(row / (BAR_HEIGHT - 1F), top, bottom));
        }
    }

    /** Uma linha da barra, deslocada conforme a altura para inclinar as pontas. */
    private static void slice(GuiGraphics graphics, int x, int width, int filled, int row, boolean mirrored, int color) {
        int shift = Math.floorDiv(row - BAR_HEIGHT / 2, SLANT);
        int from = mirrored ? x + width - filled + shift : x - shift;
        graphics.fill(from, BAR_TOP + row, from + filled, BAR_TOP + row + 1, color);
    }

    private static int filled(int width, float value) {
        return value <= 0 ? 0 : Mth.clamp(Math.round(width * value / CombatBalance.MAX_HEALTH), 1, width);
    }

    private static void renderClock(GuiGraphics graphics, Font font, DuelStatePacket state, int middle) {
        int half = CLOCK_WIDTH / 2 - 4;
        graphics.fill(middle - half, TOP - 2, middle + half, TOP + 15, FRAME);
        graphics.fill(middle - half, TOP + 15, middle + half, TOP + 16, 0xFF000000 | GOLD);
        graphics.drawCenteredString(font, clock(state.fightTicks()), middle, TOP + 3, 0xFFFFFF);
    }

    // ---- Combo ----

    private static void updateCombo(DuelStatePacket state) {
        long now = Util.getMillis();
        if (state.phase() == DuelMatch.Phase.COUNTDOWN) {
            shownCombo = 0;
        } else if (state.combo() >= 2) {
            if (state.combo() != shownCombo) {
                comboHitAt = now;
            }
            shownCombo = state.combo();
            comboSeenAt = now;
        }
    }

    /** O total do combo continua na tela por um instante depois que ele termina. */
    private static void renderCombo(GuiGraphics graphics, Font font, int height) {
        long now = Util.getMillis();
        if (shownCombo < 2 || now - comboSeenAt > COMBO_LINGER_MS) {
            return;
        }
        float pop = Math.max(0, 1 - (now - comboHitAt) / 150F);
        int y = Math.max(NAME_TOP + 40, height / 3);
        Component label = Component.translatable("hud.modminecraft.combo_label");
        Component count = Component.literal(String.valueOf(shownCombo));
        big(graphics, font, count, MARGIN + 6, y, 3 + pop, GOLD, false);
        graphics.drawString(font, label, MARGIN + 12 + font.width(count) * 3, y + 3, 0xFFFFFF);
    }

    // ---- Avisos no centro ----

    private static void renderPhase(GuiGraphics graphics, Font font, DuelStatePacket state, float partialTick, int width, int height) {
        int middle = height * 3 / 10;
        // Antes do primeiro tick a contagem ainda espera a arena carregar: sem animação.
        float time = state.phaseTicks() == 0 ? 0 : state.phaseTicks() + partialTick;
        switch (state.phase()) {
            case COUNTDOWN -> {
                int seconds = Math.max(1, Mth.ceil((CombatBalance.COUNTDOWN_TICKS - state.phaseTicks()) / 20F));
                big(graphics, font, Component.literal(String.valueOf(seconds)), width / 2, middle, 5 + pop(time % 20), 0xFFFFFF, true);
                renderControls(graphics, font, width, height);
            }
            case FIGHTING -> {
                if (state.phaseTicks() < GO_TICKS) {
                    big(graphics, font, Component.translatable("hud.modminecraft.fight"), width / 2, middle, 4 + pop(time), GOLD, true);
                }
            }
            case KNOCKOUT -> {
                graphics.fill(0, middle - 34, width, middle + 34, 0x90000000);
                graphics.fill(0, middle - 35, width, middle - 34, 0xFFFF5A3C);
                graphics.fill(0, middle + 34, width, middle + 35, 0xFFFF5A3C);
                big(graphics, font, Component.translatable("hud.modminecraft.ko"), width / 2, middle, 7 + 3 * pop(time), 0xFF5A3C, true);
            }
            case RESULTS -> { }
        }
    }

    /** Impulso de 1 a 0 no começo de cada aviso. */
    private static float pop(float ticks) {
        return Math.max(0, 1 - ticks / POP_TICKS);
    }

    private static void renderControls(GuiGraphics graphics, Font font, int width, int height) {
        ClientInput input = ClientInput.get();
        CombatAction[] shown = {CombatAction.ATTACK, CombatAction.GUARD, CombatAction.DODGE, CombatAction.LOCK_ON, CombatAction.MENU};
        var line = Component.empty();
        for (CombatAction action : shown) {
            if (action != shown[0]) {
                line.append("   ");
            }
            // Espaço rígido: a quebra de linha não separa o botão do nome da ação.
            line.append(input.prompt(action)).append("\u00A0")
                    .append(Component.translatable(action.translationKey()).getString().replace(' ', '\u00A0'));
        }
        List<FormattedCharSequence> lines = font.split(line, width - 24);
        plate(graphics, font, lines, width / 2, height - 14 - lines.size() * 11);
    }

    // ---- Utilidades ----

    /** Linhas centralizadas sobre um fundo escuro. */
    private static void plate(GuiGraphics graphics, Font font, List<FormattedCharSequence> lines, int x, int y) {
        int half = lines.stream().mapToInt(font::width).max().orElse(0) / 2 + 6;
        graphics.fill(x - half, y - 4, x + half, y + lines.size() * 11 + 1, 0x90000000);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawCenteredString(font, lines.get(i), x, y + i * 11, 0xFFFFFF);
        }
    }

    /** Corta com reticências o texto que não cabe na largura. */
    private static FormattedCharSequence fit(Font font, Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text.getVisualOrderText();
        }
        FormattedText cut = font.substrByWidth(text, maxWidth - font.width("..."));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("...")));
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
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** Rastro vermelho do dano recente: espera um instante e desce no mesmo ritmo com qualquer taxa de quadros. */
    private static final class Trail {
        private float shown = CombatBalance.MAX_HEALTH;
        private float lastHealth = CombatBalance.MAX_HEALTH;
        private long lastHit;
        private long lastFrame;

        float update(float health) {
            long now = Util.getMillis();
            float seconds = Math.min(0.1F, (now - lastFrame) / 1000F);
            lastFrame = now;
            if (health < lastHealth) {
                lastHit = now;
            }
            lastHealth = health;
            if (now - lastHit > TRAIL_DELAY_MS) {
                shown -= TRAIL_PER_SECOND * seconds;
            }
            shown = Math.max(shown, health);
            return shown;
        }
    }
}
