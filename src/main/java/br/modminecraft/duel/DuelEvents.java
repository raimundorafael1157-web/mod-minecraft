package br.modminecraft.duel;

import br.modminecraft.ModMinecraft;
import br.modminecraft.entity.RivalEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Ciclo dos duelos e proteção do jogador: sem dano, blocos ou itens do jogo comum durante a luta. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class DuelEvents {
    private DuelEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            DuelManager.tickAll();
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        DuelCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DuelManager.clear();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DuelManager.disconnect(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReturnPoint.rescue(player);
            TrainingArena.preload(player.server);
        }
    }

    @SubscribeEvent
    public static void onVanillaDamage(LivingAttackEvent event) {
        if (DuelManager.isDueling(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** Último recurso, para mortes que não passam pelo dano comum. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && DuelManager.isDueling(player)) {
            event.setCanceled(true);
            ReturnPoint.freezeVitals(player);
        }
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (DuelManager.isDueling(event.getEntity())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onVanillaMelee(AttackEntityEvent event) {
        if (DuelManager.isDueling(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent event) {
        if (event.isCancelable() && (DuelManager.isDueling(event.getEntity()) || isArena(event.getLevel()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (isArena(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (isArena(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Start event) {
        if (isArena(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (isArena(event.getLevel()) && event.getEntity() instanceof Mob && !(event.getEntity() instanceof RivalEntity)) {
            event.setCanceled(true);
        }
    }

    /** O clima é o mesmo em todas as dimensões; sem isto o céu da arena escurece quando chove no mundo. */
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.level.isClientSide && isArena(event.level)) {
            event.level.setRainLevel(0);
            event.level.setThunderLevel(0);
        }
    }

    private static boolean isArena(LevelAccessor accessor) {
        return accessor instanceof Level level && level.dimension() == TrainingArena.DIMENSION;
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && DuelManager.isDueling(player)) {
            // Cancelar apaga o item jogado, então ele volta para o inventário.
            ItemStack stack = event.getEntity().getItem().copy();
            event.setCanceled(true);
            ReturnPoint.keep(player, stack);
        }
    }
}
