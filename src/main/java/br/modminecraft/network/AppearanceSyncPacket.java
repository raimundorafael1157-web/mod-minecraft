package br.modminecraft.network;

import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.HairFit;
import br.modminecraft.appearance.Race;
import br.modminecraft.appearance.SkinSource;
import br.modminecraft.client.appearance.ClientAppearance;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.Optional;
import java.util.UUID;

/** Aparência de um jogador; vazia se ele ainda não escolheu. */
public record AppearanceSyncPacket(UUID player, Optional<Appearance> appearance) {
    void write(FriendlyByteBuf buf) {
        buf.writeUUID(player);
        buf.writeOptional(appearance, AppearanceSyncPacket::writeAppearance);
    }

    static AppearanceSyncPacket read(FriendlyByteBuf buf) {
        return new AppearanceSyncPacket(buf.readUUID(), buf.readOptional(AppearanceSyncPacket::readAppearance));
    }

    static void writeAppearance(FriendlyByteBuf buf, Appearance appearance) {
        buf.writeEnum(appearance.race());
        buf.writeEnum(appearance.skin());
        buf.writeEnum(appearance.fit());
        buf.writeBoolean(appearance.tail());
    }

    static Appearance readAppearance(FriendlyByteBuf buf) {
        return new Appearance(buf.readEnum(Race.class), buf.readEnum(SkinSource.class), buf.readEnum(HairFit.class), buf.readBoolean());
    }

    void handle(NetworkEvent.Context context) {
        ClientAppearance.onSync(player, appearance);
    }
}
