package br.modminecraft.network;

import br.modminecraft.transformation.TransformationManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Pedido de subir uma forma ou voltar à base. O servidor decide se vale. */
public record TransformPacket(boolean toBase) {
    private static final int INTERVAL_TICKS = 4;
    /** Usado só na thread do servidor. */
    private static final RequestLimiter<ServerPlayer> REQUESTS = new RequestLimiter<>(INTERVAL_TICKS);

    void write(FriendlyByteBuf buf) {
        buf.writeBoolean(toBase);
    }

    static TransformPacket read(FriendlyByteBuf buf) {
        return new TransformPacket(buf.readBoolean());
    }

    void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || player.hasDisconnected() || !REQUESTS.allow(player, player.server.getTickCount())) {
            return;
        }
        if (toBase) {
            TransformationManager.release(player);
        } else {
            TransformationManager.raise(player);
        }
    }
}
