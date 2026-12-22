package br.modminecraft.client.screen.rpg;

import br.modminecraft.transformation.SaiyanForm;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Seleção rápida no meio da ação: quatro formas ou quatro técnicas, com o centro da tela livre. */
public final class ShortcutScreen extends ScrollBase {
    private static final int SLOTS = 4;
    private static final int OPEN_MS = 80;
    private static final int TECHNIQUES = 0;
    private static final int FORMS = 1;
    /** Grupo e posição lembrados entre uma abertura e outra. */
    private static int group = FORMS;
    private static final int[] FOCUS = {0, 1};
    @Nullable
    private Component refusal;

    public ShortcutScreen() {
        super(text("shortcuts"));
    }

    @Override
    protected void init() {
        super.init();
        // A faixa fica junto da borda de baixo, seja qual for a altura da janela.
        top = height - designHeight();
    }

    @Override
    protected void move(int dx, int dy) {
        int next = FOCUS[group] + dx;
        if (next >= 0 && next < SLOTS) {
            FOCUS[group] = next;
            refusal = null;
        }
    }

    @Override
    protected void switchGroup(int step) {
        group = 1 - group;
        refusal = null;
    }

    @Override
    protected void confirm() {
        SaiyanForm form = SaiyanForm.values()[FOCUS[group]];
        refusal = group == FORMS ? FormChoice.refusal(minecraft.player, form) : text("technique.pending");
        if (refusal != null) {
            deny();
            return;
        }
        accept();
        FormChoice.send(form);
        onClose();
    }

    @Override
    protected void back() {
        onClose();
    }

    private int slotX(int slot) {
        return left + pick(105, 25) + 68 * slot;
    }

    private int slotY() {
        return top + pick(197, 167);
    }

    @Override
    public void mouseMoved(double x, double y) {
        super.mouseMoved(x, y);
        for (int i = 0; i < SLOTS; i++) {
            if (inside(x, y, slotX(i), slotY(), 66, 40) && FOCUS[group] != i) {
                move(i - FOCUS[group], 0);
            }
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) {
            return false;
        }
        for (int i = 0; i < SLOTS; i++) {
            if (inside(x, y, slotX(i), slotY(), 66, 40)) {
                FOCUS[group] = i;
                confirm();
                return true;
            }
        }
        int x0 = left + pick(92, 12);
        int y0 = top + pick(174, 144);
        if (inside(x, y, x0, y0, 296, 23)) {
            switchGroup(x < x0 + 148 ? -1 : 1);
            return true;
        }
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        beginFade(graphics, OPEN_MS, 20);
        int x = left + pick(92, 12);
        int y = top + pick(174, 144);
        ScrollArt.frame(graphics, ScrollArt.Frame.PERGAMINHO, x, y, 296, 70);
        Component heading = refusal != null ? refusal : text(group == FORMS ? "forms" : "techniques");
        ScrollArt.centered(graphics, font, heading, x + 148, y + 7, 240, ScrollArt.RED);
        ScrollArt.text(graphics, font, Component.literal("<"), x + 14, y + 7, 10, ScrollArt.INK);
        ScrollArt.text(graphics, font, Component.literal(">"), x + 276, y + 7, 10, ScrollArt.INK);
        for (int i = 0; i < SLOTS; i++) {
            slot(graphics, i);
        }
        graphics.fill(left, top + pick(247, 217), left + designWidth(), top + designHeight(), 0xB0000000 | ScrollArt.DARK & 0xFFFFFF);
        hints(graphics, text("hint.use"), text("hint.group"));
        endFade(graphics);
    }

    private void slot(GuiGraphics graphics, int slot) {
        SaiyanForm form = SaiyanForm.values()[slot];
        boolean focused = FOCUS[group] == slot;
        boolean current = group == FORMS && form == br.modminecraft.client.appearance.ClientAppearance.formOf(minecraft.player);
        boolean locked = group == TECHNIQUES || !current && FormChoice.refusal(minecraft.player, form) != null;
        int x = slotX(slot) + (focused ? denyShift() : 0);
        int y = slotY();
        ScrollArt.frame(graphics, focused ? ScrollArt.Frame.BOTAO_FOCO
                : locked ? ScrollArt.Frame.BOTAO_BLOQUEADO : ScrollArt.Frame.BOTAO_NORMAL, x, y, 66, 40);
        ScrollArt.icon(graphics, locked ? "cadeado" : FormChoice.icon(form), x + 25, y + 4, focused ? ScrollArt.CREAM : current ? ScrollArt.TEAL : ScrollArt.RED);
        ScrollArt.centered(graphics, font, group == FORMS ? FormChoice.shortName(form) : text("shortcut.empty"),
                x + 33, y + 23, 58, focused ? ScrollArt.CREAM : current ? ScrollArt.TEAL : ScrollArt.INK);
    }
}
