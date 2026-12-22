package br.modminecraft.world;

import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Altura do chão da Terra calculada direto da fórmula, sem gerar o pedaço do mundo. Vale para geradores como o
 * worldgen/noise_settings/terra.json, em que a densidade em Y 0 é a própria altura do chão.
 */
public record TerrainHeights(DensityFunction density) {
    /** Primeira camada acima da água: sea_level de terra.json. */
    public static final int SEA_LEVEL = 63;

    public static TerrainHeights of(RandomState random) {
        return new TerrainHeights(random.router().initialDensityWithoutJaggedness());
    }

    /** @return y do bloco sólido mais alto da coluna */
    public int top(int x, int z) {
        return Mth.ceil(density.compute(new DensityFunction.SinglePointContext(x, 0, z))) - 1;
    }
}
