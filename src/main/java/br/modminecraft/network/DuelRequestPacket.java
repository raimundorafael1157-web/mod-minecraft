package br.modminecraft.network;

import br.modminecraft.duel.DuelCommand;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.duel.DuelSession;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Pedido feito pelos menus. */
public record DuelRequestPacket(Request request) {
    public enum Request { START, LEAVE, REMATCH }

    private static final int START_INTERVAL_TICKS = 20;
    /** Usado só na thread do servidor. */
    private static final RequestLimiter<ServerPlayer> STARTS = new RequestLimiter<>(START_INTERVAL_TICKS);

    void write(FriendlyByteBuf buf) {
        buf.writeEnum(request);
    }

    static DuelRequestPacket read(FriendlyByteBuf buf) {
        return new DuelRequestPacket(buf.readEnum(Request.class));
    }

    void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        // Com o servidor atrasado, o pedido pode ser lido depois de o jogador ter saído
        if (player == null || player.hasDisconnected()) {
            return;
        }
        switch (request) {
            case START -> {
                if (STARTS.allow(player, player.server.getTickCount())) {
                    DuelCommand.begin(player);
                }
            }
            case LEAVE -> DuelManager.leave(player);
            case REMATCH -> {
                DuelSession session = DuelManager.get(player);
                if (session != null) {
                    session.requestRematch();
                }
            }
        }
    }
}
