package br.modminecraft.gametest;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.AppearanceStore;
import br.modminecraft.appearance.HairFit;
import br.modminecraft.appearance.Race;
import br.modminecraft.appearance.SkinSource;
import br.modminecraft.duel.DuelManager;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

/** A aparência escolhida sobrevive a morte, gravação e duelo. */
@GameTestHolder(ModMinecraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AppearanceGameTests {
    private static final String EMPTY = "empty";
    private static final Appearance SAIYAN = new Appearance(Race.SAIYAN, SkinSource.MOD, HairFit.HIGH, true);

    private AppearanceGameTests() {}

    private static void assertSaiyan(GameTestHelper helper, ServerPlayer player, String when) {
        helper.assertTrue(AppearanceStore.get(player).equals(Optional.of(SAIYAN)), when + ": " + AppearanceStore.get(player));
    }

    @GameTest(template = EMPTY)
    public static void appearanceSurvivesDeathAndSaving(GameTestHelper helper) {
        ServerPlayer player = DuelGameTests.player(helper);
        helper.assertTrue(AppearanceStore.get(player).isEmpty(), "começou com aparência");
        AppearanceStore.set(player, SAIYAN);
        ServerPlayer reborn = player.server.getPlayerList().respawn(player, false);
        assertSaiyan(helper, reborn, "depois da morte");
        CompoundTag saved = reborn.saveWithoutId(new CompoundTag());
        AppearanceStore.set(reborn, Appearance.HUMAN);
        reborn.load(saved);
        assertSaiyan(helper, reborn, "depois de gravar e ler");
        reborn.server.getPlayerList().remove(reborn);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void appearanceSurvivesDuel(GameTestHelper helper) {
        ServerPlayer player = DuelGameTests.player(helper);
        AppearanceStore.set(player, SAIYAN);
        DuelManager.start(player);
        player.hasChangedDimension();
        assertSaiyan(helper, player, "na arena");
        helper.runAfterDelay(5, () -> {
            DuelManager.leave(player);
            assertSaiyan(helper, player, "na volta");
            player.server.getPlayerList().remove(player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void unknownSavedValuesFallBackToHuman(GameTestHelper helper) {
        ServerPlayer player = DuelGameTests.player(helper);
        AppearanceStore.set(player, SAIYAN);
        player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound("modminecraft_appearance").putString("race", "NAMEKIAN");
        helper.assertTrue(AppearanceStore.get(player).equals(Optional.of(Appearance.HUMAN)), "raça desconhecida aceita");
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }
}
