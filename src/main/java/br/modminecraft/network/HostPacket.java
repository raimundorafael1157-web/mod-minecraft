package br.modminecraft.network;

import br.modminecraft.client.screen.rpg.ClientCampaign;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Abre a conversa com o anfitrião de um local. */
public record HostPacket(String place) {
    private static final int MAX_ID = 16;

    void write(FriendlyByteBuf buf) {
        buf.writeUtf(place, MAX_ID);
    }

    static HostPacket read(FriendlyByteBuf buf) {
        return new HostPacket(buf.readUtf(MAX_ID));
    }

    void handle(NetworkEvent.Context context) {
        ClientCampaign.onHost(place);
    }
}
