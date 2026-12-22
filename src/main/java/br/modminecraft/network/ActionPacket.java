package br.modminecraft.network;

import br.modminecraft.duel.DuelManager;
import br.modminecraft.duel.DuelSession;
import br.modminecraft.input.CombatAction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Botão de ação pressionado ou solto, com a direção do movimento no momento; cancelado = solto sem querer. */
public record ActionPacket(CombatAction action, boolean pressed, boolean cancelled, float strafe, float forward) {
    void write(FriendlyByteBuf buf) {
        buf.writeEnum(action).writeBoolean(pressed).writeBoolean(cancelled);
        buf.writeFloat(strafe);
        buf.writeFloat(forward);
    }

    static ActionPacket read(FriendlyByteBuf buf) {
        return new ActionPacket(buf.readEnum(CombatAction.class), buf.readBoolean(), buf.readBoolean(), buf.readFloat(), buf.readFloat());
    }

    void handle(NetworkEvent.Context context) {
        DuelSession session = context.getSender() == null ? null : DuelManager.get(context.getSender());
        if (session == null) {
            return;
        }
        if (cancelled) {
            session.onCancel(action);
        } else {
            session.onAction(action, pressed, strafe, forward);
        }
    }
}
