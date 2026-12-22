package br.modminecraft.transformation;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.AppearanceStore;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.duel.DuelSession;
import br.modminecraft.network.AuraPacket;
import br.modminecraft.network.FormPacket;
import br.modminecraft.network.KiPacket;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.rpg.Attribute;
import br.modminecraft.rpg.SheetStore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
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

import javax.annotation.Nullable;

/** Formas, Ki e aura dos jogadores no servidor. A forma não é gravada: morrer ou sair do mundo volta à base. O Ki que sobrou é. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class TransformationManager {
    private static final UUID SPEED_ID = UUID.fromString("5f3f0b7e-7d1c-4a53-9f0e-2b8f6a1c9d43");
    private static final String KI = "modminecraft_ki";
    private static final Map<UUID, Power> POWERS = new HashMap<>();
    /** Compartilhado: assim o número de quem sai e volta continua crescendo para quem já o via. */
    private static int auraSequence;

    private static final class Power {
        private final Transformation transformation;
        private final KiCharge charge = new KiCharge();
        private int[] hues = AuraHues.defaults();
        private int shownKi = -1;
        private int gain;
        @Nullable
        private AuraPacket aura;

        private Power(int reserve) {
            transformation = new Transformation(reserve);
        }
    }

    private TransformationManager() {}

    private static Power of(ServerPlayer player) {
        return POWERS.computeIfAbsent(player.getUUID(), id -> new Power(savedKi(player)));
    }

    private static int savedKi(ServerPlayer player) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return kept.contains(KI, Tag.TAG_INT) ? kept.getInt(KI) : Transformation.FULL;
    }

    private static void saveKi(ServerPlayer player, int reserve) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.putInt(KI, reserve);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    public static SaiyanForm formOf(ServerPlayer player) {
        Power power = POWERS.get(player.getUUID());
        return power == null ? SaiyanForm.BASE : power.transformation.form();
    }

    /** Ki em milésimos. */
    public static int reserveOf(ServerPlayer player) {
        Power power = POWERS.get(player.getUUID());
        return power == null ? savedKi(player) : power.transformation.reserve();
    }

    /** Troca a reserva, em milésimos. */
    public static void setReserve(ServerPlayer player, int reserve) {
        Power old = of(player);
        release(player);
        Power power = new Power(reserve);
        power.hues = old.hues;
        power.aura = old.aura;
        POWERS.put(player.getUUID(), power);
        showKi(player, power);
    }

    public static boolean isCharging(ServerPlayer player) {
        Power power = POWERS.get(player.getUUID());
        return power != null && power.charge.isActive();
    }

    // Formas

    /** Prepara a próxima forma. @return falso se o servidor recusou */
    public static boolean raise(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return false;
        }
        if (!AppearanceStore.get(player).orElse(Appearance.HUMAN).canTransform()) {
            player.displayClientMessage(Component.translatable("message.modminecraft.transform.only_saiyan"), true);
            return false;
        }
        Power power = of(player);
        Transformation transformation = power.transformation;
        if (transformation.reserve() == 0) {
            player.displayClientMessage(Component.translatable("message.modminecraft.ki.empty"), true);
            return false;
        }
        if (!transformation.raise()) {
            return false;
        }
        power.charge.stop();
        sync(player, transformation);
        showAura(player, power, AuraState.PREPARING, transformation.target());
        player.displayClientMessage(Component.translatable("message.modminecraft.transform.preparing", name(transformation.target())), true);
        return true;
    }

    /** Escolha pelo nome: a base desfaz, a seguinte prepara e as outras são recusadas. */
    public static boolean choose(ServerPlayer player, SaiyanForm form) {
        if (form == SaiyanForm.BASE) {
            release(player);
            return true;
        }
        return form.follows(formOf(player)) && raise(player);
    }

    /** Comando de baixar o poder: durante a preparação só desiste dela; fora dela, volta à base. */
    public static void relax(ServerPlayer player) {
        Power power = POWERS.get(player.getUUID());
        if (power != null && power.transformation.cancel()) {
            sync(player, power.transformation);
            showAura(player, power, AuraState.OFF, power.transformation.form());
        } else {
            release(player);
        }
    }

    /** Volta à base e apaga a aura, com o Ki que sobrou. */
    public static void release(ServerPlayer player) {
        stopCharge(player);
        Power power = POWERS.get(player.getUUID());
        if (power != null && !power.transformation.isIdle()) {
            power.transformation.release();
            showBase(player, power);
            player.displayClientMessage(Component.translatable("message.modminecraft.transform.base"), true);
        }
    }

    private static void showBase(ServerPlayer player, Power power) {
        applySpeed(player, SaiyanForm.BASE);
        sync(player, power.transformation);
        if (power.aura != null && power.aura.state().isLit()) {
            showAura(player, power, AuraState.OFF, power.aura.form());
        }
    }

    private static void sync(ServerPlayer player, Transformation transformation) {
        ModNetwork.sendToWatchers(player, new FormPacket(player.getUUID(), transformation.form(), transformation.target() != null));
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

    // Carga de Ki

    private static boolean canCharge(ServerPlayer player) {
        DuelSession duel = DuelManager.get(player);
        return player.isAlive() && !player.isSpectator() && !player.isSleeping() && !player.isChangingDimension()
                && player.containerMenu == player.inventoryMenu && (duel == null || duel.canCharge());
    }

    /** Botão apertado. @return falso se o servidor recusou */
    public static boolean startCharge(ServerPlayer player) {
        Power power = of(player);
        if (power.transformation.target() != null || !canCharge(player) || !power.charge.start()) {
            return false;
        }
        power.gain = KiCharge.gain(SheetStore.get(player).total(Attribute.ESPIRITO));
        if (power.transformation.isFull()) {
            finishCharge(player, power);
        } else {
            showAura(player, power, AuraState.CHARGING, power.transformation.form());
        }
        return true;
    }

    public static void stopCharge(ServerPlayer player) {
        Power power = POWERS.get(player.getUUID());
        if (power != null && power.charge.stop()) {
            showAura(player, power, AuraState.OFF, power.transformation.form());
        }
    }

    /** Um golpe que acertou, no duelo ou fora dele. */
    public static void onHit(ServerPlayer player) {
        Power power = of(player);
        if (power.charge.hurt()) {
            showAura(player, power, AuraState.OFF, power.transformation.form());
        }
    }

    private static void finishCharge(ServerPlayer player, Power power) {
        power.charge.stop();
        showAura(player, power, AuraState.FULL, power.transformation.form());
        player.displayClientMessage(Component.translatable("message.modminecraft.ki.full"), true);
    }

    public static void setHues(ServerPlayer player, int[] hues) {
        of(player).hues = AuraHues.sanitize(hues);
    }

    private static void showAura(ServerPlayer player, Power power, AuraState state, SaiyanForm form) {
        power.aura = new AuraPacket(player.getUUID(), ++auraSequence, state, player.level().getGameTime(), form, power.hues[form.ordinal()]);
        ModNetwork.sendToWatchers(player, power.aura);
    }

    private static void showKi(ServerPlayer player, Power power) {
        int ki = power.transformation.ki();
        if (ki != power.shownKi) {
            power.shownKi = ki;
            ModNetwork.send(player, new KiPacket(ki));
        }
    }

    /** Depois do duelo: um golpe corta o ganho no mesmo tick. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (UUID id : new ArrayList<>(POWERS.keySet())) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
            if (player == null) {
                POWERS.remove(id);
                continue;
            }
            if (player.isSpectator()) {
                release(player);
            } else if (isCharging(player) && !canCharge(player)) {
                stopCharge(player);
            }
            tick(player, POWERS.get(id));
        }
    }

    private static void tick(ServerPlayer player, Power power) {
        Transformation transformation = power.transformation;
        boolean charging = power.charge.isActive();
        power.charge.tick();
        switch (transformation.tick(charging ? power.gain : 0)) {
            case CHANGED -> {
                applySpeed(player, transformation.form());
                sync(player, transformation);
                showAura(player, power, AuraState.CHANGED, transformation.form());
            }
            case READY -> {
                sync(player, transformation);
                showAura(player, power, AuraState.OFF, transformation.form());
            }
            case EXHAUSTED -> {
                power.charge.stop();
                showBase(player, power);
                player.displayClientMessage(Component.translatable("message.modminecraft.transform.exhausted"), true);
            }
            case NONE -> {
                if (charging && transformation.isFull()) {
                    finishCharge(player, power);
                }
            }
            case PREPARING -> { }
        }
        showKi(player, power);
    }

    // Eventos

    /** Fora do duelo; na arena a vida do jogo fica parada e as regras são as do duelo. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        float amount = event.getAmount();
        if (event.getSource().getDirectEntity() instanceof ServerPlayer attacker) {
            amount *= (float) FormConfig.of(formOf(attacker)).damage();
        }
        if (event.getEntity() instanceof ServerPlayer victim) {
            amount /= (float) FormConfig.of(formOf(victim)).defense();
            if (amount > 0) {
                onHit(victim);
            }
        }
        event.setAmount(amount);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isCharging(player)) {
            event.setCanceled(true);
        }
    }

    /** Depois da proteção do duelo, que cancela a morte com prioridade maior. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            setReserve(player, Transformation.FULL);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            showKi(player, of(player));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && POWERS.containsKey(player.getUUID())) {
            Power power = POWERS.remove(player.getUUID());
            saveKi(player, power.transformation.reserve());
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            stopCharge(player);
        }
    }

    /** A forma vai mesmo na base: quem volta a ver o jogador pode ter guardado uma antiga. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer seen) {
            Power power = POWERS.get(seen.getUUID());
            boolean preparing = power != null && power.transformation.target() != null;
            ModNetwork.send(watcher, new FormPacket(seen.getUUID(), formOf(seen), preparing));
            if (power != null && power.aura != null) {
                ModNetwork.send(watcher, power.aura);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        POWERS.clear();
    }
}
