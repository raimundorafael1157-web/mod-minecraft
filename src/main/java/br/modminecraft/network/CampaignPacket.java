package br.modminecraft.network;

import br.modminecraft.campaign.Campaign;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Pedido do diário ou da conversa. O servidor confere lugar, requisitos e se há duelo. */
public record CampaignPacket(Campaign.Request request, String id) {
    private static final int MAX_ID = 16;
    /** Viagens e provas podem gerar terreno: um clique repetido não pode fazer isso várias vezes. */
    private static final int INTERVAL_TICKS = 5;
    private static final RequestLimiter<ServerPlayer> REQUESTS = new RequestLimiter<>(INTERVAL_TICKS);

    void write(FriendlyByteBuf buf) {
        buf.writeEnum(request);
        buf.writeUtf(id, MAX_ID);
    }

    static CampaignPacket read(FriendlyByteBuf buf) {
        return new CampaignPacket(buf.readEnum(Campaign.Request.class), buf.readUtf(MAX_ID));
    }

    void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && !player.hasDisconnected() && REQUESTS.allow(player, player.server.getTickCount())) {
            Campaign.handle(player, request, id);
        }
    }
}
