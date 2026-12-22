package br.modminecraft.world;

import br.modminecraft.ModMinecraft;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Endereço de cada marco único da Terra. É escolhido uma vez, a partir da semente, antes de a Terra gerar qualquer pedaço,
 * e fica gravado no mundo: uma versão futura do mod não muda o lugar do que já existe.
 */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class Landmarks extends SavedData {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NAME = "modminecraft_marcos";
    private static final int VERSION = 1;
    /** Passo da procura e alcance máximo, em chunks. */
    private static final int STEP = 4;
    private static final int REACH = 768;
    /** Distância mínima entre dois marcos, em blocos. */
    private static final int MIN_APART = 384;
    /** A leitura acontece nas linhas de execução que geram o mundo; o mapa é sempre trocado inteiro. */
    private static volatile Map<String, BlockPos> current = Map.of();
    private final Map<String, BlockPos> positions = new TreeMap<>();

    private Landmarks() {}

    private static Landmarks load(CompoundTag tag) {
        Landmarks landmarks = new Landmarks();
        CompoundTag saved = tag.getCompound("marcos");
        for (String id : saved.getAllKeys()) {
            landmarks.positions.put(id, BlockPos.of(saved.getLong(id)));
        }
        return landmarks;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag saved = new CompoundTag();
        positions.forEach((id, pos) -> saved.putLong(id, pos.asLong()));
        tag.put("marcos", saved);
        tag.putInt("versao", VERSION);
        return tag;
    }

    /** Todos os marcos com lugar definido no mundo aberto; a posição é o centro do piso. */
    public static Map<String, BlockPos> all() {
        return current;
    }

    @Nullable
    static ChunkPos chunkOf(String id) {
        BlockPos pos = current.get(id);
        return pos == null ? null : new ChunkPos(pos);
    }

    static boolean isNear(int x, int z, int distance) {
        return current.values().stream().anyMatch(pos -> apart(pos, x, z) < distance);
    }

    private static double apart(BlockPos pos, int x, int z) {
        return Math.hypot(pos.getX() - x, pos.getZ() - z);
    }

    @SubscribeEvent
    public static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == ModDimensions.TERRA) {
            Landmarks landmarks = level.getServer().overworld().getDataStorage()
                    .computeIfAbsent(Landmarks::load, Landmarks::new, NAME);
            landmarks.findMissing(level, level.getChunkSource().randomState());
            current = Map.copyOf(landmarks.positions);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        current = Map.of();
    }

    private static final class Search {
        private final LandmarkPlacement placement;
        private final SiteStructure structure;
        @Nullable
        private BlockPos best;
        private int bestSlope = Integer.MAX_VALUE;

        private Search(LandmarkPlacement placement, SiteStructure structure) {
            this.placement = placement;
            this.structure = structure;
        }

        private boolean isDone() {
            return bestSlope <= structure.ground().maxSlope();
        }
    }

    /** Endereços que um mundo novo com outra semente teria; não grava nada. */
    public static Map<String, BlockPos> preview(ServerLevel terra, RandomState random) {
        Landmarks landmarks = new Landmarks();
        landmarks.findMissing(terra, random);
        return landmarks.positions;
    }

    private void findMissing(ServerLevel level, RandomState random) {
        List<Search> searches = new ArrayList<>();
        level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).forEach(set -> {
            if (set.placement() instanceof LandmarkPlacement placement && !placement.atCenter()
                    && !positions.containsKey(placement.landmark())
                    && set.structures().get(0).structure().value() instanceof SiteStructure structure) {
                searches.add(new Search(placement, structure));
            }
        });
        if (searches.isEmpty()) {
            return;
        }
        searches.sort(Comparator.comparing(search -> search.placement.landmark()));
        long start = System.nanoTime();
        List<Search> pending = new ArrayList<>(searches);
        for (int ring = 0; ring <= REACH && !pending.isEmpty(); ring += STEP) {
            for (int side = -ring; side <= ring; side += STEP) {
                look(level, random, searches, pending, side, -ring);
                if (ring > 0) {
                    look(level, random, searches, pending, side, ring);
                }
                if (Math.abs(side) < ring) {
                    look(level, random, searches, pending, -ring, side);
                    look(level, random, searches, pending, ring, side);
                }
            }
            pending.removeIf(Search::isDone);
        }
        for (Search search : searches) {
            if (search.best == null) {
                LOGGER.warn("Sem lugar para {} até {} blocos do centro da Terra", search.placement.landmark(), REACH * 16);
            } else {
                positions.put(search.placement.landmark(), search.best);
            }
        }
        setDirty();
        LOGGER.info("Marcos da Terra em {} ms: {}", (System.nanoTime() - start) / 1_000_000, positions);
    }

    private void look(ServerLevel level, RandomState random, List<Search> all, List<Search> pending, int chunkX, int chunkZ) {
        ChunkPos chunk = new ChunkPos(chunkX, chunkZ);
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        Climate.Sampler sampler = random.sampler();
        Holder<Biome> biome = level.getChunkSource().getGenerator().getBiomeSource()
                .getNoiseBiome(x >> 2, TerrainHeights.SEA_LEVEL >> 2, z >> 2, sampler);
        for (Search search : pending) {
            if (search.isDone() || !search.structure.biomes().contains(biome) || Math.hypot(x, z) < search.placement.minDistance()
                    || !isFree(all, search, x, z)) {
                continue;
            }
            Ground.Fit fit = search.structure.ground().fit(TerrainHeights.of(random), x, z);
            if (fit != null && fit.slope() < search.bestSlope && !wasGenerated(level, chunk)) {
                search.best = new BlockPos(x, fit.level(), z);
                search.bestSlope = fit.slope();
            }
        }
    }

    private boolean isFree(List<Search> searches, Search search, int x, int z) {
        return positions.values().stream().noneMatch(pos -> apart(pos, x, z) < MIN_APART)
                && searches.stream().noneMatch(other -> other != search && other.best != null && apart(other.best, x, z) < MIN_APART);
    }

    /** Marcos de versões futuras não podem cair onde alguém já esteve: lá o mundo não é mais gerado. */
    private static boolean wasGenerated(ServerLevel level, ChunkPos chunk) {
        Path regions = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT)).resolve("region");
        if (!Files.isDirectory(regions)) {
            return false;
        }
        int reach = 8;
        for (int x = chunk.x - reach >> 5; x <= chunk.x + reach >> 5; x++) {
            for (int z = chunk.z - reach >> 5; z <= chunk.z + reach >> 5; z++) {
                if (Files.exists(regions.resolve("r." + x + "." + z + ".mca"))) {
                    return true;
                }
            }
        }
        return false;
    }
}
