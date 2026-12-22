package br.modminecraft.gametest;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.AppearanceStore;
import br.modminecraft.appearance.HairFit;
import br.modminecraft.appearance.Race;
import br.modminecraft.appearance.SkinSource;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.transformation.SaiyanForm;
import br.modminecraft.transformation.TransformationManager;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Regras do servidor para as transformações. */
@GameTestHolder(ModMinecraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TransformationGameTests {
    private static final String EMPTY = "empty";
    private static final Appearance SAIYAN = new Appearance(Race.SAIYAN, SkinSource.ACCOUNT, HairFit.STANDARD, false);
    private static final int PREPARED = 22;

    private TransformationGameTests() {}

    private static void assertForm(GameTestHelper helper, ServerPlayer player, SaiyanForm form, String when) {
        helper.assertTrue(TransformationManager.formOf(player) == form, when + ": " + TransformationManager.formOf(player));
    }

    private static ServerPlayer saiyan(GameTestHelper helper) {
        ServerPlayer player = DuelGameTests.player(helper);
        AppearanceStore.set(player, SAIYAN);
        return player;
    }

    @GameTest(template = EMPTY)
    public static void onlySaiyansTransform(GameTestHelper helper) {
        ServerPlayer player = DuelGameTests.player(helper);
        helper.assertTrue(!TransformationManager.raise(player), "sem raça escolhida");
        AppearanceStore.set(player, Appearance.HUMAN);
        helper.assertTrue(!TransformationManager.raise(player), "humano");
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void changingRaceEndsTransformation(GameTestHelper helper) {
        ServerPlayer player = saiyan(helper);
        helper.assertTrue(TransformationManager.raise(player), "recusou o Saiyajin");
        helper.runAfterDelay(PREPARED, () -> {
            assertForm(helper, player, SaiyanForm.SSJ, "depois da preparação");
            AppearanceStore.set(player, Appearance.HUMAN);
            assertForm(helper, player, SaiyanForm.BASE, "depois de virar humano");
            player.server.getPlayerList().remove(player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void deathAndLeavingEndTransformation(GameTestHelper helper) {
        ServerPlayer player = saiyan(helper);
        TransformationManager.raise(player);
        helper.runAfterDelay(PREPARED, () -> {
            assertForm(helper, player, SaiyanForm.SSJ, "antes da morte");
            player.kill();
            assertForm(helper, player, SaiyanForm.BASE, "depois da morte");
            helper.assertTrue(!TransformationManager.raise(player), "transformou morto");
            ServerPlayer reborn = player.server.getPlayerList().respawn(player, false);
            helper.assertTrue(TransformationManager.raise(reborn), "não transforma depois de renascer");
            reborn.server.getPlayerList().remove(reborn);
            assertForm(helper, reborn, SaiyanForm.BASE, "depois de sair");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void formCrossesIntoAndOutOfDuel(GameTestHelper helper) {
        ServerPlayer player = saiyan(helper);
        TransformationManager.raise(player);
        helper.runAfterDelay(PREPARED, () -> {
            DuelManager.start(player);
            player.hasChangedDimension();
            assertForm(helper, player, SaiyanForm.SSJ, "na arena");
            helper.assertTrue(TransformationManager.raise(player), "não sobe de forma no duelo");
            helper.runAfterDelay(PREPARED, () -> {
                assertForm(helper, player, SaiyanForm.SSJ2, "subiu no duelo");
                DuelManager.leave(player);
                assertForm(helper, player, SaiyanForm.SSJ2, "na volta");
                player.server.getPlayerList().remove(player);
                helper.succeed();
            });
        });
    }
}
