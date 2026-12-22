package br.modminecraft.network;

import br.modminecraft.client.appearance.ClientAppearance;
import br.modminecraft.transformation.SaiyanForm;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;

/** Forma atual de um jogador, para ele e para quem o vê. */
public record FormPacket(UUID player, SaiyanForm form) {
    void write(FriendlyByteBuf buf) {
        buf.writeUUID(player);
        buf.writeEnum(form);
    }

    static FormPacket read(FriendlyByteBuf buf) {
        return new FormPacket(buf.readUUID(), buf.readEnum(SaiyanForm.class));
    }

    void handle(NetworkEvent.Context context) {
        ClientAppearance.onForm(player, form);
    }
}
