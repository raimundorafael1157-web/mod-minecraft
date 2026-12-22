package br.modminecraft.duel;

import br.modminecraft.ModMinecraft;
import br.modminecraft.combat.ScriptedMotion;
import br.modminecraft.entity.RivalEntity;
import br.modminecraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Colisão de quem foi arremessado, no céu do mundo de teste, longe de qualquer terreno. */
@GameTestHolder(ModMinecraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WallCrashGameTests {
    private static final String EMPTY = "empty";
    private static final Vec3 EAST = new Vec3(0.8, 0, 0);

    private WallCrashGameTests() {}

    private static BlockPos sky(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(BlockPos.ZERO);
        return new BlockPos(pos.getX(), 290, pos.getZ());
    }

    private static AABB body(BlockPos feet) {
        return new AABB(-0.3, 0, -0.3, 0.3, 1.8, 0.3).move(Vec3.atBottomCenterOf(feet));
    }

    private static void close(GameTestHelper helper, double expected, double actual, String what) {
        helper.assertTrue(Math.abs(expected - actual) < 0.01, what + ": " + actual + ", deveria ser " + expected);
    }

    /** Parede de um bloco só, na altura do peito; o ponto fica na face atingida. */
    @GameTest(template = EMPTY)
    public static void singleBlockWallIsHit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos feet = sky(helper);
        helper.assertTrue(WallCrash.sweep(level, body(feet), EAST) == null, "bateu no ar");
        level.setBlockAndUpdate(feet.offset(1, 1, 0), Blocks.STONE.defaultBlockState());
        WallCrash.Contact contact = WallCrash.sweep(level, body(feet), EAST);
        helper.assertTrue(contact != null, "atravessou a parede");
        close(helper, feet.getX() + 1, contact.point().x, "face");
        close(helper, -1, contact.normal().x, "normal");
        helper.assertTrue(WallCrash.sweep(level, body(feet), new Vec3(0.3, 0, 0)) == null, "bateu devagar demais");
        level.removeBlock(feet.offset(1, 1, 0), false);
        helper.succeed();
    }

    /** Na quina vale a primeira face; cair no piso devagar não conta. */
    @GameTest(template = EMPTY)
    public static void cornerAndFloor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos feet = sky(helper);
        BlockPos[] blocks = {feet.east(), feet.south(), feet.below()};
        for (BlockPos pos : blocks) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        WallCrash.Contact contact = WallCrash.sweep(level, body(feet), new Vec3(0.8, -0.3, 0.4));
        helper.assertTrue(contact != null && contact.normal().x == -1 && contact.normal().z == 0, "quina: " + contact);
        helper.assertTrue(WallCrash.sweep(level, body(feet), new Vec3(-0.8, -0.35, 0)) == null, "o piso contou como parede");
        for (BlockPos pos : blocks) {
            level.removeBlock(pos, false);
        }
        helper.succeed();
    }

    /** Região não carregada: nada bate e nada é carregado por causa disso. */
    @GameTest(template = EMPTY)
    public static void unloadedRegionIsIgnored(GameTestHelper helper) {
        BlockPos far = sky(helper).offset(200_000, 0, 0);
        helper.assertTrue(WallCrash.sweep(helper.getLevel(), body(far), EAST) == null, "bateu fora do mundo carregado");
        helper.assertTrue(!helper.getLevel().hasChunkAt(far), "carregou a região");
        helper.succeed();
    }

    /** Um corpo de verdade, arremessado contra a parede, bate no caminho e não a atravessa. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void launchReachesTheWall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos feet = sky(helper);
        Iterable<BlockPos> wall = BlockPos.betweenClosed(feet.offset(3, -4, -1), feet.offset(3, 5, 1));
        wall.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        RivalEntity rival = ModEntities.RIVAL.get().create(level);
        rival.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 90, 0);
        level.addFreshEntity(rival);
        ScriptedMotion motion = ScriptedMotion.launch(EAST, 8);
        rival.play(motion);
        WallCrash crash = new WallCrash(rival, motion, 0.1F);
        boolean[] hit = new boolean[1];
        helper.onEachTick(() -> hit[0] |= !hit[0] && !crash.isOver() && crash.tick(level) != null);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(hit[0], "não bateu; parou em " + rival.position());
            helper.assertTrue(rival.getX() < feet.getX() + 3, "atravessou a parede");
            rival.discard();
            wall.forEach(pos -> level.removeBlock(pos, false));
            helper.succeed();
        });
    }
}
