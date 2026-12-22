package br.modminecraft.network;

import br.modminecraft.client.appearance.ClientAppearance;
import br.modminecraft.transformation.SaiyanForm;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;

/**
 * Forma atual de um jogador, para ele e para quem o vê.
 *
 * @param preparing se está reunindo energia para a próxima
 */
public record FormPacket(UUID player, SaiyanForm form, boolean preparing) {
    void write(FriendlyByteBuf buf) {
        buf.writeUUID(player);
        buf.writeEnum(form);
        buf.writeBoolean(preparing);
    }

    static FormPacket read(FriendlyByteBuf buf) {
        return new FormPacket(buf.readUUID(), buf.readEnum(SaiyanForm.class), buf.readBoolean());
    }

    void handle(NetworkEvent.Context context) {
        ClientAppearance.onForm(player, form, preparing);
    }
}
