package br.modminecraft.gametest;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.AppearanceStore;
import br.modminecraft.appearance.HairFit;
import br.modminecraft.appearance.Race;
import br.modminecraft.appearance.SkinSource;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.rpg.Attribute;
import br.modminecraft.rpg.Sheet;
import br.modminecraft.rpg.SheetStore;
import br.modminecraft.transformation.SaiyanForm;
import br.modminecraft.transformation.TransformationManager;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.math.BigInteger;

/** Compra de pontos e gravação da ficha no servidor. */
@GameTestHolder(ModMinecraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SheetGameTests {
    private static final String EMPTY = "empty";
    private static final BigInteger HUGE = BigInteger.TEN.pow(60);

    private SheetGameTests() {}

    private static ServerPlayer player(GameTestHelper helper, BigInteger tp, BigInteger bought) {
        ServerPlayer player = DuelGameTests.player(helper);
        Sheet sheet = new Sheet();
        sheet.setTp(tp);
        sheet.set(Attribute.FORCA, bought, BigInteger.valueOf(20), 99);
        SheetStore.set(player, sheet);
        return player;
    }

    private static void assertSheet(GameTestHelper helper, ServerPlayer player, BigInteger tp, BigInteger bought, String when) {
        Sheet sheet = SheetStore.get(player);
        helper.assertTrue(sheet.tp().equals(tp) && sheet.bought(Attribute.FORCA).equals(bought),
                when + ": " + sheet.tp() + " TP, " + sheet.bought(Attribute.FORCA) + " comprados");
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void repeatedDeliveryBuysOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper, BigInteger.valueOf(31), BigInteger.TEN);
        SheetStore.buy(player, Attribute.FORCA, 1);
        helper.assertTrue(SheetStore.buy(player, Attribute.FORCA, 1) == SheetStore.Result.NONE, "comprou de novo o mesmo toque");
        assertSheet(helper, player, BigInteger.valueOf(16), BigInteger.valueOf(11), "depois do pacote repetido");
        helper.assertTrue(SheetStore.buy(player, Attribute.FORCA, 2) == SheetStore.Result.BOUGHT, "recusou o segundo toque");
        helper.assertTrue(SheetStore.buy(player, Attribute.FORCA, 3) == SheetStore.Result.NO_TP, "comprou sem saldo");
        assertSheet(helper, player, BigInteger.ZERO, BigInteger.valueOf(12), "no fim");
        leave(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void hugeSheetSurvivesDeathAndSaving(GameTestHelper helper) {
        ServerPlayer player = player(helper, HUGE, HUGE);
        ServerPlayer reborn = player.server.getPlayerList().respawn(player, false);
        assertSheet(helper, reborn, HUGE, HUGE, "depois da morte");
        CompoundTag saved = reborn.saveWithoutId(new CompoundTag());
        SheetStore.set(reborn, new Sheet());
        reborn.load(saved);
        assertSheet(helper, reborn, HUGE, HUGE, "depois de gravar e ler");
        helper.assertTrue(SheetStore.get(reborn).xp(Attribute.FORCA) == 99, "perdeu a experiência que sobrava");
        reborn.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound("modminecraft_ficha").putString("tp", "-5x");
        assertSheet(helper, reborn, BigInteger.ZERO, HUGE, "com o saldo estragado");
        leave(helper, reborn);
    }

    @GameTest(template = EMPTY)
    public static void duelBlocksBuying(GameTestHelper helper) {
        ServerPlayer player = player(helper, BigInteger.valueOf(100), BigInteger.ZERO);
        DuelManager.start(player);
        player.hasChangedDimension();
        helper.assertTrue(SheetStore.buy(player, Attribute.FORCA, 1) == SheetStore.Result.IN_DUEL, "comprou no duelo");
        helper.runAfterDelay(5, () -> {
            DuelManager.leave(player);
            assertSheet(helper, player, BigInteger.valueOf(100), BigInteger.ZERO, "na volta");
            helper.assertTrue(SheetStore.buy(player, Attribute.FORCA, 2) == SheetStore.Result.BOUGHT, "não compra depois do duelo");
            leave(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void formsAreChosenInOrder(GameTestHelper helper) {
        ServerPlayer player = DuelGameTests.player(helper);
        AppearanceStore.set(player, new Appearance(Race.SAIYAN, SkinSource.ACCOUNT, HairFit.STANDARD, false));
        helper.assertTrue(!TransformationManager.choose(player, SaiyanForm.SSJ2), "pulou uma forma");
        helper.assertTrue(TransformationManager.choose(player, SaiyanForm.SSJ), "recusou a seguinte");
        helper.assertTrue(!TransformationManager.choose(player, SaiyanForm.SSJ), "aceitou duas preparações juntas");
        helper.runAfterDelay(22, () -> {
            helper.assertTrue(TransformationManager.formOf(player) == SaiyanForm.SSJ, "não chegou à forma");
            TransformationManager.choose(player, SaiyanForm.BASE);
            helper.assertTrue(TransformationManager.formOf(player) == SaiyanForm.BASE, "não voltou à base");
            leave(helper, player);
        });
    }
}
