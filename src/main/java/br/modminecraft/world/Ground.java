package br.modminecraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;

/**
 * Chão que uma construção precisa.
 *
 * @param kind       tipo de lugar
 * @param halfX      meia largura do terreno plano, em blocos a partir do centro
 * @param halfZ      meia profundidade
 * @param round      terreno redondo em vez de retangular
 * @param margin     largura da transição até o terreno natural
 * @param maxSlope   maior desnível natural aceito dentro do terreno
 * @param openWater  no mar, distância a partir do centro que precisa ser toda de água
 * @param base       camada mais baixa da construção em relação ao piso; a fundação começa embaixo dela
 * @param litHeight  altura até onde vai a luz invisível, para lugares que ficam à sombra; zero para nenhuma
 * @param level      y do piso, só para {@link Kind#FIXED}
 */
public record Ground(Kind kind, int halfX, int halfZ, boolean round, int margin, int maxSlope, int openWater, int base,
                     int litHeight, int level) {
    public static final Codec<Ground> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(Ground::kind),
            Codec.INT.optionalFieldOf("half_x", 0).forGetter(Ground::halfX),
            Codec.INT.optionalFieldOf("half_z", 0).forGetter(Ground::halfZ),
            Codec.BOOL.optionalFieldOf("round", false).forGetter(Ground::round),
            Codec.INT.optionalFieldOf("margin", 10).forGetter(Ground::margin),
            Codec.INT.optionalFieldOf("max_slope", 8).forGetter(Ground::maxSlope),
            Codec.INT.optionalFieldOf("open_water", 0).forGetter(Ground::openWater),
            Codec.INT.optionalFieldOf("base", 0).forGetter(Ground::base),
            Codec.INT.optionalFieldOf("lit_height", 0).forGetter(Ground::litHeight),
            Codec.INT.optionalFieldOf("level", 0).forGetter(Ground::level)).apply(instance, Ground::new));
    private static final int SAMPLES = 8;
    private static final int MIN_STEP = 4;
    /** Queda da base de uma ilha, em blocos para baixo por bloco para fora. */
    private static final double SEA_SLOPE = 1.3;

    public enum Kind implements StringRepresentable {
        /** Terreno seco. */
        LAND("land"),
        /** Ilha construída no nível da água. */
        SEA("sea"),
        /** Altura definida nos dados, sem mexer no chão. */
        FIXED("fixed");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** O mesmo terreno com largura e profundidade trocadas. */
    public Ground turned() {
        return new Ground(kind, halfZ, halfX, round, margin, maxSlope, openWater, base, litHeight, level);
    }

    /** Resultado de olhar um lugar: y do piso e desnível natural. */
    public record Fit(int level, int slope) {}

    /** @return nulo se o lugar não serve por causa da água */
    public Fit fit(TerrainHeights heights, int x, int z) {
        if (kind == Kind.FIXED) {
            return new Fit(level, 0);
        }
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        long sum = 0;
        int count = 0;
        int stepX = Math.max(MIN_STEP, halfX / SAMPLES);
        int stepZ = Math.max(MIN_STEP, halfZ / SAMPLES);
        for (int dx = -halfX; dx <= halfX; dx += stepX) {
            for (int dz = -halfZ; dz <= halfZ; dz += stepZ) {
                if (outside(dx, dz) > 0) {
                    continue;
                }
                int top = heights.top(x + dx, z + dz);
                if (kind == Kind.LAND ? top < TerrainHeights.SEA_LEVEL : top >= TerrainHeights.SEA_LEVEL - 1) {
                    return null;
                }
                lowest = Math.min(lowest, top);
                highest = Math.max(highest, top);
                sum += top;
                count++;
            }
        }
        if (kind == Kind.SEA) {
            return hasOpenWater(heights, x, z) ? new Fit(TerrainHeights.SEA_LEVEL - 1, 0) : null;
        }
        return new Fit(Math.round((float) sum / count), highest - lowest);
    }

    private boolean hasOpenWater(TerrainHeights heights, int x, int z) {
        for (int radius = Math.max(halfX, halfZ); radius <= openWater; radius += 16) {
            for (int angle = 0; angle < 16; angle++) {
                double turn = Math.PI * 2 * angle / 16;
                if (heights.top(x + (int) (Math.cos(turn) * radius), z + (int) (Math.sin(turn) * radius)) >= TerrainHeights.SEA_LEVEL - 1) {
                    return false;
                }
            }
        }
        return true;
    }

    /** @return distância até a borda do terreno plano; zero ou menos dentro dele */
    double outside(int dx, int dz) {
        if (round) {
            return Math.sqrt(dx * dx + dz * dz) - halfX - 0.5;
        }
        int outX = Math.abs(dx) - halfX;
        int outZ = Math.abs(dz) - halfZ;
        return outX > 0 && outZ > 0 ? Math.sqrt(outX * outX + outZ * outZ) : Math.max(outX, outZ);
    }

    /** @return y em que o chão deve terminar nesta coluna, dado o piso da construção e o chão natural */
    int target(int dx, int dz, int floor, int natural) {
        double out = Math.max(0, outside(dx, dz));
        if (kind == Kind.SEA) {
            return Math.max(natural, floor + base - 1 - (int) (out * SEA_SLOPE));
        }
        if (kind == Kind.FIXED || out > margin) {
            return natural;
        }
        double t = out / (margin + 1);
        return (int) Math.round(Mth.lerp(t * t * (3 - 2 * t), floor, natural));
    }
}
