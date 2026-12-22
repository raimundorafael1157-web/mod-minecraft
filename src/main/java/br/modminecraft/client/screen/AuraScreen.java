package br.modminecraft.client.screen;

import br.modminecraft.client.ClientConfig;
import br.modminecraft.client.appearance.ClientAppearance;
import br.modminecraft.client.appearance.ClientAura;
import br.modminecraft.client.render.AuraMath;
import br.modminecraft.client.render.AuraShader;
import br.modminecraft.client.render.AuraTextures;
import br.modminecraft.transformation.AuraHues;
import br.modminecraft.transformation.SaiyanForm;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Ajustes da aura, com uma prévia que não gasta Ki nem libera formas. Nada vale até confirmar. */
public final class AuraScreen extends PadScreen {
    private static final int COLUMN = 170;
    private static final int PREVIEW = 130;
    private static final int GAP = 12;
    private static final int ROW = 21;
    private static final int PANEL_HEIGHT = 214;
    private static final int FLAME = 150;
    private static final int HUE_STEP = 15;
    private static final int PERCENT_STEP = 10;
    private final Screen parent;
    private SaiyanForm form;
    private int[] hues;
    private int intensity;
    private boolean bolts;
    private boolean stones;
    private boolean calm;
    private int volume;
    private AuraMath.Quality quality;

    AuraScreen(Screen parent) {
        super(Component.translatable("gui.modminecraft.aura.title"));
        this.parent = parent;
        form = SaiyanForm.BASE;
        load(ClientConfig.aura());
    }

    private void load(ClientConfig.Aura aura) {
        hues = aura.hues().clone();
        intensity = aura.intensity();
        bolts = aura.bolts();
        stones = aura.stones();
        calm = aura.calm();
        volume = aura.volume();
        quality = aura.quality();
    }

    @Override
    protected void init() {
        int y = top() + 22;
        StepButton first = row(y, 0, () -> Component.translatable("gui.modminecraft.aura.form",
                Component.translatable("message.modminecraft.form." + form.name().toLowerCase(Locale.ROOT))), step -> {
            form = SaiyanForm.values()[Math.floorMod(form.ordinal() + step, SaiyanForm.values().length)];
            rebuildWidgets();
        });
        row(y, 1, this::hueLabel, this::stepHue);
        row(y, 2, () -> Component.translatable("gui.modminecraft.aura.intensity", intensity), step ->
                intensity = Mth.clamp(Math.round(intensity / (float) PERCENT_STEP + step * 0.51F) * PERCENT_STEP, ClientConfig.Aura.MIN_INTENSITY, 100));
        row(y, 3, () -> Component.translatable("gui.modminecraft.aura.bolts", state(bolts)), step -> bolts = !bolts);
        row(y, 4, () -> Component.translatable("gui.modminecraft.aura.stones", state(stones)), step -> stones = !stones);
        row(y, 5, () -> Component.translatable("gui.modminecraft.aura.calm", state(calm)), step -> calm = !calm);
        row(y, 6, () -> Component.translatable("gui.modminecraft.aura.volume", volume), step ->
                volume = Mth.clamp(volume + step * PERCENT_STEP, 0, 100));
        row(y, 7, () -> Component.translatable("gui.modminecraft.aura.quality",
                Component.translatable("gui.modminecraft.aura.quality." + quality.name().toLowerCase(Locale.ROOT))), step ->
                quality = AuraMath.Quality.values()[Math.floorMod(quality.ordinal() + step, AuraMath.Quality.values().length)]);
        addRenderableWidget(Button.builder(Component.translatable("gui.modminecraft.aura.restore"), b -> {
            load(ClientConfig.Aura.defaults());
            rebuildWidgets();
        }).bounds(left(), y + 8 * ROW, COLUMN / 2 - 2, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.modminecraft.aura.confirm"), b -> confirm())
                .bounds(left() + COLUMN / 2 + 2, y + 8 * ROW, COLUMN / 2 - 2, 20).build());
        setInitialFocus(first);
    }

    private int left() {
        return (width - COLUMN - GAP - PREVIEW) / 2;
    }

    private int top() {
        return (height - PANEL_HEIGHT) / 2;
    }

    private StepButton row(int y, int index, Supplier<Component> label, IntConsumer onStep) {
        return addRenderableWidget(new StepButton(left(), y + index * ROW, COLUMN, label, onStep));
    }

    private static Component state(boolean on) {
        return Component.translatable(on ? "gui.modminecraft.aura.on" : "gui.modminecraft.aura.off");
    }

    private Component hueLabel() {
        int hue = hues[form.ordinal()];
        return hue == AuraHues.DEFAULT ? Component.translatable("gui.modminecraft.aura.color.default")
                : Component.translatable("gui.modminecraft.aura.color.custom", hue);
    }

    /** O padrão fica entre o último matiz e o primeiro. */
    private void stepHue(int step) {
        int count = (AuraHues.MAX + 1) / HUE_STEP;
        int now = hues[form.ordinal()] == AuraHues.DEFAULT ? 0 : hues[form.ordinal()] / HUE_STEP + 1;
        int next = Math.floorMod(now + step, count + 1);
        hues[form.ordinal()] = next == 0 ? AuraHues.DEFAULT : (next - 1) * HUE_STEP;
    }

    private void confirm() {
        ClientConfig.setAura(new ClientConfig.Aura(hues.clone(), intensity, bolts, stones, calm, volume, quality));
        ClientConfig.save();
        ClientAura.sendHues();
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
        int feet = top() + PANEL_HEIGHT - 26;
        panel(graphics, left() - 12, top(), right + 12, top() + PANEL_HEIGHT, 0xFFC83C);
        graphics.drawCenteredString(font, title, width / 2, top() + 8, 0xFFC83C);
        LocalPlayer player = minecraft.player;
        if (player != null) {
            graphics.enableScissor(right - PREVIEW, top() + 20, right, top() + PANEL_HEIGHT - 4);
            flame(graphics, true, middle, feet, 0);
            ClientAppearance.withPreviewForm(form, () -> AppearanceScreen.renderPlayer(graphics, player, middle, feet));
            if (quality != AuraMath.Quality.LOW) {
                flame(graphics, false, middle, feet, 300);
            }
            graphics.disableScissor();
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        renderPadHints(graphics, true);
    }

    private void flame(GuiGraphics graphics, boolean behind, int middle, int feet, int depth) {
        int frame = AuraMath.frame(Util.getMillis() / 50F);
        ResourceLocation texture = behind ? AuraTextures.back(form, frame) : AuraTextures.front(form, frame);
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.setShaderTexture(0, texture);
        AuraShader.use(hues[form.ordinal()]);
        var pose = graphics.pose().last().pose();
        float x0 = middle - FLAME / 2F;
        float y0 = feet - FLAME * 0.897F;
        float alpha = intensity / 100F * (behind ? 1 : 0.9F);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        buffer.vertex(pose, x0, y0 + FLAME, depth).uv(0, 1).color(1, 1, 1, alpha).endVertex();
        buffer.vertex(pose, x0 + FLAME, y0 + FLAME, depth).uv(1, 1).color(1, 1, 1, alpha).endVertex();
        buffer.vertex(pose, x0 + FLAME, y0, depth).uv(1, 0).color(1, 1, 1, alpha).endVertex();
        buffer.vertex(pose, x0, y0, depth).uv(0, 0).color(1, 1, 1, alpha).endVertex();
        BufferUploader.drawWithShader(buffer.end());
    }
}
