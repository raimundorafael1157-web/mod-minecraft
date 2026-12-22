package br.modminecraft.client.screen.rpg;

import br.modminecraft.ModMinecraft;
import br.modminecraft.campaign.Campaign;
import br.modminecraft.campaign.Quest;
import br.modminecraft.campaign.QuestLog;
import br.modminecraft.network.CampaignPacket;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.network.QuestLogPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

/** Diário do jogador como o servidor informou. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class ClientCampaign {
    private static final QuestLogPacket EMPTY = new QuestLogPacket(new QuestLog(), Map.of(), false);
    private static QuestLogPacket latest = EMPTY;

    private ClientCampaign() {}

    public static void onSync(QuestLogPacket packet) {
        latest = packet;
    }

    public static void onHost(String place) {
        Minecraft.getInstance().setScreen(new DialogueScreen(place));
    }

    static QuestLog log() {
        return latest.log();
    }

    static Map<String, BlockPos> places() {
        return latest.places();
    }

    static boolean canReturn() {
        return latest.canReturn();
    }

    static void send(Campaign.Request request, String id) {
        ModNetwork.sendToServer(new CampaignPacket(request, id));
    }

    static MutableComponent text(Quest quest, String part) {
        return ScrollBase.text("quest." + quest.id() + "." + part);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        latest = EMPTY;
    }
}
