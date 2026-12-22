package br.modminecraft.client.render;

import br.modminecraft.ModMinecraft;
import br.modminecraft.transformation.AuraHues;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;

import javax.annotation.Nullable;
import java.io.IOException;

/** Troca o matiz das partes coloridas da arte; brilho, branco e transparência ficam como foram pintados. */
public final class AuraShader {
    @Nullable
    private static ShaderInstance shader;

    private AuraShader() {}

    public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation(ModMinecraft.MOD_ID, "aura"),
                DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
    }

    /** Sem cor própria vale o desenho comum do jogo. */
    public static void use(int hue) {
        if (hue == AuraHues.DEFAULT || shader == null) {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        } else {
            shader.safeGetUniform("Hue").set(hue / 360F);
            RenderSystem.setShader(() -> shader);
        }
    }
}
