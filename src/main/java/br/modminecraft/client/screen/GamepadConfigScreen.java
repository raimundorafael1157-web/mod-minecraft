package br.modminecraft.client.screen;

import br.modminecraft.client.ClientConfig;
import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.client.input.ButtonGlyphs;
import br.modminecraft.client.input.ClientInput;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.input.CombatAction;
import br.modminecraft.input.PadButton;
import br.modminecraft.input.PadProfile;
import br.modminecraft.input.StickMath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Zona morta, sensibilidade, ícones e remapeamento do controle. */
public final class GamepadConfigScreen extends PadScreen {
    private static final int COLUMNS = 3;
    private static final int MIN_CELL_WIDTH = 102;
    private static final int MAX_CELL_WIDTH = 136;
    private static final int STEP_PERCENT = 5;
    private final Screen parent;
    @Nullable
    private CombatAction waitingFor;
    private int focusIndex;
    private final List<Button> reserved = new ArrayList<>();

    public GamepadConfigScreen(Screen parent) {
        super(Component.translatable("gui.modminecraft.gamepad.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        reserved.clear();
        int cell = Mth.clamp((width - 12) / COLUMNS, MIN_CELL_WIDTH, MAX_CELL_WIDTH);
        int left = (width - COLUMNS * cell) / 2;
        int top = 42;
        addRenderableWidget(new StepButton(left, top, cell - 2,
                () -> Component.translatable("gui.modminecraft.dead_zone", ClientConfig.deadZonePercent()),
                d -> ClientConfig.setDeadZonePercent(ClientConfig.deadZonePercent() + d * STEP_PERCENT)));
        addRenderableWidget(new StepButton(left + cell, top, cell - 2,
                () -> Component.translatable("gui.modminecraft.sensitivity", ClientConfig.sensitivityPercent()),
                d -> ClientConfig.setSensitivityPercent(ClientConfig.sensitivityPercent() + d * STEP_PERCENT)));
        addRenderableWidget(new StepButton(left + 2 * cell, top, cell - 2, GamepadConfigScreen::profileLabel, d -> {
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
            }).bounds(left + i % COLUMNS * cell, top + 28 + i / COLUMNS * 22, cell - 2, 20).build();
            if (action.isReserved()) {
                reserved.add(button);
            }
            addRenderableWidget(button);
        }
        addRenderableWidget(new StepButton(left + actions.length % COLUMNS * cell, top + 28 + actions.length / COLUMNS * 22, cell - 2,
                () -> Component.translatable(ClientConfig.impactShake() ? "gui.modminecraft.shake.on" : "gui.modminecraft.shake.off"),
                d -> ClientConfig.setImpactShake(!ClientConfig.impactShake())));
        int rows = Mth.positiveCeilDiv(actions.length + 1, COLUMNS);
        int bottom = top + 28 + rows * 22 + 6;
        int half = COLUMNS * cell / 2 - 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.modminecraft.reset"), b -> {
            ClientInput.get().bindings().reset();
            ClientConfig.saveBindings(ClientInput.get().bindings());
            rebuildKeepingFocus();
        }).bounds(left, bottom, half, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(left + half + 2, bottom, half, 20).build());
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

    /** O analógico não é um botão: durante o remapeamento ele não pode valer como direcional. */
    @Override
    public void padStick(StickMath.Axis2 stick) {
        if (waitingFor == null) {
            super.padStick(stick);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (waitingFor != null) {
            waitingFor = null;
            rebuildKeepingFocus();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** O nocaute precisa aparecer: a tela sai da frente. */
    @Override
    public void tick() {
        if (ClientDuel.state() != null && ClientDuel.state().phase() == DuelMatch.Phase.KNOCKOUT) {
            onClose();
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
        if (waitingFor != null) {
            graphics.drawCenteredString(font, Component.translatable("gui.modminecraft.hint.rebind",
                    Component.translatable(waitingFor.translationKey())), width / 2, height - 12, 0xFFC83C);
            return;
        }
        if (reserved.stream().anyMatch(Button::isHoveredOrFocused)) {
            graphics.drawCenteredString(font, Component.translatable("gui.modminecraft.reserved"), width / 2, height - 25, 0xA0A0A0);
        }
        renderPadHints(graphics, true);
    }

    /** Salva também quando outra tela toma o lugar desta. */
    @Override
    public void removed() {
        ClientConfig.saveBindings(ClientInput.get().bindings());
        ClientConfig.save();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
