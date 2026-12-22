package br.modminecraft.network;

import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.AppearanceStore;
import br.modminecraft.duel.DuelManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Escolha feita na tela de aparência. O jogador só muda a própria, e fora do duelo. */
public record AppearanceChoicePacket(Appearance appearance) {
    private static final int INTERVAL_TICKS = 10;
    /** Usado só na thread do servidor. */
    private static final RequestLimiter<ServerPlayer> CHANGES = new RequestLimiter<>(INTERVAL_TICKS);

    void write(FriendlyByteBuf buf) {
        AppearanceSyncPacket.writeAppearance(buf, appearance);
    }

    static AppearanceChoicePacket read(FriendlyByteBuf buf) {
        return new AppearanceChoicePacket(AppearanceSyncPacket.readAppearance(buf));
    }

    void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && !player.hasDisconnected() && DuelManager.get(player) == null
                && CHANGES.allow(player, player.server.getTickCount())) {
            AppearanceStore.set(player, appearance);
        }
    }
}
