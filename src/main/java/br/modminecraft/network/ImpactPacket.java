package br.modminecraft.network;

import br.modminecraft.client.render.ImpactEffects;
import br.modminecraft.combat.ImpactKind;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

/**
 * Contato confirmado pelo servidor. O cliente só desenha e toca.
 *
 * @param id     único no duelo; repetido, é ignorado
 * @param target entidade atingida
 * @param time   tick do mundo em que aconteceu
 * @param normal para fora da superfície atingida
 * @param ratio  dano efetivo dividido pela vida máxima
 */
public record ImpactPacket(int id, int target, long time, Vec3 point, Vec3 normal, ImpactKind kind, float ratio) {
    void write(FriendlyByteBuf buf) {
        buf.writeVarInt(id).writeVarInt(target).writeVarLong(time);
        vector(buf, point);
        vector(buf, normal);
        buf.writeEnum(kind).writeFloat(ratio);
    }

    static ImpactPacket read(FriendlyByteBuf buf) {
        return new ImpactPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarLong(), vector(buf), vector(buf),
                buf.readEnum(ImpactKind.class), buf.readFloat());
    }

    private static void vector(FriendlyByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x).writeDouble(v.y).writeDouble(v.z);
    }

    private static Vec3 vector(FriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    void handle(NetworkEvent.Context context) {
        ImpactEffects.onImpact(this);
    }
}
