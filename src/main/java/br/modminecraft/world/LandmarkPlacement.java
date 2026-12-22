package br.modminecraft.world;

import br.modminecraft.registry.ModWorldgen;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/**
 * Uma única ocorrência por mundo. O endereço vem de {@link Landmarks}, ou é sempre o centro da dimensão.
 * Quem constrói é a geração normal do mundo, que grava cada pedaço uma vez só: fechar o jogo no meio não duplica nem perde nada.
 */
public final class LandmarkPlacement extends StructurePlacement {
    public static final Codec<LandmarkPlacement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("landmark").forGetter(LandmarkPlacement::landmark),
            Codec.INT.optionalFieldOf("min_distance", 0).forGetter(LandmarkPlacement::minDistance),
            Codec.BOOL.optionalFieldOf("at_center", false).forGetter(LandmarkPlacement::atCenter)).apply(instance, LandmarkPlacement::new));
    private final String landmark;
    private final int minDistance;
    private final boolean atCenter;

    private LandmarkPlacement(String landmark, int minDistance, boolean atCenter) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1, 0, Optional.empty());
        this.landmark = landmark;
        this.minDistance = minDistance;
        this.atCenter = atCenter;
    }

    public String landmark() {
        return landmark;
    }

    /** Distância mínima do centro do mundo, em blocos. */
    public int minDistance() {
        return minDistance;
    }

    public boolean atCenter() {
        return atCenter;
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        return atCenter ? x == 0 && z == 0 : new ChunkPos(x, z).equals(Landmarks.chunkOf(landmark));
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.LANDMARK.get();
    }
}
