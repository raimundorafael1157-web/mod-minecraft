package br.modminecraft.network;

import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.combat.ScriptedMotion;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

/** Deslocamento imposto ao jogador; o cliente o executa com as colisões normais. */
public record MotionPacket(ScriptedMotion motion) {
    void write(FriendlyByteBuf buf) {
        Vec3 v = motion.velocity();
        buf.writeDouble(v.x).writeDouble(v.y).writeDouble(v.z).writeDouble(motion.gravity());
        buf.writeVarInt(motion.ticks());
    }

    static MotionPacket read(FriendlyByteBuf buf) {
        Vec3 velocity = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        return new MotionPacket(new ScriptedMotion(velocity, buf.readDouble(), buf.readVarInt()));
    }

    void handle(NetworkEvent.Context context) {
        ClientDuel.onMotion(motion);
    }
}
