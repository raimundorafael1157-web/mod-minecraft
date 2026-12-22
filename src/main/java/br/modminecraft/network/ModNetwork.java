package br.modminecraft.network;

import br.modminecraft.ModMinecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.BiConsumer;
import java.util.function.Function;

/** Canal de rede do mod. O cliente só envia intenções; dano e resultados vêm do servidor. */
public final class ModNetwork {
    private static final String VERSION = "9";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ModMinecraft.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static int nextId;

    private ModNetwork() {}

    public static void register() {
        register(ActionPacket.class, NetworkDirection.PLAY_TO_SERVER, ActionPacket::write, ActionPacket::read, ActionPacket::handle);
        register(DuelRequestPacket.class, NetworkDirection.PLAY_TO_SERVER, DuelRequestPacket::write, DuelRequestPacket::read, DuelRequestPacket::handle);
        register(DuelStatePacket.class, NetworkDirection.PLAY_TO_CLIENT, DuelStatePacket::write, DuelStatePacket::read, DuelStatePacket::handle);
        register(MotionPacket.class, NetworkDirection.PLAY_TO_CLIENT, MotionPacket::write, MotionPacket::read, MotionPacket::handle);
        register(DuelEndPacket.class, NetworkDirection.PLAY_TO_CLIENT, DuelEndPacket::write, DuelEndPacket::read, DuelEndPacket::handle);
        register(AppearanceChoicePacket.class, NetworkDirection.PLAY_TO_SERVER, AppearanceChoicePacket::write, AppearanceChoicePacket::read, AppearanceChoicePacket::handle);
        register(AppearanceSyncPacket.class, NetworkDirection.PLAY_TO_CLIENT, AppearanceSyncPacket::write, AppearanceSyncPacket::read, AppearanceSyncPacket::handle);
        register(TransformPacket.class, NetworkDirection.PLAY_TO_SERVER, TransformPacket::write, TransformPacket::read, TransformPacket::handle);
        register(FormPacket.class, NetworkDirection.PLAY_TO_CLIENT, FormPacket::write, FormPacket::read, FormPacket::handle);
        register(KiPacket.class, NetworkDirection.PLAY_TO_CLIENT, KiPacket::write, KiPacket::read, KiPacket::handle);
        register(SheetPacket.class, NetworkDirection.PLAY_TO_CLIENT, SheetPacket::write, SheetPacket::read, SheetPacket::handle);
        register(BuyPointPacket.class, NetworkDirection.PLAY_TO_SERVER, BuyPointPacket::write, BuyPointPacket::read, BuyPointPacket::handle);
        register(FormChoicePacket.class, NetworkDirection.PLAY_TO_SERVER, FormChoicePacket::write, FormChoicePacket::read, FormChoicePacket::handle);
        register(QuestLogPacket.class, NetworkDirection.PLAY_TO_CLIENT, QuestLogPacket::write, QuestLogPacket::read, QuestLogPacket::handle);
        register(HostPacket.class, NetworkDirection.PLAY_TO_CLIENT, HostPacket::write, HostPacket::read, HostPacket::handle);
        register(CampaignPacket.class, NetworkDirection.PLAY_TO_SERVER, CampaignPacket::write, CampaignPacket::read, CampaignPacket::handle);
        register(ChargePacket.class, NetworkDirection.PLAY_TO_SERVER, ChargePacket::write, ChargePacket::read, ChargePacket::handle);
        register(AuraPacket.class, NetworkDirection.PLAY_TO_CLIENT, AuraPacket::write, AuraPacket::read, AuraPacket::handle);
        register(ImpactPacket.class, NetworkDirection.PLAY_TO_CLIENT, ImpactPacket::write, ImpactPacket::read, ImpactPacket::handle);
        register(AuraHuesPacket.class, NetworkDirection.PLAY_TO_SERVER, AuraHuesPacket::write, AuraHuesPacket::read, AuraHuesPacket::handle);
    }

    private static <T> void register(Class<T> type, NetworkDirection direction, BiConsumer<T, FriendlyByteBuf> writer,
                                     Function<FriendlyByteBuf, T> reader, BiConsumer<T, NetworkEvent.Context> handler) {
        CHANNEL.messageBuilder(type, nextId++, direction).encoder(writer).decoder(reader)
                .consumerMainThread((packet, context) -> handler.accept(packet, context.get())).add();
    }

    public static void send(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    /** Envia ao próprio jogador e a todos que o veem. */
    public static void sendToWatchers(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }
}
