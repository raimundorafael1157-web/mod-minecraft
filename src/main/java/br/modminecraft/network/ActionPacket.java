package br.modminecraft.network;

import br.modminecraft.duel.DuelManager;
import br.modminecraft.duel.DuelSession;
import br.modminecraft.input.CombatAction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Botão de ação pressionado ou solto, com a direção do movimento no momento. */
public record ActionPacket(CombatAction action, boolean pressed, float strafe, float forward) {
    void write(FriendlyByteBuf buf) {
        buf.writeEnum(action).writeBoolean(pressed);
        buf.writeFloat(strafe);
        buf.writeFloat(forward);
    }

    static ActionPacket read(FriendlyByteBuf buf) {
        return new ActionPacket(buf.readEnum(CombatAction.class), buf.readBoolean(), buf.readFloat(), buf.readFloat());
    }

    void handle(NetworkEvent.Context context) {
        DuelSession session = context.getSender() == null ? null : DuelManager.get(context.getSender());
        if (session != null) {
            session.onAction(action, pressed, strafe, forward);
        }
    }
}
