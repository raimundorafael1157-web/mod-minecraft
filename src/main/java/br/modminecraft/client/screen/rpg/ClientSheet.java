package br.modminecraft.client.screen.rpg;

import br.modminecraft.ModMinecraft;
import br.modminecraft.network.BuyPointPacket;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.network.SheetPacket;
import br.modminecraft.rpg.Attribute;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** Ficha do jogador como o servidor informou. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class ClientSheet {
    @Nullable
    private static SheetPacket latest;
    private static int sequence;

    private ClientSheet() {}

    public static void onSync(SheetPacket packet) {
        latest = packet;
        ScrollScreen.onResult(packet.result());
    }

    /** @return nulo até o servidor informar */
    @Nullable
    static SheetPacket get() {
        return latest;
    }

    static void buy(Attribute attribute) {
        ModNetwork.sendToServer(new BuyPointPacket(attribute, ++sequence));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        latest = null;
        sequence = 0;
    }
}
