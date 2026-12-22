package br.modminecraft.client.screen;

import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.HairFit;
import br.modminecraft.appearance.Race;
import br.modminecraft.appearance.SkinSource;
import br.modminecraft.client.appearance.ClientAppearance;
import br.modminecraft.network.AppearanceChoicePacket;
import br.modminecraft.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Escolha de raça e aparência, com o personagem girando ao lado. Nada muda até confirmar. */
public final class AppearanceScreen extends PadScreen {
    private static final int COLUMN = 170;
    private static final int PREVIEW = 120;
    private static final int GAP = 16;
    private static final int ROW = 24;
    private static final int PANEL_HEIGHT = 214;
    private static final int MODEL_SCALE = 58;
    private static final float DEGREES_PER_MS = 0.045F;
    @Nullable
    private final Screen parent;
    @Nullable
    private Appearance choice;
    private StepButton skin;
    private StepButton fit;
    private StepButton tail;

    public AppearanceScreen(@Nullable Screen parent) {
        super(Component.translatable("gui.modminecraft.appearance.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        // Redimensionar a janela refaz os botões, mas mantém o que já foi escolhido.
        if (choice == null) {
            choice = ClientAppearance.of(minecraft.player);
        }
        int y = top() + 32;
        StepButton race = option(y, () -> named("race", choice.race()),
                step -> choice = choice.withRace(next(Race.values(), choice.race(), step)));
        skin = option(y + ROW, () -> named("skin", choice.skin()),
                step -> choice = choice.withSkin(nextSkin(step)));
        fit = option(y + 2 * ROW, () -> named("fit", choice.fit()),
                step -> choice = choice.withFit(next(HairFit.values(), choice.fit(), step)));
        tail = option(y + 3 * ROW, () -> Component.translatable("gui.modminecraft.appearance.tail." + (choice.tail() ? "on" : "off")),
                step -> choice = choice.withTail(!choice.tail()));
        addRenderableWidget(Button.builder(Component.translatable("gui.modminecraft.aura.open"), b -> minecraft.setScreen(new AuraScreen(this)))
                .bounds(left(), y + 4 * ROW, COLUMN, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.modminecraft.appearance.confirm"), b -> confirm())
                .bounds(left(), y + 5 * ROW, COLUMN, 20).build());
        updateRows();
        setInitialFocus(race);
    }

    private int left() {
        return (width - COLUMN - GAP - PREVIEW) / 2;
    }

    private int top() {
        return (height - PANEL_HEIGHT) / 2;
    }

    private StepButton option(int y, Supplier<Component> label, IntConsumer onStep) {
        return addRenderableWidget(new StepButton(left(), y, COLUMN, label, step -> {
            onStep.accept(step);
            updateRows();
        }));
    }

    /** Uma escolha pode mudar outra: mostra o valor corrigido e desliga o que a raça não permite. */
    private void updateRows() {
        boolean saiyan = choice.race() == Race.SAIYAN;
        fit.active = saiyan;
        tail.active = saiyan && !choice.tailIsFixed();
        skin.refresh();
        fit.refresh();
        tail.refresh();
    }

    /** Pula o que a raça não pode usar. */
    private SkinSource nextSkin(int step) {
        SkinSource next = choice.skin();
        do {
            next = next(SkinSource.values(), next, step);
        } while (choice.withSkin(next).skin() != next);
        return next;
    }

    private static Component named(String group, Enum<?> value) {
        return Component.translatable("gui.modminecraft.appearance." + group + "." + value.name().toLowerCase(Locale.ROOT));
    }

    private static <E> E next(E[] values, E current, int step) {
        return values[Math.floorMod(java.util.Arrays.asList(values).indexOf(current) + step, values.length)];
    }

    private void confirm() {
        ModNetwork.sendToServer(new AppearanceChoicePacket(choice));
        onClose();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int right = left() + COLUMN + GAP + PREVIEW;
        int middle = right - PREVIEW / 2;
        panel(graphics, left() - 12, top(), right + 12, top() + PANEL_HEIGHT, 0xFFC83C);
        graphics.drawCenteredString(font, title, width / 2, top() + 12, 0xFFC83C);
        graphics.drawWordWrap(font, Component.translatable("gui.modminecraft.appearance.other_races"),
                left(), top() + PANEL_HEIGHT - 32, COLUMN, 0xA0A8B4);
        LocalPlayer player = minecraft.player;
        if (player != null) {
            graphics.enableScissor(right - PREVIEW, top() + 26, right, top() + PANEL_HEIGHT - 6);
            ClientAppearance.withPreview(choice, () -> renderPlayer(graphics, player, middle, top() + PANEL_HEIGHT - 16));
            graphics.disableScissor();
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        renderPadHints(graphics, true);
    }

    /** O personagem é o próprio jogador: a direção dele é trocada só durante o desenho. */
    static void renderPlayer(GuiGraphics graphics, LocalPlayer player, int x, int feet) {
        float body = player.yBodyRot, bodyBefore = player.yBodyRotO, yaw = player.getYRot(), pitch = player.getXRot();
        float head = player.yHeadRot, headBefore = player.yHeadRotO;
        float turn = 180 + (System.currentTimeMillis() % 360000) * DEGREES_PER_MS;
        player.yBodyRot = turn;
        player.yBodyRotO = turn;
        player.setYRot(turn);
        player.setXRot(0);
        player.yHeadRot = turn;
        player.yHeadRotO = turn;
        InventoryScreen.renderEntityInInventory(graphics, x, feet, MODEL_SCALE,
                new Quaternionf().rotateZ((float) Math.PI).rotateX(-0.12F), null, player);
        player.yBodyRot = body;
        player.yBodyRotO = bodyBefore;
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yHeadRot = head;
        player.yHeadRotO = headBefore;
    }
}
