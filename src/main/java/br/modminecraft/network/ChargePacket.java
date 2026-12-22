package br.modminecraft.network;

import br.modminecraft.transformation.TransformationManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Botão da carga de Ki apertado ou solto. O ganho é todo do servidor. */
public record ChargePacket(boolean held) {
    void write(FriendlyByteBuf buf) {
        buf.writeBoolean(held);
    }

    static ChargePacket read(FriendlyByteBuf buf) {
        return new ChargePacket(buf.readBoolean());
    }

    void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || player.hasDisconnected()) {
            return;
        }
        if (held) {
            TransformationManager.startCharge(player);
        } else {
            TransformationManager.stopCharge(player);
        }
    }
}
