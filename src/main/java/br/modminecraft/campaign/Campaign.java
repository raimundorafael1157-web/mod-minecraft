package br.modminecraft.campaign;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.AppearanceStore;
import br.modminecraft.appearance.Race;
import br.modminecraft.duel.DuelCommand;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.entity.MasterEntity;
import br.modminecraft.network.HostPacket;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.network.QuestLogPacket;
import br.modminecraft.rpg.SheetStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Regras da campanha no servidor: quem fala com quem, o que é aceito, quando conta e quando paga. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class Campaign {
    public enum Request { ACCEPT, START, TRACK, TRAVEL, RETURN }

    private static final double TALK_RANGE = 6;
    private static final double INSPECT_RANGE = 4;
    private static final double MARKER_RANGE = 24;
    private static final int MARKER_TICKS = 10;

    private Campaign() {}

    static MutableComponent text(Quest quest, String part) {
        return Component.translatable("gui.modminecraft.rpg." + "quest." + quest.id() + "." + part);
    }

    public static QuestLog log(ServerPlayer player) {
        return QuestStore.get(player);
    }

    public static void handle(ServerPlayer player, Request request, String id) {
        QuestLog log = QuestStore.get(player);
        Quest quest = QuestBook.get(id);
        switch (request) {
            case ACCEPT -> {
                if (quest != null && isAt(player, quest.place()) && log.accept(quest)) {
                    QuestStore.set(player, log);
                    player.sendSystemMessage(Component.translatable("message.modminecraft.campaign.accepted", text(quest, "title")));
                    send(player);
                }
            }
            case START -> {
                if (quest != null && isAt(player, quest.place())) {
                    start(player, log, quest);
                }
            }
            case TRACK -> {
                if (quest != null && log.track(quest)) {
                    QuestStore.set(player, log);
                    send(player);
                }
            }
            case TRAVEL -> {
                if (log.isRevealed(id)) {
                    Transport.travel(player, id);
                }
            }
            case RETURN -> Transport.comeBack(player);
        }
    }

    private static void start(ServerPlayer player, QuestLog log, Quest quest) {
        QuestLog.State state = log.state(quest);
        if (quest.event() == QuestEvent.INSPECT || state != QuestLog.State.ACCEPTED && state != QuestLog.State.DONE) {
            return;
        }
        if (quest.saiyan() && AppearanceStore.get(player).map(Appearance::race).orElse(Race.HUMAN) != Race.SAIYAN) {
            player.sendSystemMessage(Component.translatable("message.modminecraft.campaign.needs_form"));
            return;
        }
        boolean practice = state == QuestLog.State.DONE;
        DuelCommand.begin(player, new Trial(player, quest, practice, practice ? 0 : log.count(quest)));
    }

    /** Conta para a missão e, ao completar, paga uma única vez. */
    static void advance(ServerPlayer player, Quest quest, int amount) {
        QuestLog log = QuestStore.get(player);
        if (!log.advance(quest, amount)) {
            QuestStore.set(player, log);
            send(player);
            return;
        }
        QuestStore.set(player, log);
        SheetStore.reward(player, quest.tp());
        player.sendSystemMessage(Component.translatable("message.modminecraft.campaign.done", text(quest, "title"), quest.tp()));
        QuestBook.all().stream().filter(next -> next.category() == Quest.Category.STORY && next.requires().contains(quest.id())).findFirst()
                .ifPresent(next -> {
                    if (log.tracked().isEmpty() && log.track(next)) {
                        QuestStore.set(player, log);
                    }
                    if (!next.place().equals(quest.place())) {
                        player.sendSystemMessage(Component.translatable("message.modminecraft.campaign.route",
                                Component.translatable("gui.modminecraft.rpg." + "place." + next.place())));
                    }
                });
        send(player);
    }

    public static void send(ServerPlayer player) {
        Map<String, BlockPos> places = new HashMap<>();
        for (String id : Places.ids()) {
            Places.Place place = Places.find(id);
            if (place != null) {
                places.put(id, place.visitor());
            }
        }
        ModNetwork.send(player, new QuestLogPacket(QuestStore.get(player), places, Transport.hasReturn(player)));
    }

    @Nullable
    private static Places.Place placeAt(Level level, Vec3 at, double range) {
        for (String id : Places.ids()) {
            Places.Place place = Places.find(id);
            if (place != null && place.dimension() == level.dimension() && place.foot().closerToCenterThan(at, range)) {
                return place;
            }
        }
        return null;
    }

    private static boolean isAt(ServerPlayer player, String id) {
        Places.Place place = placeAt(player.level(), player.position(), TALK_RANGE);
        return place != null && place.id().equals(id) && DuelManager.get(player) == null && player.isAlive() && !player.isSpectator();
    }

    private static boolean talk(ServerPlayer player) {
        Places.Place place = placeAt(player.level(), player.position(), TALK_RANGE);
        if (place == null || DuelManager.get(player) != null) {
            return false;
        }
        send(player);
        ModNetwork.send(player, new HostPacket(place.id()));
        return true;
    }

    /** @return verdadeiro se o toque no objeto cumpriu uma missão */
    static boolean inspect(ServerPlayer player, Places.Place place) {
        Vec3 target = Vec3.atCenterOf(place.interact());
        if (DuelManager.get(player) != null || player.getEyePosition().distanceTo(target) > INSPECT_RANGE || !sees(player, place.interact())) {
            return false;
        }
        QuestLog log = QuestStore.get(player);
        List<Quest> waiting = QuestBook.all().stream().filter(quest -> quest.place().equals(place.id())
                && quest.event() == QuestEvent.INSPECT && log.state(quest) == QuestLog.State.ACCEPTED).toList();
        if (waiting.isEmpty()) {
            return false;
        }
        Quest quest = waiting.stream().filter(candidate -> candidate.id().equals(log.tracked())).findFirst().orElse(waiting.get(0));
        advance(player, quest, 1);
        return true;
    }

    /** Visão livre até o objeto ou até o que está em cima dele. */
    private static boolean sees(ServerPlayer player, BlockPos pos) {
        BlockPos hit = player.level().clip(new ClipContext(player.getEyePosition(), Vec3.atCenterOf(pos), ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, player)).getBlockPos();
        return hit.equals(pos) || hit.equals(pos.above());
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Places.Place place = placeAt(event.getLevel(), Vec3.atCenterOf(event.getPos()), TALK_RANGE);
        if (place == null) {
            return;
        }
        BlockPos pos = event.getPos();
        boolean object = place.interact() != null && (pos.equals(place.interact()) || pos.equals(place.interact().above()));
        boolean host = pos.equals(place.foot()) || pos.equals(place.foot().below());
        if (object && inspect(player, place) || (object || host) && talk(player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player
                && event.getTarget() instanceof MasterEntity && talk(player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** Enquanto os anfitriões não têm aparência, um brilho mostra onde conversar e o que examinar. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.side != LogicalSide.SERVER || event.phase != TickEvent.Phase.END || event.player.tickCount % MARKER_TICKS != 0) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.player;
        Places.Place place = placeAt(player.level(), player.position(), MARKER_RANGE);
        if (place != null) {
            glow(player, Vec3.atCenterOf(place.foot()));
            if (place.interact() != null) {
                glow(player, Vec3.atCenterOf(place.interact()).add(0, 1, 0));
            }
        }
    }

    private static void glow(ServerPlayer player, Vec3 at) {
        player.serverLevel().sendParticles(player, ParticleTypes.WAX_ON, false, at.x, at.y, at.z, 2, 0.25, 0.3, 0.25, 0);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player);
        }
    }
}
