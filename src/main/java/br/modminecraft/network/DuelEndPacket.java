package br.modminecraft.network;

import br.modminecraft.client.duel.ClientDuel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** O duelo acabou e o jogador já voltou à origem. */
public record DuelEndPacket() {
    void write(FriendlyByteBuf buf) {}

    static DuelEndPacket read(FriendlyByteBuf buf) {
        return new DuelEndPacket();
    }

    void handle(NetworkEvent.Context context) {
        ClientDuel.onEnd();
    }
}
