package br.modminecraft.world;

import br.modminecraft.ModMinecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Mundos do projeto. Cada novo planeta é mais uma linha aqui e um arquivo em data/modminecraft/dimension. */
public final class ModDimensions {
    public static final ResourceKey<Level> TERRA = key("terra");
    public static final ResourceKey<Level> TIME_ROOM = key("sala_do_tempo");
    /** Protótipo: só bolas de teste para a gravidade. */
    public static final ResourceKey<Level> KAIO = key("kaio");

    private ModDimensions() {}

    private static ResourceKey<Level> key(String name) {
        return ResourceKey.create(Registries.DIMENSION, new ResourceLocation(ModMinecraft.MOD_ID, name));
    }
}
