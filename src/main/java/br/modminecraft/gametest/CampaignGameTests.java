package br.modminecraft.gametest;

import br.modminecraft.ModMinecraft;
import br.modminecraft.campaign.Campaign;
import br.modminecraft.campaign.Campaign.Request;
import br.modminecraft.campaign.Places;
import br.modminecraft.campaign.Quest;
import br.modminecraft.campaign.QuestBook;
import br.modminecraft.campaign.QuestEvent;
import br.modminecraft.campaign.QuestLog;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.entity.MasterEntity;
import br.modminecraft.rpg.SheetStore;
import br.modminecraft.world.Landmarks;
import br.modminecraft.world.ModDimensions;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.math.BigInteger;
import java.util.List;
import java.util.Random;

/** A campanha jogada de verdade: conversa, provas contra o rival, prêmio e viagem. */
@GameTestHolder(ModMinecraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CampaignGameTests {
    private static final String EMPTY = "empty";
    private static final int LONG = 60000;

    private CampaignGameTests() {}

    private static void assertTp(GameTestHelper helper, ServerPlayer player, int expected, String when) {
        helper.assertTrue(SheetStore.get(player).tp().equals(BigInteger.valueOf(expected)), when + ": " + SheetStore.get(player).tp() + " TP");
    }

    private static List<Quest> of(Quest.Category... categories) {
        return QuestBook.all().stream().filter(quest -> List.of(categories).contains(quest.category())).toList();
    }

    /** Vai da primeira à última missão da história, sem transformação e sem gastar nada. */
    @GameTest(template = EMPTY, timeoutTicks = LONG)
    public static void wholeStoryCanBeFinishedInBase(GameTestHelper helper) {
        SimulatedDuelist duelist = new SimulatedDuelist(helper, SimulatedDuelist.Skill.GOOD, new Random(9));
        play(helper, duelist, of(Quest.Category.STORY), 0, 0);
    }

    private static void play(GameTestHelper helper, SimulatedDuelist duelist, List<Quest> quests, int index, int paid) {
        ServerPlayer player = duelist.player();
        if (index == quests.size()) {
            assertTp(helper, player, 900, "história completa");
            Campaign.handle(player, Request.RETURN, "");
            helper.assertTrue(player.level() == helper.getLevel(), "a volta não levou à origem");
            duelist.leave();
            helper.succeed();
            return;
        }
        Quest quest = quests.get(index);
        String route = Places.routeTo(quest.place());
        Campaign.handle(player, Request.TRAVEL, route);
        player.hasChangedDimension();
        Places.Place place = Places.find(quest.place());
        if (!route.equals(quest.place())) {
            ServerLevel room = player.server.getLevel(place.dimension());
            player.teleportTo(room, place.visitor().getX() + 0.5, place.visitor().getY(), place.visitor().getZ() + 0.5, 180, 0);
            player.hasChangedDimension();
        }
        helper.assertTrue(player.level().dimension() == place.dimension() && player.blockPosition().closerThan(place.visitor(), 1.5),
                quest.id() + ": chegou em " + player.position());
        Campaign.handle(player, Request.ACCEPT, quest.id());
        int total = paid + quest.tp();
        if (quest.event() == QuestEvent.INSPECT) {
            helper.assertTrue(click(player, place.interact()), quest.id() + ": o objeto não respondeu");
            next(helper, duelist, quests, index, total);
            return;
        }
        Campaign.handle(player, Request.START, quest.id());
        helper.assertTrue(DuelManager.get(player) != null, quest.id() + ": a prova não começou");
        duelist.aimFor(quest.event());
        duelist.follow();
        fight(helper, duelist, quests, index, total);
    }

    private static void fight(GameTestHelper helper, SimulatedDuelist duelist, List<Quest> quests, int index, int total) {
        ServerPlayer player = duelist.player();
        var session = DuelManager.get(player);
        if (session == null) {
            next(helper, duelist, quests, index, total);
            return;
        }
        if (session.match().phase() == DuelMatch.Phase.RESULTS) {
            if (Campaign.log(player).state(quests.get(index)) == QuestLog.State.DONE) {
                DuelManager.leave(player);
                next(helper, duelist, quests, index, total);
                return;
            }
            // Perdeu a prova: tenta de novo, sem custo.
            session.requestRematch();
            duelist.arrive();
        }
        duelist.tick();
        helper.runAfterDelay(1, () -> fight(helper, duelist, quests, index, total));
    }

    private static void next(GameTestHelper helper, SimulatedDuelist duelist, List<Quest> quests, int index, int total) {
        ServerPlayer player = duelist.player();
        player.hasChangedDimension();
        Quest quest = quests.get(index);
        helper.assertTrue(Campaign.log(player).state(quest) == QuestLog.State.DONE, quest.id() + " não foi concluída");
        assertTp(helper, player, total, "depois de " + quest.id());
        com.mojang.logging.LogUtils.getLogger().info("CAMPANHA {} em {}", quest.id(), helper.getTick());
        helper.runAfterDelay(1, () -> play(helper, duelist, quests, index + 1, total));
    }

    private static boolean click(ServerPlayer player, BlockPos pos) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(pos));
        return ForgeHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)).isCanceled();
    }

    /** Aceitar e começar exigem estar com o anfitrião; missão trancada, local trancado e objeto distante não respondem. */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void serverRefusesShortcuts(GameTestHelper helper) {
        ServerPlayer player = DuelGameTests.player(helper);
        Vec3 home = player.position();
        Campaign.handle(player, Request.ACCEPT, "s01");
        helper.assertTrue(Campaign.log(player).accepted().isEmpty(), "aceitou de longe");
        Campaign.handle(player, Request.TRAVEL, "kame");
        Campaign.handle(player, Request.TRAVEL, "nada");
        helper.assertTrue(player.position().equals(home), "viajou para um local não revelado");
        Campaign.handle(player, Request.TRAVEL, "iram");
        player.hasChangedDimension();
        Campaign.handle(player, Request.ACCEPT, "s02");
        Campaign.handle(player, Request.START, "s01");
        helper.assertTrue(Campaign.log(player).accepted().isEmpty() && DuelManager.get(player) == null, "pulou etapas");
        BlockPos host = Places.find("iram").foot();
        helper.assertTrue(click(player, host.below()), "o ponto de conversa não respondeu");
        helper.assertTrue(!click(player, host.offset(3, -1, 0)), "o chão comum virou conversa");
        Campaign.handle(player, Request.ACCEPT, "s01");
        Campaign.handle(player, Request.ACCEPT, "s01");
        helper.assertTrue(Campaign.log(player).tracked().equals("s01"), "não acompanhou a primeira missão");
        Campaign.handle(player, Request.RETURN, "");
        player.hasChangedDimension();
        helper.assertTrue(player.level() == helper.getLevel() && player.position().distanceTo(home) < 0.01, "voltou para " + player.position());
        assertTp(helper, player, 0, "sem cumprir nada");
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    /** Sair no meio guarda os gestos já feitos, inclusive depois de gravar e ler o jogador. */
    @GameTest(template = EMPTY, timeoutTicks = LONG)
    public static void progressSurvivesLeavingAndSaving(GameTestHelper helper) {
        SimulatedDuelist duelist = new SimulatedDuelist(helper, SimulatedDuelist.Skill.GOOD, new Random(4));
        ServerPlayer player = duelist.player();
        Campaign.handle(player, Request.TRAVEL, "iram");
        player.hasChangedDimension();
        Campaign.handle(player, Request.ACCEPT, "s01");
        Campaign.handle(player, Request.START, "s01");
        duelist.aimFor(QuestEvent.GUARD);
        duelist.follow();
        untilFirstGuard(helper, duelist);
    }

    private static void untilFirstGuard(GameTestHelper helper, SimulatedDuelist duelist) {
        ServerPlayer player = duelist.player();
        Quest quest = QuestBook.get("s01");
        if (Campaign.log(player).count(quest) == 0) {
            duelist.tick();
            helper.runAfterDelay(1, () -> untilFirstGuard(helper, duelist));
            return;
        }
        DuelManager.leave(player);
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        player.getPersistentData().remove("PlayerPersisted");
        helper.assertTrue(Campaign.log(player).accepted().isEmpty(), "o diário não estava nos dados do jogador");
        player.load(saved);
        helper.assertTrue(Campaign.log(player).count(quest) == 1, "progresso: " + Campaign.log(player).count(quest));
        assertTp(helper, player, 0, "antes de completar");
        duelist.close();
        helper.succeed();
    }

    /** Iram nasce com o Salão, uma vez só, no ponto dele. */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void iramIsHome(GameTestHelper helper) {
        ServerLevel terra = helper.getLevel().getServer().getLevel(ModDimensions.TERRA);
        BlockPos foot = Places.find("iram").foot();
        helper.assertTrue(foot.equals(Landmarks.all().get("iram").offset(0, 1, -9)), "ponto de Iram em " + foot);
        terra.setChunkForced(foot.getX() >> 4, foot.getZ() >> 4, true);
        helper.succeedWhen(() -> {
            List<MasterEntity> masters = terra.getEntitiesOfClass(MasterEntity.class, new AABB(foot).inflate(12));
            helper.assertTrue(masters.size() == 1 && masters.get(0).position().distanceTo(Vec3.atBottomCenterOf(foot)) < 0.2, "mestres: " + masters);
            terra.setChunkForced(foot.getX() >> 4, foot.getZ() >> 4, false);
        });
    }
}
