package br.modminecraft.client.screen;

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

    private void step(int direction) {
        onStep.accept(direction);
        setMessage(label.get());
    }
}
