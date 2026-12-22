package br.modminecraft.network;

import br.modminecraft.client.KiHud;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Ki do próprio jogador; ninguém recebe o dos outros. */
public record KiPacket(int ki) {
    void write(FriendlyByteBuf buf) {
        buf.writeVarInt(ki);
    }

    static KiPacket read(FriendlyByteBuf buf) {
        return new KiPacket(buf.readVarInt());
    }

    void handle(NetworkEvent.Context context) {
        KiHud.onKi(ki);
    }
}
