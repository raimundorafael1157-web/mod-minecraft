package br.modminecraft.rpg;

import br.modminecraft.ModMinecraft;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.network.SheetPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.math.BigInteger;
import java.util.Map;
import java.util.WeakHashMap;

/** Guarda a ficha nos dados do jogador, inclusive depois da morte, e decide as compras. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class SheetStore {
    /** Limite só de segurança para gravação e rede; não é regra do jogo. */
    public static final int MAX_DIGITS = 1000;
    private static final String TAG = "modminecraft_ficha";
    private static final int VERSION = 1;
    /** Última compra atendida em cada conexão; quem entra de novo recomeça do zero. */
    private static final Map<Object, Integer> LAST_REQUEST = new WeakHashMap<>();

    public enum Result { NONE, BOUGHT, NO_TP, IN_DUEL }

    private SheetStore() {}

    public static Sheet get(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(TAG);
        Sheet sheet = new Sheet();
        sheet.setTp(number(tag, "tp"));
        for (Attribute attribute : Attribute.values()) {
            CompoundTag entry = tag.getCompound(attribute.id());
            sheet.set(attribute, number(entry, "comprados"), number(entry, "pratica"), entry.getInt("xp"));
        }
        return sheet;
    }

    public static void set(ServerPlayer player, Sheet sheet) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("versao", VERSION);
        tag.putString("tp", sheet.tp().toString());
        for (Attribute attribute : Attribute.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("comprados", sheet.bought(attribute).toString());
            entry.putString("pratica", sheet.practiced(attribute).toString());
            entry.putInt("xp", sheet.xp(attribute));
            tag.put(attribute.id(), entry);
        }
        CompoundTag data = player.getPersistentData();
        CompoundTag kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        kept.put(TAG, tag);
        data.put(Player.PERSISTED_NBT_TAG, kept);
    }

    /** Texto ausente ou estragado vale zero, em vez de impedir a entrada no mundo. */
    private static BigInteger number(CompoundTag tag, String key) {
        String text = tag.getString(key);
        return text.length() <= MAX_DIGITS && text.matches("[0-9]+") ? new BigInteger(text) : BigInteger.ZERO;
    }

    /**
     * Compra um ponto.
     *
     * @param sequence número do toque nesta conexão; um número já atendido é entrega repetida e não compra de novo
     */
    public static Result buy(ServerPlayer player, Attribute attribute, int sequence) {
        if (sequence <= LAST_REQUEST.getOrDefault(player.connection, 0)) {
            return Result.NONE;
        }
        LAST_REQUEST.put(player.connection, sequence);
        Result result = Result.IN_DUEL;
        if (DuelManager.get(player) == null) {
            Sheet sheet = get(player);
            result = sheet.buy(attribute) ? Result.BOUGHT : Result.NO_TP;
            if (result == Result.BOUGHT) {
                set(player, sheet);
            }
        }
        send(player, result);
        return result;
    }

    /** Prêmio em TP; quem chama garante que é pago uma vez só. */
    public static void reward(ServerPlayer player, int tp) {
        Sheet sheet = get(player);
        sheet.setTp(sheet.tp().add(BigInteger.valueOf(tp)));
        set(player, sheet);
        send(player, Result.NONE);
    }

    public static void send(ServerPlayer player, Result result) {
        ModNetwork.send(player, SheetPacket.of(get(player), result));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player, Result.NONE);
        }
    }
}
