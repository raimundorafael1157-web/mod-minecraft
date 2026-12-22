package br.modminecraft.client.screen;

import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.network.DuelRequestPacket;
import br.modminecraft.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Menu do mod dentro do mundo, acessível por tecla ou controle. Durante a luta, permite abandonar. */
public final class TrainingMenuScreen extends PadScreen {
    private static final int BUTTON_WIDTH = 200;

    public TrainingMenuScreen() {
        super(Component.translatable("gui.modminecraft.menu.title"));
    }

    @Override
    protected void init() {
        boolean dueling = ClientDuel.isActive();
        int y = height / 2 - 34;
        Button first = dueling ? button(y, "gui.modminecraft.menu.resume", b -> onClose())
                : button(y, "gui.modminecraft.menu.start", b -> request(DuelRequestPacket.Request.START));
        button(y + 24, "gui.modminecraft.menu.gamepad", b -> minecraft.setScreen(new GamepadConfigScreen(this)));
        if (dueling) {
            button(y + 48, "gui.modminecraft.menu.leave", b -> request(DuelRequestPacket.Request.LEAVE));
        } else {
            button(y + 48, "gui.modminecraft.menu.close", b -> onClose());
        }
        setInitialFocus(first);
    }

    private Button button(int y, String key, Button.OnPress action) {
        return addRenderableWidget(Button.builder(Component.translatable(key), action)
                .bounds((width - BUTTON_WIDTH) / 2, y, BUTTON_WIDTH, 20).build());
    }

    private void request(DuelRequestPacket.Request request) {
        ModNetwork.sendToServer(new DuelRequestPacket(request));
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 60, 0xFFC83C);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderPadHints(graphics);
    }
}
