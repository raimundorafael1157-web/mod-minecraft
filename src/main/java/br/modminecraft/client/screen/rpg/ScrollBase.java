package br.modminecraft.client.screen.rpg;

import br.modminecraft.client.ClientConfig;
import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.client.input.ButtonGlyphs;
import br.modminecraft.client.input.ClientInput;
import br.modminecraft.client.input.ModKeys;
import br.modminecraft.client.screen.PadScreen;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.input.PadButton;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;

/** O que o pergaminho e a faixa de atalhos têm em comum: composição centralizada, toque único, animações e dicas. */
abstract class ScrollBase extends PadScreen {
    private static final int PRESS_MS = 60;
    private static final int DENY_MS = 140;
    private static final int GAP = 10;
    /** Composição larga de 480x270 ou compacta de 320x240, em pixels da interface. */
    protected boolean compact;
    protected int left;
    protected int top;
    private final long opened = Util.getMillis();
    private long pressedAt = -PRESS_MS;
    private long deniedAt = -DENY_MS;
    /** Enter mantido apertado repete no Minecraft; aqui só a primeira vez vale. */
    private boolean enterHeld;
    /** A tecla que abriu a tela também fecha, mas só depois de solta. */
    private boolean openKeyReleased;

    protected ScrollBase(Component title) {
        super(title);
    }

    @Override
    protected void init() {
        compact = width < 480 || height < 270;
        left = (width - designWidth()) / 2;
        top = (height - designHeight()) / 2;
    }

    protected int designWidth() {
        return compact ? 320 : 480;
    }

    protected int designHeight() {
        return compact ? 240 : 270;
    }

    protected int pick(int wide, int small) {
        return compact ? small : wide;
    }

    protected static MutableComponent text(String key, Object... args) {
        return Component.translatable("gui.modminecraft.rpg." + key, args);
    }

    /** Uma pressão nova de confirmar. */
    protected abstract void confirm();

    protected abstract void back();

    protected abstract void switchGroup(int step);

    protected abstract void move(int dx, int dy);

    /** Se L1 e R1 fazem algo nesta tela. */
    protected boolean hasGroups() {
        return true;
    }

    protected void details() {}

    /** Quanto de uma animação já passou, de 0 a 1. */
    protected static float progress(long since, int duration) {
        return ClientConfig.reducedMotion() ? 1 : Mth.clamp((Util.getMillis() - since) / (float) duration, 0, 1);
    }

    protected boolean isPressed() {
        return progress(pressedAt, PRESS_MS) < 1;
    }

    /** Deslocamento do pulso de recusa, em pixels. */
    protected int denyShift() {
        float passed = progress(deniedAt, DENY_MS);
        return passed >= 1 ? 0 : Math.round(2 * Mth.sin(passed * Mth.TWO_PI));
    }

    protected void accept() {
        pressedAt = Util.getMillis();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    protected void deny() {
        deniedAt = Util.getMillis();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.6F));
    }

    protected void beginFade(GuiGraphics graphics, int duration, int distance) {
        float shown = progress(opened, duration);
        graphics.pose().pushPose();
        graphics.pose().translate(0, distance * (1 - shown), 0);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, shown);
    }

    protected static void endFade(GuiGraphics graphics) {
        graphics.flush();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        graphics.pose().popPose();
    }

    protected void hints(GuiGraphics graphics, Component confirm, @Nullable Component group) {
        int y = top + pick(251, 221);
        boolean pad = ClientInput.get().isGamepadActive();
        var profile = ClientInput.get().profile();
        MutableComponent actions = Component.empty()
                .append(pad ? ButtonGlyphs.of(PadButton.A, profile) : Component.literal("Enter").withStyle(gold())).append(" ").append(confirm)
                .append("   ")
                .append(pad ? ButtonGlyphs.of(PadButton.B, profile) : Component.literal("Esc").withStyle(gold())).append(" ").append(text("hint.back"));
        MutableComponent groups = group == null || !hasGroups() ? Component.empty().append(group == null ? Component.empty() : group) : Component.empty()
                .append(pad ? ButtonGlyphs.of(PadButton.LB, profile).append(" ").append(ButtonGlyphs.of(PadButton.RB, profile)) : Component.literal("Q E"))
                .append(" ").append(group);
        int free = designWidth() - 2 * GAP;
        ScrollArt.right(graphics, font, groups, left + designWidth() - GAP, y, ScrollArt.GOLD);
        ScrollArt.text(graphics, font, actions, left + GAP, y, free - font.width(groups) - GAP, ScrollArt.CREAM);
    }

    private static net.minecraft.network.chat.Style gold() {
        return net.minecraft.network.chat.Style.EMPTY.withColor(ScrollArt.GOLD & 0xFFFFFF);
    }

    @Override
    public void padPressed(PadButton button) {
        switch (button) {
            case DPAD_UP -> move(0, -1);
            case DPAD_DOWN -> move(0, 1);
            case DPAD_LEFT -> move(-1, 0);
            case DPAD_RIGHT -> move(1, 0);
            case A -> confirm();
            case B -> back();
            case X, Y -> details();
            case LB -> switchGroup(-1);
            case RB -> switchGroup(1);
            case START, BACK -> onClose();
            default -> { }
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_UP -> move(0, -1);
            case GLFW.GLFW_KEY_DOWN -> move(0, 1);
            case GLFW.GLFW_KEY_LEFT -> move(-1, 0);
            case GLFW.GLFW_KEY_RIGHT -> move(1, 0);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                if (!enterHeld) {
                    enterHeld = true;
                    confirm();
                }
            }
            case GLFW.GLFW_KEY_ESCAPE -> back();
            case GLFW.GLFW_KEY_TAB -> details();
            case GLFW.GLFW_KEY_Q -> switchGroup(-1);
            case GLFW.GLFW_KEY_E -> switchGroup(1);
            default -> {
                if (openKeyReleased && isOpenKey(key, scan)) {
                    onClose();
                    return true;
                }
                return super.keyPressed(key, scan, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            enterHeld = false;
        }
        openKeyReleased |= isOpenKey(key, scan);
        return super.keyReleased(key, scan, modifiers);
    }

    private static boolean isOpenKey(int key, int scan) {
        return ModKeys.SCROLL.matches(key, scan) || ModKeys.SHORTCUTS.matches(key, scan);
    }

    protected static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    /** O nocaute precisa aparecer: a tela sai da frente. */
    @Override
    public void tick() {
        if (ClientDuel.state() != null && ClientDuel.state().phase() == DuelMatch.Phase.KNOCKOUT) {
            onClose();
        }
    }
}
