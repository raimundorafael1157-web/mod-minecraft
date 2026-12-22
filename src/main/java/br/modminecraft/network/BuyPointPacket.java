package br.modminecraft.network;

import br.modminecraft.rpg.Attribute;
import br.modminecraft.rpg.SheetStore;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Pedido de um ponto de atributo. Preço e quantidade não são enviados: quem sabe é o servidor. */
public record BuyPointPacket(Attribute attribute, int sequence) {
    void write(FriendlyByteBuf buf) {
        buf.writeEnum(attribute);
        buf.writeVarInt(sequence);
    }

    static BuyPointPacket read(FriendlyByteBuf buf) {
        return new BuyPointPacket(buf.readEnum(Attribute.class), buf.readVarInt());
    }

    void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && !player.hasDisconnected()) {
            SheetStore.buy(player, attribute, sequence);
        }
    }
}
