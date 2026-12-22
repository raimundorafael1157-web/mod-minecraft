package br.modminecraft.network;

import br.modminecraft.transformation.SaiyanForm;
import br.modminecraft.transformation.TransformationManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Forma escolhida pelo nome, nas telas. O servidor só aceita a base ou a seguinte à atual. */
public record FormChoicePacket(SaiyanForm form) {
    void write(FriendlyByteBuf buf) {
        buf.writeEnum(form);
    }

    static FormChoicePacket read(FriendlyByteBuf buf) {
        return new FormChoicePacket(buf.readEnum(SaiyanForm.class));
    }

    void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && !player.hasDisconnected()) {
            TransformationManager.choose(player, form);
        }
    }
}
