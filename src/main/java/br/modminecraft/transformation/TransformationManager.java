package br.modminecraft.transformation;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.AppearanceStore;
import br.modminecraft.network.FormPacket;
import br.modminecraft.network.ModNetwork;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Transformações em andamento no servidor. Não são gravadas: morrer ou sair do mundo volta à base. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class TransformationManager {
    private static final ParticleOptions CHARGE = new DustParticleOptions(new Vector3f(1, 0.55F, 0.08F), 0.75F);
    private static final ParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, 0.87F, 0.15F), 1.2F);
    /** Só quem está transformado ou preparando; quem está na base não ocupa lugar aqui. */
    private static final Map<UUID, Transformation> ACTIVE = new HashMap<>();

    private TransformationManager() {}

    public static SaiyanForm formOf(ServerPlayer player) {
        Transformation active = ACTIVE.get(player.getUUID());
        return active == null ? SaiyanForm.BASE : active.form();
    }

    /** Prepara a próxima forma. @return falso se o servidor recusou */
    public static boolean raise(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return false;
        }
        if (!AppearanceStore.get(player).orElse(Appearance.HUMAN).canTransform()) {
            player.displayClientMessage(Component.translatable("message.modminecraft.transform.only_saiyan"), true);
            return false;
        }
        Transformation active = ACTIVE.computeIfAbsent(player.getUUID(), id -> new Transformation());
        if (!active.raise()) {
            return false;
        }
        player.displayClientMessage(Component.translatable("message.modminecraft.transform.preparing", name(active.target())), true);
        return true;
    }

    public static void release(ServerPlayer player) {
        Transformation active = ACTIVE.remove(player.getUUID());
        if (active != null) {
            if (active.form() != SaiyanForm.BASE) {
                sync(player, SaiyanForm.BASE);
            }
            player.displayClientMessage(Component.translatable("message.modminecraft.transform.base"), true);
        }
    }

    private static void sync(ServerPlayer player, SaiyanForm form) {
        ModNetwork.sendToWatchers(player, new FormPacket(player.getUUID(), form));
    }

    private static Component name(SaiyanForm form) {
        return Component.translatable("message.modminecraft.form." + form.name().toLowerCase(Locale.ROOT));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (UUID id : new ArrayList<>(ACTIVE.keySet())) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
            if (player == null) {
                ACTIVE.remove(id);
            } else if (player.isSpectator()) {
                release(player);
            } else {
                tick(player, ACTIVE.get(id));
            }
        }
    }

    private static void tick(ServerPlayer player, Transformation active) {
        switch (active.tick()) {
            case PREPARING -> burst(player, CHARGE, 5);
            case CHANGED -> {
                sync(player, active.form());
                showKi(player, active);
                burst(player, GOLD, 35);
                if (!player.isInvisible()) {
                    player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 1.3F);
                }
            }
            case DRAINED -> {
                showKi(player, active);
                burst(player, GOLD, 7);
                if (active.form().ordinal() >= SaiyanForm.SSJ2.ordinal()) {
                    burst(player, ParticleTypes.ELECTRIC_SPARK, 12);
                }
            }
            case EXHAUSTED -> {
                ACTIVE.remove(player.getUUID());
                sync(player, SaiyanForm.BASE);
                player.displayClientMessage(Component.translatable("message.modminecraft.transform.exhausted"), true);
            }
            case NONE -> { }
        }
    }

    private static void showKi(ServerPlayer player, Transformation active) {
        player.displayClientMessage(Component.translatable("message.modminecraft.transform.ki",
                name(active.form()), active.ki(), Transformation.MAX_KI), true);
    }

    /** Partículas em volta do corpo; quem está invisível não pode ser denunciado por elas. */
    private static void burst(ServerPlayer player, ParticleOptions particle, int count) {
        if (!player.isInvisible()) {
            player.serverLevel().sendParticles(particle, player.getX(), player.getY() + 0.9, player.getZ(), count, 0.4, 0.6, 0.4, 0.02);
        }
    }

    /** Depois da proteção do duelo, que cancela a morte com prioridade maior. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            release(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    /** Enviado mesmo na base: quem volta a ver o jogador pode ter guardado uma forma antiga. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer seen) {
            ModNetwork.send(watcher, new FormPacket(seen.getUUID(), formOf(seen)));
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }
}
