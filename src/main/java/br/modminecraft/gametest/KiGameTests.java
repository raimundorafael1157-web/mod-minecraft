package br.modminecraft.gametest;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.AppearanceStore;
import br.modminecraft.appearance.HairFit;
import br.modminecraft.appearance.Race;
import br.modminecraft.appearance.SkinSource;
import br.modminecraft.input.CombatAction;
import br.modminecraft.rpg.Attribute;
import br.modminecraft.rpg.Sheet;
import br.modminecraft.rpg.SheetStore;
import br.modminecraft.transformation.SaiyanForm;
import br.modminecraft.transformation.Transformation;
import br.modminecraft.transformation.TransformationManager;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.math.BigInteger;
import java.util.Random;

/** Carga de Ki no servidor. */
@GameTestHolder(ModMinecraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KiGameTests {
    private static final String EMPTY = "empty";
    private static final int HALF = Transformation.FULL / 2;

    private KiGameTests() {}

    /** Jogador com Espírito 10 e meia reserva: ganha 0,46 de Ki por tick. */
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = DuelGameTests.player(helper);
        prepare(player);
        return player;
    }

    private static void prepare(ServerPlayer player) {
        Sheet sheet = new Sheet();
        sheet.set(Attribute.ESPIRITO, BigInteger.TEN, BigInteger.ZERO, 0);
        SheetStore.set(player, sheet);
        TransformationManager.setReserve(player, HALF);
    }

    private static void assertReserve(GameTestHelper helper, ServerPlayer player, int expected, String when) {
        helper.assertTrue(TransformationManager.reserveOf(player) == expected, when + ": " + TransformationManager.reserveOf(player));
    }

    @GameTest(template = EMPTY)
    public static void twoSecondsOfChargeGiveWhatTheDesignSays(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.runAfterDelay(5, () -> {
            assertReserve(helper, player, HALF, "encheu sozinho");
            helper.assertTrue(TransformationManager.startCharge(player), "recusou a carga");
            helper.assertTrue(!TransformationManager.startCharge(player), "aceitou duas cargas");
        });
        helper.runAfterDelay(45, () -> {
            TransformationManager.stopCharge(player);
            assertReserve(helper, player, HALF + 18_400, "2 segundos");
        });
        helper.runAfterDelay(55, () -> {
            assertReserve(helper, player, HALF + 18_400, "depois de soltar");
            player.server.getPlayerList().remove(player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void hitInterruptsOnTheSameTick(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setInvulnerable(false);
        player.invulnerableTime = 0;
        TransformationManager.startCharge(player);
        int[] before = new int[1];
        helper.runAfterDelay(70, () -> {
            // Depois da proteção de quem acabou de entrar.
            before[0] = TransformationManager.reserveOf(player);
            helper.assertTrue(player.hurt(player.damageSources().generic(), 1), "o golpe não valeu");
            helper.assertTrue(!TransformationManager.isCharging(player), "continuou carregando");
            helper.assertTrue(!TransformationManager.startCharge(player), "recomeçou na hora");
        });
        helper.runAfterDelay(75, () -> {
            assertReserve(helper, player, before[0], "ganhou depois do golpe");
            helper.assertTrue(!TransformationManager.startCharge(player), "recomeçou cedo");
        });
        helper.runAfterDelay(83, () -> {
            helper.assertTrue(TransformationManager.startCharge(player), "não recomeçou");
            player.server.getPlayerList().remove(player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void fullReserveEndsTheCharge(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        TransformationManager.setReserve(player, Transformation.FULL - 1000);
        TransformationManager.startCharge(player);
        helper.runAfterDelay(6, () -> {
            assertReserve(helper, player, Transformation.FULL, "cheio");
            helper.assertTrue(!TransformationManager.isCharging(player), "não terminou");
            player.server.getPlayerList().remove(player);
            helper.succeed();
        });
    }

    /** Trocar de forma não recupera nada, desistir não custa nada, e sair guarda o que sobrou. */
    @GameTest(template = EMPTY)
    public static void changingFormNeverRefills(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        AppearanceStore.set(player, new Appearance(Race.SAIYAN, SkinSource.ACCOUNT, HairFit.STANDARD, false));
        TransformationManager.setReserve(player, HALF);
        TransformationManager.raise(player);
        helper.runAfterDelay(8, () -> TransformationManager.relax(player));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(TransformationManager.formOf(player) == SaiyanForm.BASE, "transformou depois de desistir");
            assertReserve(helper, player, HALF, "desistir custou");
            TransformationManager.raise(player);
        });
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(TransformationManager.formOf(player) == SaiyanForm.SSJ, "não transformou");
            int left = TransformationManager.reserveOf(player);
            helper.assertTrue(left < HALF, "a forma não gastou");
            TransformationManager.relax(player);
            helper.assertTrue(TransformationManager.formOf(player) == SaiyanForm.BASE, "não voltou à base");
            assertReserve(helper, player, left, "voltar à base encheu");
            player.server.getPlayerList().remove(player);
            assertReserve(helper, player, left, "depois de sair");
            helper.succeed();
        });
    }

    /** No duelo, defender e apanhar encerram a carga, e ela não deixa atacar. */
    @GameTest(template = EMPTY, timeoutTicks = 2400)
    public static void duelRulesEndTheCharge(GameTestHelper helper) {
        SimulatedDuelist duelist = new SimulatedDuelist(helper, SimulatedDuelist.Skill.GOOD, new Random(3));
        prepare(duelist.player());
        duelist.start(helper);
        helper.assertTrue(!TransformationManager.startCharge(duelist.player()), "carregou antes da luta");
        helper.succeedWhen(() -> {
            var session = br.modminecraft.duel.DuelManager.get(duelist.player());
            helper.assertTrue(session.match().acceptsInput(), "contagem");
            ServerPlayer player = duelist.player();
            helper.assertTrue(TransformationManager.startCharge(player), "recusou na luta");
            int attacks = session.match().player().attackSerial();
            session.onAction(CombatAction.ATTACK, true, 0, 0);
            session.onAction(CombatAction.ATTACK, false, 0, 0);
            helper.assertTrue(session.match().player().attackSerial() == attacks, "atacou carregando");
            session.onAction(CombatAction.GUARD, true, 0, 0);
            helper.assertTrue(!session.canCharge(), "defende e carrega");
            duelist.close();
        });
    }
}
