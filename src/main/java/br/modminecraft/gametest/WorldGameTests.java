package br.modminecraft.gametest;

import br.modminecraft.ModMinecraft;
import br.modminecraft.campaign.Places;
import br.modminecraft.registry.ModBlocks;
import br.modminecraft.world.Landmarks;
import br.modminecraft.world.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Terra e Sala do Tempo geradas de verdade. Não vai no .jar final. */
@GameTestHolder(ModMinecraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldGameTests {
    private static final String EMPTY = "empty";
    private static final int TIMEOUT = 1200;

    private WorldGameTests() {}

    private static ServerLevel terra(GameTestHelper helper) {
        return helper.getLevel().getServer().getLevel(ModDimensions.TERRA);
    }

    @GameTest(template = EMPTY)
    public static void everyLandmarkHasItsOwnPlace(GameTestHelper helper) {
        Set<String> expected = Set.of("capsula", "fogo", "gero", "iram", "kame", "karin", "paozu", "pilaf", "torneio", "uranai", "yamcha");
        assertPlaces(helper, Landmarks.all(), expected);
        ServerLevel level = terra(helper);
        NoiseGeneratorSettings settings = ((NoiseBasedChunkGenerator) level.getChunkSource().getGenerator()).generatorSettings().value();
        for (long seed : new long[]{8282, 1, -77, 123456789}) {
            RandomState random = RandomState.create(settings, level.registryAccess().lookupOrThrow(Registries.NOISE), seed);
            assertPlaces(helper, Landmarks.preview(level, random), expected);
        }
        helper.succeed();
    }

    private static void assertPlaces(GameTestHelper helper, Map<String, BlockPos> found, Set<String> expected) {
        helper.assertTrue(found.keySet().equals(expected), "marcos com lugar: " + found.keySet());
        List<BlockPos> places = new ArrayList<>(found.values());
        for (int a = 0; a < places.size(); a++) {
            for (int b = 0; b < a; b++) {
                double apart = Math.sqrt(places.get(a).distSqr(places.get(b)));
                helper.assertTrue(apart > 300, "marcos perto demais: " + places.get(a) + " e " + places.get(b));
            }
        }
    }

    /** A ilha do Kame existe, está no nível do mar, fechada em cima da parede e apoiada até o fundo. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void kameIslandStandsOnTheSeaFloor(GameTestHelper helper) {
        ServerLevel level = terra(helper);
        BlockPos center = Landmarks.all().get("kame");
        helper.assertTrue(center.getY() == 62, "piso em " + center);
        helper.assertTrue(level.getBlockState(center.offset(7, 7, -4)).is(Blocks.PINK_CONCRETE), "parede ausente");
        helper.assertTrue(level.getBlockState(center.offset(7, 8, -4)).is(Blocks.PINK_CONCRETE), "vão embaixo do telhado");
        for (int y = center.getY() - 1; y > level.getMinBuildHeight(); y--) {
            BlockPos below = new BlockPos(center.getX() + 20, y, center.getZ());
            helper.assertTrue(!level.getBlockState(below).isAir() && level.getFluidState(below).isEmpty(), "buraco embaixo da ilha em " + below);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void karinTowerIsLitAllTheWayUp(GameTestHelper helper) {
        ServerLevel level = terra(helper);
        BlockPos center = Landmarks.all().get("karin");
        for (int up = 7; up <= 91; up += 7) {
            BlockPos beside = center.offset(7, up, 0);
            helper.assertTrue(level.getBlockState(beside).is(Blocks.LIGHT) || !level.getBlockState(beside).isAir(), "sem luz em " + up);
        }
        helper.succeed();
    }

    /** Em todo local da campanha há um ponto de conversa com chão, espaço para quem chega e o objeto a examinar. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void everyPlaceReceivesVisitors(GameTestHelper helper) {
        for (String id : Places.ids()) {
            Places.Place place = Places.find(id);
            helper.assertTrue(place != null, "sem lugar: " + id);
            ServerLevel level = helper.getLevel().getServer().getLevel(place.dimension());
            level.getChunk(place.foot());
            helper.assertTrue(level.getBlockState(place.foot().below()).is(Blocks.GOLD_BLOCK), id + ": sem o ponto dourado em " + place.foot());
            for (BlockPos stand : List.of(place.foot(), place.visitor())) {
                for (int up = 0; up < 2; up++) {
                    double top = level.getBlockState(stand.above(up)).getCollisionShape(level, stand.above(up)).max(Direction.Axis.Y);
                    helper.assertTrue(top < 0.1, id + ": no caminho há " + level.getBlockState(stand.above(up)) + " em " + stand.above(up));
                }
                helper.assertTrue(!level.getBlockState(stand.below()).getCollisionShape(level, stand.below()).isEmpty(), id + ": sem chão");
            }
            helper.assertTrue(place.interact() == null || !level.getBlockState(place.interact()).isAir(), id + ": sem objeto");
        }
        helper.succeed();
    }

    /** Entra pela porta do Templo e volta exatamente para onde estava. */
    @GameTest(template = EMPTY, timeoutTicks = TIMEOUT)
    public static void timeDoorTakesThereAndBack(GameTestHelper helper) {
        ServerPlayer player = DuelGameTests.player(helper);
        ServerLevel level = terra(helper);
        // Mesmos deslocamentos de marco_karin.json: o templo fica 173 blocos acima da torre.
        BlockPos door = Landmarks.all().get("karin").offset(0, 174, -27);
        helper.assertTrue(level.getBlockState(door).is(ModBlocks.TIME_DOOR.get()), "no lugar da porta há " + level.getBlockState(door));
        Vec3 before = Vec3.atBottomCenterOf(door.south(2));
        player.teleportTo(level, before.x, before.y, before.z, 180, 0);
        use(player, level, door);
        ServerLevel room = level.getServer().getLevel(ModDimensions.TIME_ROOM);
        helper.assertTrue(player.level() == room, "não entrou na sala");
        helper.assertTrue(room.noCollision(player), "chegou dentro de um bloco em " + player.position());
        helper.assertTrue(!room.getBlockState(player.blockPosition().below()).isAir(), "chegou sem chão em " + player.position());
        BlockPos exit = player.blockPosition().north(5);
        helper.assertTrue(room.getBlockState(exit).is(ModBlocks.TIME_DOOR.get()), "saída fora do lugar: " + room.getBlockState(exit));
        use(player, room, exit);
        helper.assertTrue(player.level() == level && player.position().distanceTo(before) < 0.01, "voltou para " + player.position());
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    private static void use(ServerPlayer player, ServerLevel level, BlockPos door) {
        level.getBlockState(door).use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(door), Direction.SOUTH, door, false));
    }
}
