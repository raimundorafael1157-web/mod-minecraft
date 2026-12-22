package br.modminecraft.client.screen;

import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.client.duel.DuelHud;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.network.DuelRequestPacket;
import br.modminecraft.network.DuelStatePacket;
import br.modminecraft.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Resultado do duelo com revanche ou saída. Fecha quando o servidor confirma a escolha. */
public final class ResultScreen extends PadScreen {
    private static final int BUTTON_WIDTH = 120;
    /** Meio segundo sem aceitar escolha: quem ainda martelava botões na luta não pula o resultado. */
    private static final int INPUT_DELAY_TICKS = 10;
    private int openTicks;

    public ResultScreen() {
        super(Component.translatable("gui.modminecraft.result.title"));
    }

    @Override
    protected void init() {
        int y = height / 2 + 44;
        Button rematch = addRenderableWidget(Button.builder(Component.translatable("gui.modminecraft.result.rematch"),
                b -> ask(DuelRequestPacket.Request.REMATCH)).bounds(width / 2 - BUTTON_WIDTH - 4, y, BUTTON_WIDTH, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.modminecraft.result.leave"),
                b -> ask(DuelRequestPacket.Request.LEAVE)).bounds(width / 2 + 4, y, BUTTON_WIDTH, 20).build());
        setInitialFocus(rematch);
    }

    @Override
    public void tick() {
        openTicks++;
    }

    private void ask(DuelRequestPacket.Request request) {
        if (openTicks < INPUT_DELAY_TICKS) {
            return;
        }
        ModNetwork.sendToServer(new DuelRequestPacket(request));
    }

    /** Voltar no controle não faz nada aqui, para ninguém sair por engano ao martelar botões. */
    @Override
    protected void padBack() {}

    @Override
    public void onClose() {
        ask(DuelRequestPacket.Request.LEAVE);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        DuelStatePacket state = ClientDuel.state();
        if (state == null || state.outcome() == null) {
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }
        int middle = width / 2;
        int top = height / 2 - 62;
        panel(graphics, middle - BUTTON_WIDTH - 16, top - 20, middle + BUTTON_WIDTH + 16, height / 2 + 74, color(state.outcome()));
        graphics.pose().pushPose();
        graphics.pose().translate(middle, top, 0);
        graphics.pose().scale(3, 3, 1);
        graphics.drawCenteredString(font, Component.translatable("gui.modminecraft.result."
                + state.outcome().name().toLowerCase(Locale.ROOT)), 0, 0, color(state.outcome()));
        graphics.pose().popPose();
        line(graphics, top + 40, "gui.modminecraft.result.time", DuelHud.clock(state.fightTicks()));
        line(graphics, top + 56, "gui.modminecraft.result.combo", String.valueOf(state.maxCombo()));
        line(graphics, top + 72, "gui.modminecraft.result.damage", String.format(Locale.ROOT, "%.0f", state.damage()));
        super.render(graphics, mouseX, mouseY, partialTick);
        renderPadHints(graphics, false);
    }

    private static int color(DuelMatch.Outcome outcome) {
        return switch (outcome) {
            case VICTORY -> 0xFFC83C;
            case DEFEAT -> 0xFF5A3C;
            case DRAW -> 0xC0C0C0;
        };
    }

    private void line(GuiGraphics graphics, int y, String key, String value) {
        graphics.drawString(font, Component.translatable(key), width / 2 - 90, y, 0xC0C0C0);
        graphics.drawString(font, value, width / 2 + 90 - font.width(value), y, 0xFFFFFF);
    }
}
