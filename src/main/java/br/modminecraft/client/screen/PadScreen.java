package br.modminecraft.client.screen;

import br.modminecraft.client.input.ButtonGlyphs;
import br.modminecraft.client.input.ClientInput;
import br.modminecraft.input.PadButton;
import br.modminecraft.input.StickMath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.lwjgl.glfw.GLFW;

/** Tela do mod navegável por controle: converte botões em navegação de teclado do próprio Minecraft. */
public abstract class PadScreen extends Screen {
    private static final float STICK_THRESHOLD = 0.6F;
    private static final long REPEAT_DELAY_MS = 220;
    private long nextStickMove;

    protected PadScreen(Component title) {
        super(title);
    }

    public void padPressed(PadButton button) {
        switch (button) {
            case DPAD_UP -> key(GLFW.GLFW_KEY_UP);
            case DPAD_DOWN -> key(GLFW.GLFW_KEY_DOWN);
            case DPAD_LEFT -> key(GLFW.GLFW_KEY_LEFT);
            case DPAD_RIGHT -> key(GLFW.GLFW_KEY_RIGHT);
            case A -> key(GLFW.GLFW_KEY_ENTER);
            case B, START -> padBack();
            default -> { }
        }
    }

    public void padStick(StickMath.Axis2 stick) {
        if (stick.length() < STICK_THRESHOLD) {
            nextStickMove = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextStickMove) {
            return;
        }
        nextStickMove = now + REPEAT_DELAY_MS;
        if (Math.abs(stick.x()) > Math.abs(stick.y())) {
            padPressed(stick.x() > 0 ? PadButton.DPAD_RIGHT : PadButton.DPAD_LEFT);
        } else {
            padPressed(stick.y() > 0 ? PadButton.DPAD_DOWN : PadButton.DPAD_UP);
        }
    }

    protected void padBack() {
        if (shouldCloseOnEsc()) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Fundo comum das telas do mod, com um filete colorido no topo. */
    protected static void panel(GuiGraphics graphics, int left, int top, int right, int bottom, int accent) {
        graphics.fill(left, top, right, bottom, 0xD0141A22);
        graphics.fill(left, top, right, top + 2, 0xFF000000 | accent);
    }

    /** @param canGoBack se o botão de voltar faz algo nesta tela */
    protected void renderPadHints(GuiGraphics graphics, boolean canGoBack) {
        if (!ClientInput.get().isGamepadActive()) {
            return;
        }
        var profile = ClientInput.get().profile();
        MutableComponent hint = Component.empty()
                .append(ButtonGlyphs.of(PadButton.A, profile)).append(" ")
                .append(Component.translatable("gui.modminecraft.hint.select"));
        if (canGoBack) {
            hint.append("   ").append(ButtonGlyphs.of(PadButton.B, profile)).append(" ")
                    .append(Component.translatable("gui.modminecraft.hint.back"));
        }
        graphics.drawCenteredString(font, hint, width / 2, height - 12, 0xFFFFFF);
    }

    private void key(int code) {
        keyPressed(code, 0, 0);
    }
}
