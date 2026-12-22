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

    void write(FriendlyByteBuf buf) {
        buf.writeEnum(request);
    }

    static DuelRequestPacket read(FriendlyByteBuf buf) {
        return new DuelRequestPacket(buf.readEnum(Request.class));
    }

    void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null) {
            return;
        }
        switch (request) {
            case START -> DuelCommand.begin(player);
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
