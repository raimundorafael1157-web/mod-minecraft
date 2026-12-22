package br.modminecraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Menu do mod dentro do mundo, acessível por tecla ou controle. */
public final class TrainingMenuScreen extends PadScreen {
    private static final int BUTTON_WIDTH = 200;

    public TrainingMenuScreen() {
        super(Component.translatable("gui.modminecraft.menu.title"));
    }

    @Override
    protected void init() {
        int x = (width - BUTTON_WIDTH) / 2;
        int y = height / 2 - 24;
        Button settings = addRenderableWidget(Button.builder(Component.translatable("gui.modminecraft.menu.gamepad"),
                b -> minecraft.setScreen(new GamepadConfigScreen(this))).bounds(x, y, BUTTON_WIDTH, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.modminecraft.menu.close"),
                b -> onClose()).bounds(x, y + 24, BUTTON_WIDTH, 20).build());
        setInitialFocus(settings);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 60, 0xFFC83C);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderPadHints(graphics);
    }
}
