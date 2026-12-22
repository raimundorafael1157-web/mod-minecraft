package br.modminecraft.duel;

import br.modminecraft.campaign.Trial;
import br.modminecraft.network.DuelEndPacket;
import br.modminecraft.network.ModNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Duelos ativos no servidor, no máximo um por jogador. */
public final class DuelManager {
    public enum StartResult { STARTED, ALREADY_DUELING, NOT_ALLOWED, ARENA_MISSING }

    private static final Map<UUID, DuelSession> SESSIONS = new HashMap<>();

    private DuelManager() {}

    public static StartResult start(ServerPlayer player) {
        return start(player, null);
    }

    static StartResult start(ServerPlayer player, @Nullable Trial trial) {
        if (SESSIONS.containsKey(player.getUUID())) {
            return StartResult.ALREADY_DUELING;
        }
        if (player.isSpectator() || !player.isAlive() || player.isSleeping()) {
            return StartResult.NOT_ALLOWED;
        }
        // Sobra de um retorno que não pôde ser concluído: resolver antes de gravar outro por cima.
        if (ReturnPoint.exists(player) && !ReturnPoint.restore(player)) {
            return StartResult.NOT_ALLOWED;
        }
        ServerLevel level = player.server.getLevel(TrainingArena.DIMENSION);
        if (level == null) {
            return StartResult.ARENA_MISSING;
        }
        DuelSession session = new DuelSession(player, new TrainingArena(freeSlot()), level, trial);
        // Registrado antes de começar: o teletransporte de ida já precisa das proteções do duelo.
        SESSIONS.put(player.getUUID(), session);
        session.start();
        if (player.level() != level) {
            // Outro mod impediu a viagem.
            movedAway(player);
            return StartResult.NOT_ALLOWED;
        }
        return StartResult.STARTED;
    }

    private static int freeSlot() {
        int slot = 0;
        while (true) {
            int candidate = slot;
            if (SESSIONS.values().stream().noneMatch(s -> s.arena().slot() == candidate)) {
                return slot;
            }
            slot++;
        }
    }

    /** Encerra ou abandona o duelo e devolve o jogador. Fora de um duelo, serve de saída para quem ficou na arena. */
    public static boolean leave(ServerPlayer player) {
        DuelSession session = SESSIONS.remove(player.getUUID());
        if (session == null) {
            return ReturnPoint.rescue(player);
        }
        session.close();
        ReturnPoint.restore(player);
        ModNetwork.send(player, new DuelEndPacket());
        return true;
    }

    /** O jogador saiu do servidor: o retorno fica gravado e acontece na próxima entrada. */
    static void disconnect(ServerPlayer player) {
        DuelSession session = SESSIONS.get(player.getUUID());
        if (session != null) {
            // Ainda em duelo: o item na mão do cursor volta ao inventário antes da gravação, em vez de cair na arena.
            player.doCloseContainer();
            SESSIONS.remove(player.getUUID());
            session.close();
        }
    }

    /** O jogador foi tirado da arena por outro meio (comando, outro mod): só encerra o duelo. */
    static void movedAway(ServerPlayer player) {
        DuelSession session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            session.close();
            ReturnPoint.restoreState(player);
            ModNetwork.send(player, new DuelEndPacket());
        }
    }

    static void tickAll() {
        List<DuelSession> active = new ArrayList<>(SESSIONS.values());
        for (DuelSession session : active) {
            ServerPlayer player = session.player();
            if (player.level().dimension() != TrainingArena.DIMENSION) {
                movedAway(player);
            } else if (player.isSpectator()) {
                leave(player);
            } else {
                session.tick();
            }
        }
    }

    static void clear() {
        SESSIONS.clear();
    }

    @Nullable
    public static DuelSession get(ServerPlayer player) {
        return SESSIONS.get(player.getUUID());
    }

    static boolean isDueling(@Nullable Entity entity) {
        return entity instanceof ServerPlayer player && SESSIONS.containsKey(player.getUUID());
    }
}
