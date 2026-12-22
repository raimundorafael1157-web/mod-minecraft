package br.modminecraft.network;

import br.modminecraft.campaign.QuestLog;
import br.modminecraft.client.screen.rpg.ClientCampaign;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.Map;

/**
 * Diário do próprio jogador.
 *
 * @param places    ponto de chegada de cada local que existe neste mundo
 * @param canReturn se há um ponto de partida guardado
 */
public record QuestLogPacket(QuestLog log, Map<String, BlockPos> places, boolean canReturn) {
    void write(FriendlyByteBuf buf) {
        buf.writeMap(log.accepted(), FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeVarInt);
        buf.writeCollection(log.done(), FriendlyByteBuf::writeUtf);
        buf.writeUtf(log.tracked());
        buf.writeMap(places, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeBlockPos);
        buf.writeBoolean(canReturn);
    }

    static QuestLogPacket read(FriendlyByteBuf buf) {
        QuestLog log = QuestLog.restore(buf.readMap(FriendlyByteBuf::readUtf, FriendlyByteBuf::readVarInt),
                buf.readList(FriendlyByteBuf::readUtf), buf.readUtf());
        return new QuestLogPacket(log, buf.readMap(FriendlyByteBuf::readUtf, FriendlyByteBuf::readBlockPos), buf.readBoolean());
    }

    void handle(NetworkEvent.Context context) {
        ClientCampaign.onSync(this);
    }
}
