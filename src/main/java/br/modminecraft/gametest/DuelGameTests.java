package br.modminecraft.gametest;

import br.modminecraft.ModMinecraft;
import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.CombatBalance;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.combat.FighterState;
import br.modminecraft.combat.ScriptedMotion;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.duel.DuelSession;
import br.modminecraft.duel.ReturnPoint;
import br.modminecraft.duel.TrainingArena;
import br.modminecraft.entity.RivalEntity;
import br.modminecraft.input.CombatAction;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Testes do duelo dentro do Minecraft, com servidor, arena e entidades reais. Não vão no .jar final. */
@GameTestHolder(ModMinecraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DuelGameTests {
    private static final String EMPTY = "empty";
    private static final int FULL_FIGHT = 6000;

    private DuelGameTests() {}

    private static ServerPlayer player(GameTestHelper helper) {
        // O jogador simulado do Minecraft não tem canal de rede, e o Forge exige um.
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        UUID id = UUID.randomUUID();
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(id, "t" + id.toString().substring(0, 8)));
        // O servidor de testes simula só o chunk do jogador; um servidor real nunca usa menos de 5.
        if (player.server.getPlayerList().getSimulationDistance() != 5) {
            player.server.getPlayerList().setViewDistance(5);
            player.server.getPlayerList().setSimulationDistance(5);
        }
        player.server.getPlayerList().placeNewPlayer(connection, player);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 home = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        player.teleportTo(helper.getLevel(), home.x, home.y, home.z, 37, 12);
        player.getInventory().add(new ItemStack(Items.DIAMOND, 7));
        player.setHealth(13);
        player.getFoodData().setFoodLevel(9);
        player.giveExperiencePoints(50);
        return player;
    }

    private static DuelSession start(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(DuelManager.start(player) == DuelManager.StartResult.STARTED, "o duelo não começou");
        // O jogador de teste não tem cliente para confirmar a troca de dimensão.
        player.hasChangedDimension();
        return DuelManager.get(player);
    }

    private static int rivals(DuelSession session) {
        return session.player().server.getLevel(TrainingArena.DIMENSION)
                .getEntitiesOfClass(RivalEntity.class, session.arena().bounds().inflate(20)).size();
    }

    private static void assertRestored(GameTestHelper helper, ServerPlayer player, Vec3 home) {
        helper.assertTrue(player.level() == helper.getLevel(), "não voltou à dimensão original");
        helper.assertTrue(player.position().distanceTo(home) < 0.01, "não voltou à posição original: " + player.position());
        helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 7, "inventário alterado");
        helper.assertTrue(player.getHealth() == 13 && player.getFoodData().getFoodLevel() == 9, "vida ou fome alteradas");
        helper.assertTrue(player.totalExperience == 50, "experiência alterada");
        helper.assertTrue(!ReturnPoint.exists(player), "registro de retorno não foi apagado");
    }

    private static void finish(GameTestHelper helper, ServerPlayer player) {
        DuelManager.leave(player);
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void startsFightersApartAndRestoresOnLeave(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        DuelSession session = start(helper, player);
        helper.assertTrue(player.level().dimension() == TrainingArena.DIMENSION, "fora da arena");
        helper.assertTrue(Math.abs(player.distanceTo(session.rival()) - CombatBalance.START_DISTANCE) < 0.01, "distância inicial errada");
        helper.assertTrue(DuelManager.start(player) == DuelManager.StartResult.ALREADY_DUELING, "aceitou dois duelos");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(rivals(session) == 1, "adversários: " + rivals(session));
            helper.assertTrue(DuelManager.leave(player), "não abandonou");
            assertRestored(helper, player, home);
            helper.assertTrue(rivals(session) == 0, "o adversário continuou na arena");
            finish(helper, player);
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void canRepeatDuelsWithoutLeftovers(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        repeatDuel(helper, player, home, 5);
    }

    private static void repeatDuel(GameTestHelper helper, ServerPlayer player, Vec3 home, int left) {
        if (left == 0) {
            finish(helper, player);
            return;
        }
        DuelSession session = start(helper, player);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(rivals(session) == 1, "faltando " + left + ": " + rivals(session) + " adversários");
            DuelManager.leave(player);
            assertRestored(helper, player, home);
            repeatDuel(helper, player, home, left - 1);
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = FULL_FIGHT)
    public static void rivalDefeatsIdlePlayerThenRematchIsClean(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        DuelSession session = start(helper, player);
        helper.startSequence().thenWaitUntil(() ->
                helper.assertTrue(session.match().phase() == DuelMatch.Phase.RESULTS, "luta em andamento")
        ).thenExecute(() -> {
            helper.assertTrue(session.match().outcome() == DuelMatch.Outcome.DEFEAT, "resultado: " + session.match().outcome());
            helper.assertTrue(player.isAlive(), "o jogador morreu de verdade");
            helper.assertTrue(session.requestRematch(), "revanche recusada");
            player.hasChangedDimension();
            helper.assertTrue(rivals(session) == 1, "adversários na revanche: " + rivals(session));
            helper.assertTrue(session.match().player().health() == CombatBalance.MAX_HEALTH, "vida não reiniciou");
            DuelManager.leave(player);
            assertRestored(helper, player, home);
            finish(helper, player);
        });
    }

    /** Joga só pelos mesmos comandos que chegam do controle, até completar os quatro golpes e vencer. */
    @GameTest(template = EMPTY, timeoutTicks = FULL_FIGHT * 3)
    public static void playerCanLandFullComboAndWin(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        DuelSession session = start(helper, player);
        int[] best = {0};
        boolean[] launched = {false};
        helper.onEachTick(() -> {
            if (DuelManager.get(player) != session) {
                return;
            }
            DuelMatch match = session.match();
            if (match.phase() == DuelMatch.Phase.RESULTS && match.outcome() != DuelMatch.Outcome.VICTORY) {
                session.requestRematch();
                player.hasChangedDimension();
                return;
            }
            best[0] = Math.max(best[0], match.playerStats().maxCombo());
            launched[0] |= match.rival().state() == FighterState.LAUNCHED;
            playOneTick(session, player);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(session.match().outcome() == DuelMatch.Outcome.VICTORY, "ainda sem vitória");
            helper.assertTrue(best[0] >= 4 && launched[0], "melhor combo: " + best[0]);
            DuelManager.leave(player);
            player.server.getPlayerList().remove(player);
        });
    }

    private static void playOneTick(DuelSession session, ServerPlayer player) {
        FighterState state = session.match().player().state();
        Vec3 gap = session.rival().position().subtract(player.position());
        if (gap.horizontalDistance() > 0.1) {
            player.setYRot((float) Math.toDegrees(Math.atan2(-gap.x, gap.z)));
        }
        player.setOnGround(true);
        if (gap.horizontalDistance() > 1.8 && !state.isReeling() && state != FighterState.KNOCKED_OUT) {
            Vec3 step = new Vec3(gap.x, 0, gap.z).normalize().scale(0.25);
            player.setPos(player.position().add(step));
        }
        if (gap.horizontalDistance() < 2.6 && player.tickCount % 3 == 0 || state == FighterState.ATTACKING) {
            session.onAction(CombatAction.ATTACK, true, 0, 0);
            session.onAction(CombatAction.ATTACK, false, 0, 0);
        }
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void attacksOutOfReachMiss(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        DuelSession session = start(helper, player);
        helper.runAfterDelay(CombatBalance.COUNTDOWN_TICKS + 1, () -> {
            helper.assertTrue(session.match().acceptsInput(), "a contagem não terminou em 3 segundos");
            session.onAction(CombatAction.ATTACK, true, 0, 0);
            session.onAction(CombatAction.ATTACK, false, 0, 0);
            helper.runAfterDelay(6, () -> {
                helper.assertTrue(session.match().player().attackSerial() == 1, "não atacou");
                helper.assertTrue(session.match().rival().health() == CombatBalance.MAX_HEALTH, "acertou de longe");
                finish(helper, player);
            });
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void scriptedMotionRespectsDistanceAndWalls(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        DuelSession session = start(helper, player);
        RivalEntity rival = session.rival();
        helper.runAfterDelay(40, () -> {
            Vec3 from = rival.position();
            rival.play(ScriptedMotion.slide(new Vec3(1, 0, 0), CombatBalance.DODGE_DISTANCE, CombatBalance.DODGE_TICKS));
            helper.runAfterDelay(6, () -> {
                double moved = rival.position().distanceTo(from);
                helper.assertTrue(Math.abs(moved - CombatBalance.DODGE_DISTANCE) < 0.1, "esquiva de " + moved);
                double wall = session.arena().bounds().maxX;
                rival.teleportTo(wall - 1, from.y, from.z);
                rival.play(ScriptedMotion.launch(new Vec3(1, 0, 0), CombatBalance.LAUNCH_DISTANCE));
                helper.runAfterDelay(12, () -> {
                    helper.assertTrue(rival.getX() < wall, "atravessou a parede");
                    helper.assertTrue(rival.getX() > wall - 1, "não se moveu");
                    finish(helper, player);
                });
            });
        });
    }

    @GameTest(template = EMPTY)
    public static void leavingTheServerMidDuelReturnsOnNextLogin(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        DuelSession session = start(helper, player);
        helper.runAfterDelay(5, () -> {
            ForgeEventFactory.firePlayerLoggedOut(player);
            helper.assertTrue(DuelManager.get(player) == null, "sessão continuou aberta");
            helper.assertTrue(rivals(session) == 0, "o adversário continuou na arena");
            helper.assertTrue(ReturnPoint.exists(player), "retorno não gravado");
            ForgeEventFactory.firePlayerLoggedIn(player);
            assertRestored(helper, player, home);
            finish(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void vanillaDamageAndItemDropsAreBlocked(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        start(helper, player);
        helper.runAfterDelay(5, () -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 1000);
            helper.assertTrue(player.isAlive(), "dano comum matou o jogador");
            player.drop(true);
            helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 7, "item perdido");
            DuelManager.leave(player);
            assertRestored(helper, player, home);
            finish(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void beingTeleportedAwayEndsDuelInPlace(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        start(helper, player);
        helper.runAfterDelay(5, () -> {
            Vec3 elsewhere = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
            player.teleportTo(helper.getLevel(), elsewhere.x, elsewhere.y, elsewhere.z, 0, 0);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(DuelManager.get(player) == null, "duelo continuou");
                helper.assertTrue(player.level() == helper.getLevel(), "foi puxado de volta");
                finish(helper, player);
            });
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void guardHeldDuringCountdownCountsWhenFightStarts(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        DuelSession session = start(helper, player);
        session.onAction(CombatAction.GUARD, true, 0, 0);
        helper.runAfterDelay(CombatBalance.COUNTDOWN_TICKS + 1, () -> {
            helper.assertTrue(session.match().player().state() == FighterState.GUARDING, "defesa ignorada");
            helper.assertTrue(session.match().land(false, AttackType.JAB, true) == br.modminecraft.combat.HitResult.BLOCKED, "não defendeu");
            finish(helper, player);
        });
    }
}
