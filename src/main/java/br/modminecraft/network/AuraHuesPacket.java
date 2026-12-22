package br.modminecraft.network;

import br.modminecraft.transformation.AuraHues;
import br.modminecraft.transformation.TransformationManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Cores de aura escolhidas pelo jogador; o servidor confere e mostra aos outros. */
public record AuraHuesPacket(int[] hues) {
    void write(FriendlyByteBuf buf) {
        buf.writeVarIntArray(hues);
    }

    static AuraHuesPacket read(FriendlyByteBuf buf) {
        return new AuraHuesPacket(buf.readVarIntArray(AuraHues.COUNT));
    }

    void handle(NetworkEvent.Context context) {
        if (context.getSender() != null && !context.getSender().hasDisconnected()) {
            TransformationManager.setHues(context.getSender(), hues);
        }
    }
}
