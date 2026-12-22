package br.modminecraft.appearance;

import br.modminecraft.ModMinecraft;
import br.modminecraft.network.AppearanceSyncPacket;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.transformation.TransformationManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

/** Guarda a aparência nos dados do jogador, inclusive depois da morte, e avisa quem o vê. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class AppearanceStore {
    private static final String TAG = "modminecraft_appearance";

    private AppearanceStore() {}

    /** @return vazio enquanto o jogador não tiver escolhido */
    public static Optional<Appearance> get(ServerPlayer player) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!kept.contains(TAG)) {
            return Optional.empty();
        }
        CompoundTag tag = kept.getCompound(TAG);
        return Optional.of(new Appearance(read(Race.class, tag, "race"), read(SkinSource.class, tag, "skin"),
                read(HairFit.class, tag, "fit"), tag.getBoolean("tail")));
    }

    public static void set(ServerPlayer player, Appearance appearance) {
        CompoundTag tag = new CompoundTag();
        tag.putString("race", appearance.race().name());
        tag.putString("skin", appearance.skin().name());
        tag.putString("fit", appearance.fit().name());
        tag.putBoolean("tail", appearance.tail());
        CompoundTag data = player.getPersistentData();
        CompoundTag kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        kept.put(TAG, tag);
        data.put(Player.PERSISTED_NBT_TAG, kept);
        ModNetwork.sendToWatchers(player, new AppearanceSyncPacket(player.getUUID(), Optional.of(appearance)));
        if (!appearance.canTransform()) {
            TransformationManager.release(player);
        }
    }

    /** Um valor desconhecido, de outra versão do mod, vira a primeira opção em vez de impedir a entrada no mundo. */
    private static <E extends Enum<E>> E read(Class<E> type, CompoundTag tag, String key) {
        for (E value : type.getEnumConstants()) {
            if (value.name().equals(tag.getString(key))) {
                return value;
            }
        }
        return type.getEnumConstants()[0];
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ModNetwork.send(player, new AppearanceSyncPacket(player.getUUID(), get(player)));
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer seen) {
            ModNetwork.send(watcher, new AppearanceSyncPacket(seen.getUUID(), get(seen)));
        }
    }
}
