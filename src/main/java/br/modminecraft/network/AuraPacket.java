package br.modminecraft.network;

import br.modminecraft.client.appearance.ClientAura;
import br.modminecraft.transformation.AuraState;
import br.modminecraft.transformation.SaiyanForm;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;

/**
 * Aura de um jogador, enviada quando muda e a quem passa a vê-lo. Quadros e partículas são contas do cliente.
 *
 * @param sequence cresce a cada mudança; uma mensagem com número menor é antiga
 * @param since    tick do mundo em que a aura acendeu, ou em que apagou
 * @param form     forma que dá a cor
 * @param hue      matiz escolhido, ou -1 para o original
 */
public record AuraPacket(UUID player, int sequence, AuraState state, long since, SaiyanForm form, int hue) {
    void write(FriendlyByteBuf buf) {
        buf.writeUUID(player).writeVarInt(sequence).writeEnum(state).writeVarLong(since).writeEnum(form).writeVarInt(hue);
    }

    static AuraPacket read(FriendlyByteBuf buf) {
        return new AuraPacket(buf.readUUID(), buf.readVarInt(), buf.readEnum(AuraState.class), buf.readVarLong(),
                buf.readEnum(SaiyanForm.class), buf.readVarInt());
    }

    void handle(NetworkEvent.Context context) {
        ClientAura.onPacket(this);
    }
}
