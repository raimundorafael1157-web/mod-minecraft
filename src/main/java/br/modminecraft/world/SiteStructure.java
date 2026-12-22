package br.modminecraft.world;

import br.modminecraft.registry.ModWorldgen;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.List;
import java.util.Optional;

/** Construção feita de uma ou mais peças .nbt, que só aparece onde o chão serve. */
public final class SiteStructure extends Structure {
    /** @param offset canto da peça em relação ao centro do terreno, com y 0 no piso */
    public record Part(ResourceLocation template, Vec3i offset) {
        static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("template").forGetter(Part::template),
                Vec3i.CODEC.fieldOf("offset").forGetter(Part::offset)).apply(instance, Part::new));
    }

    public static final Codec<SiteStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            Ground.CODEC.fieldOf("ground").forGetter(SiteStructure::ground),
            Part.CODEC.listOf().fieldOf("parts").forGetter(structure -> structure.parts),
            Codec.BOOL.optionalFieldOf("unique", false).forGetter(structure -> structure.unique)).apply(instance, SiteStructure::new));
    /** Espaço livre em volta dos marcos únicos, em blocos entre centros. */
    private static final int LANDMARK_CLEARANCE = 128;
    private final Ground ground;
    private final List<Part> parts;
    private final boolean unique;

    private SiteStructure(StructureSettings settings, Ground ground, List<Part> parts, boolean unique) {
        super(settings);
        this.ground = ground;
        this.parts = parts;
        this.unique = unique;
    }

    public Ground ground() {
        return ground;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        // Marcos únicos usam peças divididas, então não giram; e o lugar deles já foi escolhido.
        Rotation rotation = unique || parts.size() > 1 ? Rotation.NONE : Rotation.getRandom(context.random());
        Ground turned = rotation == Rotation.NONE || rotation == Rotation.CLOCKWISE_180 ? ground : ground.turned();
        Ground.Fit fit = turned.fit(TerrainHeights.of(context.randomState()), x, z);
        if (fit == null || !unique && (fit.slope() > ground.maxSlope() || Landmarks.isNear(x, z, LANDMARK_CLEARANCE))) {
            return Optional.empty();
        }
        BlockPos center = new BlockPos(x, fit.level(), z);
        return Optional.of(new GenerationStub(center, builder -> {
            if (ground.kind() != Ground.Kind.FIXED) {
                builder.addPiece(new GroundPiece(turned, center));
            }
            for (Part part : parts) {
                builder.addPiece(new BuildingPiece(context.structureTemplateManager(), part.template(), center.offset(part.offset()), rotation));
            }
        }));
    }

    @Override
    public StructureType<?> type() {
        return ModWorldgen.SITE.get();
    }
}
