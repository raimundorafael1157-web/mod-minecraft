package br.modminecraft.duel;

import br.modminecraft.ModMinecraft;
import br.modminecraft.combat.CombatBalance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/**
 * Arena simples numa dimensão só do mod, para nunca tocar no mundo do jogador. Cada duelo simultâneo
 * usa uma vaga distante das outras.
 */
public record TrainingArena(int slot) {
    public static final ResourceKey<Level> DIMENSION =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation(ModMinecraft.MOD_ID, "training_arena"));
    /** Primeira camada livre acima do gramado (ver dimension/training_arena.json). */
    private static final int FLOOR_Y = 40;
    private static final int SLOT_SPACING = 1024;
    private static final int HALF = CombatBalance.ARENA_SIZE / 2;
    private static final int CEILING_Y = FLOOR_Y + CombatBalance.ARENA_HEIGHT + 4;
    private static final int RING_HALF = 12;
    private static final int PILLAR_OFFSET = HALF + 3;
    private static final int PILLAR_HEIGHT = 9;
    /** Mantém a arena ativa durante o duelo, mesmo com distância de simulação baixa. */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("modminecraft_duel", Comparator.comparingLong(ChunkPos::toLong));
    private static final int TICKET_RADIUS = 4;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final TicketType<Integer> PRELOAD = TicketType.create(ModMinecraft.MOD_ID + ":arena", Integer::compare, 600);
    /** Em chunks a partir do centro: cobre barreiras e pilares. */
    private static final int PRELOAD_RADIUS = 2;

    private int centerX() {
        return slot * SLOT_SPACING;
    }

    public Vec3 playerStart() {
        return new Vec3(centerX(), FLOOR_Y, -CombatBalance.START_DISTANCE / 2);
    }

    public Vec3 rivalStart() {
        return new Vec3(centerX(), FLOOR_Y, CombatBalance.START_DISTANCE / 2);
    }

    /** Volume interno, sem as barreiras. */
    public AABB bounds() {
        return new AABB(centerX() - HALF, FLOOR_Y, -HALF, centerX() + HALF, CEILING_Y, HALF);
    }

    public void keepLoaded(ServerLevel level) {
        level.getChunkSource().addRegionTicket(TICKET, chunk(), TICKET_RADIUS, chunk());
    }

    public void release(ServerLevel level) {
        level.getChunkSource().removeRegionTicket(TICKET, chunk(), TICKET_RADIUS, chunk());
    }

    private ChunkPos chunk() {
        return new ChunkPos(new BlockPos(centerX(), FLOOR_Y, 0));
    }

    /** Pede os chunks em segundo plano, para o primeiro duelo não parar o servidor enquanto os gera. */
    static void preload(MinecraftServer server) {
        ServerLevel level = server.getLevel(DIMENSION);
        if (level != null) {
            TrainingArena arena = new TrainingArena(0);
            level.getChunkSource().addRegionTicket(PRELOAD, new ChunkPos(arena.centerX() >> 4, 0), PRELOAD_RADIUS, arena.slot);
        }
    }

    /** Monta a arena, ou conserta o que faltar e retira o que sobrar; blocos já certos não são tocados. */
    public void ensureBuilt(ServerLevel level) {
        clearInside(level);
        paintFloor(level);
        raisePillars(level);
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        for (int a = -HALF - 1; a <= HALF; a++) {
            for (int y = FLOOR_Y; y < CEILING_Y; y++) {
                set(level, a, y, -HALF - 1, barrier);
                set(level, a, y, HALF, barrier);
                set(level, -HALF - 1, y, a, barrier);
                set(level, HALF, y, a, barrier);
            }
            for (int b = -HALF - 1; b <= HALF; b++) {
                set(level, a, CEILING_Y, b, barrier);
            }
        }
    }

    private void clearInside(ServerLevel level) {
        BlockPos.betweenClosed(centerX() - HALF, FLOOR_Y, -HALF, centerX() + HALF - 1, CEILING_Y - 1, HALF - 1).forEach(pos -> {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
            }
        });
    }

    private void paintFloor(ServerLevel level) {
        for (int x = -HALF; x < HALF; x++) {
            for (int z = -HALF; z < HALF; z++) {
                set(level, x, FLOOR_Y - 1, z, floorAt(x, z).defaultBlockState());
            }
        }
    }

    /**
     * Piso claro e sem bordas desenhadas, para não competir com os lutadores. Em tom de areia ficam a moldura, o centro
     * e as posições iniciais; a linha branca avisa onde fica o limite.
     */
    private static Block floorAt(int x, int z) {
        // Distância em blocos até o centro da arena, que fica na quina entre quatro blocos
        int dx = Math.max(x, -x - 1);
        int dz = Math.max(z, -z - 1);
        int edge = Math.max(dx, dz);
        if (edge >= RING_HALF) {
            return edge == HALF - 1 ? Blocks.WHITE_CONCRETE : Blocks.GRASS_BLOCK;
        }
        boolean frame = edge == RING_HALF - 1;
        boolean center = edge == 2 && dx != dz;
        boolean start = dx == 0 && Math.abs(dz + 0.5 - CombatBalance.START_DISTANCE / 2) < 1;
        return frame || center || start ? Blocks.SMOOTH_SANDSTONE : Blocks.SMOOTH_QUARTZ;
    }

    private void raisePillars(ServerLevel level) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int y = 0; y < PILLAR_HEIGHT; y++) {
                    int radius = y < 2 ? 1 : 0;
                    for (int dx = -radius; dx <= radius; dx++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                            BlockState block = (y < PILLAR_HEIGHT - 1 ? Blocks.QUARTZ_PILLAR : Blocks.QUARTZ_SLAB).defaultBlockState();
                            set(level, sx * PILLAR_OFFSET + dx, FLOOR_Y + y, sz * PILLAR_OFFSET + dz, block);
                        }
                    }
                }
            }
        }
    }

    private void set(ServerLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(centerX() + x, y, z), state, FLAGS);
    }
}
