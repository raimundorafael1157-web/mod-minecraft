package br.modminecraft.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Botão de valor: esquerda/direita diminui ou aumenta; clicar ou confirmar avança. */
final class StepButton extends Button {
    private final Supplier<Component> label;
    private final IntConsumer onStep;

    StepButton(int x, int y, int width, Supplier<Component> label, IntConsumer onStep) {
        super(x, y, width, 20, label.get(), b -> { }, DEFAULT_NARRATION);
        this.label = label;
        this.onStep = onStep;
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        step(mouseX < getX() + width / 2.0 ? -1 : 1);
    }

    @Override
    public void onPress() {
        step(1);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            step(key == GLFW.GLFW_KEY_LEFT ? -1 : 1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        if (isHoveredOrFocused()) {
            var font = Minecraft.getInstance().font;
            graphics.drawString(font, "<", getX() + 4, getY() + 6, 0xFFC83C);
            graphics.drawString(font, ">", getX() + width - 9, getY() + 6, 0xFFC83C);
        }
    }

    private void step(int direction) {
        onStep.accept(direction);
        refresh();
    }

    void refresh() {
        setMessage(label.get());
    }
}
