package br.modminecraft.client.render;

import br.modminecraft.ModMinecraft;
import br.modminecraft.transformation.SaiyanForm;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

/** Quadros da aura. São lidos de uma vez ao entrar no mundo, para não travar o primeiro uso. */
public final class AuraTextures {
    static final int BOLTS = 8;
    private static final ResourceLocation[][] BACK = forms("costas");
    private static final ResourceLocation[][] FRONT = forms("frente");
    private static final ResourceLocation[][] RING = forms("anel");
    private static final ResourceLocation[] BOLT = frames("raios/arco", BOLTS);

    private AuraTextures() {}

    private static ResourceLocation[][] forms(String layer) {
        SaiyanForm[] forms = SaiyanForm.values();
        ResourceLocation[][] textures = new ResourceLocation[forms.length][];
        for (SaiyanForm form : forms) {
            textures[form.ordinal()] = frames(form.name().toLowerCase(Locale.ROOT) + "/" + layer, AuraMath.FRAMES);
        }
        return textures;
    }

    private static ResourceLocation[] frames(String name, int count) {
        ResourceLocation[] textures = new ResourceLocation[count];
        for (int i = 0; i < count; i++) {
            textures[i] = new ResourceLocation(ModMinecraft.MOD_ID, "textures/aura/" + name + "_" + i + ".png");
        }
        return textures;
    }

    public static ResourceLocation back(SaiyanForm form, int frame) {
        return BACK[form.ordinal()][frame];
    }

    public static ResourceLocation front(SaiyanForm form, int frame) {
        return FRONT[form.ordinal()][frame];
    }

    static ResourceLocation ring(SaiyanForm form, int frame) {
        return RING[form.ordinal()][frame];
    }

    static ResourceLocation bolt(int frame) {
        return BOLT[frame];
    }

    public static void preload() {
        for (ResourceLocation[][] layer : new ResourceLocation[][][] {BACK, FRONT, RING, {BOLT}}) {
            for (ResourceLocation[] frames : layer) {
                for (ResourceLocation frame : frames) {
                    Minecraft.getInstance().getTextureManager().preload(frame, Util.backgroundExecutor());
                }
            }
        }
    }
}
