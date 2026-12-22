package br.modminecraft.transformation;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.AppearanceStore;
import br.modminecraft.network.FormPacket;
import br.modminecraft.network.KiPacket;
import br.modminecraft.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Transformações em andamento no servidor. Não são gravadas: morrer ou sair do mundo volta à base. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class TransformationManager {
    private static final UUID SPEED_ID = UUID.fromString("5f3f0b7e-7d1c-4a53-9f0e-2b8f6a1c9d43");
    /** Só quem está transformado ou preparando; quem está na base não ocupa lugar aqui. */
    private static final Map<UUID, Transformation> ACTIVE = new HashMap<>();

    private TransformationManager() {}

    public static SaiyanForm formOf(ServerPlayer player) {
        Transformation active = ACTIVE.get(player.getUUID());
        return active == null ? SaiyanForm.BASE : active.form();
    }

    private static boolean isPreparing(ServerPlayer player) {
        Transformation active = ACTIVE.get(player.getUUID());
        return active != null && active.target() != null;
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
        sync(player, active);
        player.displayClientMessage(Component.translatable("message.modminecraft.transform.preparing", name(active.target())), true);
        return true;
    }

    public static void release(ServerPlayer player) {
        Transformation active = ACTIVE.remove(player.getUUID());
        if (active != null) {
            end(player);
            player.displayClientMessage(Component.translatable("message.modminecraft.transform.base"), true);
        }
    }

    /** O jogador já saiu de ACTIVE. */
    private static void end(ServerPlayer player) {
        applySpeed(player, SaiyanForm.BASE);
        ModNetwork.sendToWatchers(player, new FormPacket(player.getUUID(), SaiyanForm.BASE, false));
    }

    private static void sync(ServerPlayer player, Transformation active) {
        ModNetwork.sendToWatchers(player, new FormPacket(player.getUUID(), active.form(), active.target() != null));
    }

    private static void applySpeed(ServerPlayer player, SaiyanForm form) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(SPEED_ID);
        double bonus = FormConfig.of(form).speed() - 1;
        if (bonus != 0) {
            speed.addTransientModifier(new AttributeModifier(SPEED_ID, "Transformation speed", bonus, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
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
            case CHANGED -> {
                applySpeed(player, active.form());
                ModNetwork.send(player, new KiPacket(active.ki()));
                sync(player, active);
                if (!player.isInvisible()) {
                    player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 1.3F);
                }
            }
            case READY -> sync(player, active);
            case DRAINED -> ModNetwork.send(player, new KiPacket(active.ki()));
            case EXHAUSTED -> {
                ACTIVE.remove(player.getUUID());
                end(player);
                player.displayClientMessage(Component.translatable("message.modminecraft.transform.exhausted"), true);
            }
            case NONE, PREPARING -> { }
        }
    }

    /** Fora do duelo; na arena a vida do jogo fica parada e as regras são as do duelo. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        float amount = event.getAmount();
        if (event.getSource().getDirectEntity() instanceof ServerPlayer attacker) {
            amount *= (float) FormConfig.of(formOf(attacker)).damage();
        }
        if (event.getEntity() instanceof ServerPlayer victim) {
            amount /= (float) FormConfig.of(formOf(victim)).defense();
        }
        event.setAmount(amount);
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
            ModNetwork.send(watcher, new FormPacket(seen.getUUID(), formOf(seen), isPreparing(seen)));
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }
}
