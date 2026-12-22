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
    private static final double MOUSE_THRESHOLD = 4;
    private long nextStickMove;
    private double mouseTravel;
    private double lastMouseX = Double.NaN;
    private double lastMouseY;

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

    /** Só um movimento de verdade devolve a vez ao mouse; o jogo recentraliza o cursor ao abrir a tela. */
    @Override
    public void mouseMoved(double x, double y) {
        if (!Double.isNaN(lastMouseX)) {
            mouseTravel += Math.abs(x - lastMouseX) + Math.abs(y - lastMouseY);
        }
        lastMouseX = x;
        lastMouseY = y;
        if (mouseTravel > MOUSE_THRESHOLD) {
            mouseTravel = 0;
            ClientInput.get().markKeyboardUsed();
        }
    }

    /** Com o controle em uso, o cursor parado não destaca um segundo botão. */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean pad = ClientInput.get().isGamepadActive();
        super.render(graphics, pad ? -1 : mouseX, pad ? -1 : mouseY, partialTick);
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
        int half = font.width(hint) / 2 + 6;
        graphics.fill(width / 2 - half, height - 15, width / 2 + half, height - 1, 0x90000000);
        graphics.drawCenteredString(font, hint, width / 2, height - 12, 0xFFFFFF);
    }

    private void key(int code) {
        keyPressed(code, 0, 0);
    }
}
