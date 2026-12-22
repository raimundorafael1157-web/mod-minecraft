package br.modminecraft.client;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.appearance.ClientAppearance;
import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.transformation.SaiyanForm;
import br.modminecraft.transformation.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.util.Locale;

/** Barra de Ki do jogador. Some na forma base com a reserva cheia. */
public final class KiHud {
    public static final int WIDTH = 100;
    public static final int HEIGHT = 6;
    private static final int MARGIN = 6;
    private static final ResourceLocation BACK = texture("ki_fundo");
    private static final ResourceLocation FULL = texture("ki_cheio");
    private static final ResourceLocation LOCKS = texture("ki_travas");
    private static int ki = Transformation.MAX_KI;

    private KiHud() {}

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(ModMinecraft.MOD_ID, "textures/gui/aventura/" + name + ".png");
    }

    public static void onKi(int value) {
        ki = value;
    }

    public static int ki() {
        return ki;
    }

    public static boolean isVisible() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && (ki < Transformation.MAX_KI || ClientAppearance.formOf(mc.player) != SaiyanForm.BASE);
    }

    /** Fora do duelo, no canto de cima; no duelo quem desenha é o painel da luta. */
    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (!isVisible() || mc.options.hideGui || mc.options.renderDebug || ClientDuel.state() != null) {
            return;
        }
        String form = ClientAppearance.formOf(mc.player).name().toLowerCase(Locale.ROOT);
        graphics.drawString(gui.getFont(), Component.translatable("message.modminecraft.form." + form), MARGIN, MARGIN, 0xFFFFFF);
        bar(graphics, MARGIN, MARGIN + 11);
    }

    public static void bar(GuiGraphics graphics, int x, int y) {
        int filled = Mth.clamp(Math.round(WIDTH * ki / (float) Transformation.MAX_KI), 0, WIDTH);
        graphics.blit(BACK, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        graphics.blit(FULL, x, y, 0, 0, filled, HEIGHT, WIDTH, HEIGHT);
        graphics.blit(LOCKS, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
    }
}
