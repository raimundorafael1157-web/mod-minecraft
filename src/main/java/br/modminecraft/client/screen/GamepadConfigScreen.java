package br.modminecraft.client.screen;

import br.modminecraft.client.ClientConfig;
import br.modminecraft.client.input.ButtonGlyphs;
import br.modminecraft.client.input.ClientInput;
import br.modminecraft.input.CombatAction;
import br.modminecraft.input.PadButton;
import br.modminecraft.input.PadProfile;
import br.modminecraft.input.StickMath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import javax.annotation.Nullable;

/** Zona morta, sensibilidade, ícones e remapeamento do controle. */
public final class GamepadConfigScreen extends PadScreen {
    private static final int COLUMNS = 3;
    private static final int CELL_WIDTH = 102;
    private static final int STEP_PERCENT = 5;
    private final Screen parent;
    @Nullable
    private CombatAction waitingFor;
    private int focusIndex;

    public GamepadConfigScreen(Screen parent) {
        super(Component.translatable("gui.modminecraft.gamepad.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = (width - COLUMNS * CELL_WIDTH) / 2;
        int top = 42;
        addRenderableWidget(new StepButton(left, top, CELL_WIDTH - 2,
                () -> Component.translatable("gui.modminecraft.dead_zone", ClientConfig.deadZonePercent()),
                d -> ClientConfig.setDeadZonePercent(ClientConfig.deadZonePercent() + d * STEP_PERCENT)));
        addRenderableWidget(new StepButton(left + CELL_WIDTH, top, CELL_WIDTH - 2,
                () -> Component.translatable("gui.modminecraft.sensitivity", ClientConfig.sensitivityPercent()),
                d -> ClientConfig.setSensitivityPercent(ClientConfig.sensitivityPercent() + d * STEP_PERCENT)));
        addRenderableWidget(new StepButton(left + 2 * CELL_WIDTH, top, CELL_WIDTH - 2, GamepadConfigScreen::profileLabel, d -> {
            PadProfile[] all = PadProfile.values();
            ClientConfig.setProfile(all[Math.floorMod(ClientConfig.profile().ordinal() + d, all.length)]);
            rebuildKeepingFocus();
        }));

        CombatAction[] actions = CombatAction.values();
        for (int i = 0; i < actions.length; i++) {
            CombatAction action = actions[i];
            Button button = Button.builder(bindingLabel(action), b -> {
                waitingFor = action;
                b.setMessage(Component.translatable("gui.modminecraft.press_button"));
            }).bounds(left + i % COLUMNS * CELL_WIDTH, top + 28 + i / COLUMNS * 22, CELL_WIDTH - 2, 20).build();
            if (action.isReserved()) {
                button.setTooltip(Tooltip.create(Component.translatable("gui.modminecraft.reserved")));
            }
            addRenderableWidget(button);
        }
        int bottom = top + 28 + 5 * 22 + 6;
        addRenderableWidget(Button.builder(Component.translatable("gui.modminecraft.reset"), b -> {
            ClientInput.get().bindings().reset();
            ClientConfig.saveBindings(ClientInput.get().bindings());
            rebuildKeepingFocus();
        }).bounds(left, bottom, CELL_WIDTH + 49, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(left + CELL_WIDTH + 51, bottom, CELL_WIDTH + 49, 20).build());
        if (focusIndex < children().size()) {
            setInitialFocus(children().get(focusIndex));
        }
    }

    private static Component profileLabel() {
        return Component.translatable("gui.modminecraft.icons",
                Component.translatable("gui.modminecraft.icons." + ClientConfig.profile().name().toLowerCase(java.util.Locale.ROOT)));
    }

    private static Component bindingLabel(CombatAction action) {
        MutableComponent name = Component.translatable(action.translationKey());
        if (action.isReserved()) {
            name.withStyle(net.minecraft.ChatFormatting.GRAY);
        }
        return name.append(": ").append(ButtonGlyphs.of(ClientInput.get().bindings().get(action), ClientInput.get().profile()));
    }

    private void rebuildKeepingFocus() {
        focusIndex = Math.max(0, children().indexOf(getFocused()));
        rebuildWidgets();
    }

    @Override
    public void padPressed(PadButton button) {
        if (waitingFor == null) {
            super.padPressed(button);
            return;
        }
        if (button != PadButton.GUIDE) {
            ClientInput.get().bindings().bind(waitingFor, button);
            // Salva já: a tela pode ser fechada pelo duelo ou junto com o jogo.
            ClientConfig.saveBindings(ClientInput.get().bindings());
            waitingFor = null;
            rebuildKeepingFocus();
        }
    }

    /** O analógico vira direcional nas telas; esperando um botão, ele não pode ser gravado no lugar. */
    @Override
    public void padStick(StickMath.Axis2 stick) {
        if (waitingFor == null) {
            super.padStick(stick);
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (waitingFor != null) {
            waitingFor = null;
            rebuildKeepingFocus();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        graphics.drawCenteredString(font, ClientInput.get().deviceName(), width / 2, 25, 0xA0A0A0);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderPadHints(graphics);
    }

    @Override
    public void onClose() {
        ClientConfig.saveBindings(ClientInput.get().bindings());
        ClientConfig.save();
        minecraft.setScreen(parent);
    }
}
