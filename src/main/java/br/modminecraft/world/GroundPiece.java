package br.modminecraft.world;

import br.modminecraft.registry.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Prepara o chão antes da construção: aplaina, faz a fundação e liga a borda ao terreno em volta. */
public final class GroundPiece extends StructurePiece {
    private static final int LIGHT_STEP = 7;
    /** Só perto do centro a luz sobe junto com a construção. */
    private static final int LIGHT_COLUMN = 11;
    /** Alcance da copa das árvores para fora do chunk em que nascem. */
    private static final int BRANCHES = 8;
    private static final int FLAGS = 2;
    private final Ground ground;
    private final BlockPos center;

    GroundPiece(Ground ground, BlockPos center) {
        super(ModWorldgen.GROUND_PIECE.get(), 0, box(ground, center));
        this.ground = ground;
        this.center = center;
    }

    public GroundPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModWorldgen.GROUND_PIECE.get(), tag);
        ground = Ground.CODEC.parse(NbtOps.INSTANCE, tag.get("ground")).getOrThrow(false, message -> {});
        center = new BlockPos(tag.getInt("cx"), tag.getInt("cy"), tag.getInt("cz"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.put("ground", Ground.CODEC.encodeStart(NbtOps.INSTANCE, ground).getOrThrow(false, message -> {}));
        tag.putInt("cx", center.getX());
        tag.putInt("cy", center.getY());
        tag.putInt("cz", center.getZ());
    }

    private static BoundingBox box(Ground ground, BlockPos center) {
        int x = ground.halfX() + ground.margin();
        int z = ground.halfZ() + ground.margin();
        return new BoundingBox(center.getX() - x, center.getY() - 48, center.getZ() - z,
                center.getX() + x, center.getY() + 48, center.getZ() + z);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos pivot) {
        for (int x = Math.max(boundingBox.minX(), chunk.minX()); x <= Math.min(boundingBox.maxX(), chunk.maxX()); x++) {
            for (int z = Math.max(boundingBox.minZ(), chunk.minZ()); z <= Math.min(boundingBox.maxZ(), chunk.maxZ()); z++) {
                shape(level, x, z);
            }
        }
        if (ground.kind() == Ground.Kind.LAND) {
            sweep(level, chunk);
        }
    }

    /** As árvores deste chunk podem ter caído dentro da parte da construção que o chunk vizinho já fez. */
    private void sweep(WorldGenLevel level, BoundingBox chunk) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.minX() - BRANCHES; x <= chunk.maxX() + BRANCHES; x++) {
            for (int z = chunk.minZ() - BRANCHES; z <= chunk.maxZ() + BRANCHES; z++) {
                boolean own = x >= chunk.minX() && x <= chunk.maxX() && z >= chunk.minZ() && z <= chunk.maxZ();
                if (own || ground.outside(x - center.getX(), z - center.getZ()) > 0) {
                    continue;
                }
                for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > center.getY(); y--) {
                    if (isWild(level.getBlockState(pos.set(x, y, z)))) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                    }
                }
            }
        }
    }

    /** As folhas das construções são todas permanentes. */
    private static boolean isWild(BlockState state) {
        return state.is(Blocks.VINE) || state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT);
    }

    private void shape(WorldGenLevel level, int x, int z) {
        int dx = x - center.getX();
        int dz = z - center.getZ();
        int natural = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        int target = ground.target(dx, dz, center.getY(), natural);
        boolean inside = ground.outside(dx, dz) <= 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, natural, z);
        BlockState surface = surface(level, pos);
        BlockState filling = filling(surface);
        // Dentro do terreno saem também árvores; fora dele, só onde o morro é cortado.
        if (ground.kind() == Ground.Kind.LAND && (inside || target < natural)) {
            for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > target; y--) {
                if (!level.getBlockState(pos.setY(y)).isAir()) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                }
            }
        }
        if (target != natural) {
            for (int y = Math.min(natural, target); y < target; y++) {
                level.setBlock(pos.setY(y), filling, FLAGS);
            }
            level.setBlock(pos.setY(target), surface, FLAGS);
        }
        if (Math.floorMod(dx, LIGHT_STEP) == 0 && Math.floorMod(dz, LIGHT_STEP) == 0) {
            int top = Math.hypot(dx, dz) < LIGHT_COLUMN ? ground.litHeight() : Math.min(LIGHT_STEP, ground.litHeight());
            for (int up = LIGHT_STEP; up <= top; up += LIGHT_STEP) {
                if (level.getBlockState(pos.setY(target + up)).isAir()) {
                    level.setBlock(pos, Blocks.LIGHT.defaultBlockState(), FLAGS);
                }
            }
        }
    }

    private BlockState surface(WorldGenLevel level, BlockPos top) {
        if (ground.kind() == Ground.Kind.SEA) {
            return Blocks.SAND.defaultBlockState();
        }
        BlockState state = level.getBlockState(top);
        return state.isSolidRender(level, top) ? state : Blocks.STONE.defaultBlockState();
    }

    private static BlockState filling(BlockState surface) {
        if (surface.is(Blocks.GRASS_BLOCK)) {
            return Blocks.DIRT.defaultBlockState();
        }
        if (surface.is(Blocks.SAND)) {
            return Blocks.SANDSTONE.defaultBlockState();
        }
        return surface.is(Blocks.RED_SAND) ? Blocks.RED_SANDSTONE.defaultBlockState() : surface;
    }
}
