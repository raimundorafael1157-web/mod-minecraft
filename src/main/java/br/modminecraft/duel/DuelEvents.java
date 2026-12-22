package br.modminecraft.duel;

import br.modminecraft.ModMinecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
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
            ReturnPoint.restore(player);
            TrainingArena.preload(player.server);
        }
    }

    @SubscribeEvent
    public static void onVanillaDamage(LivingAttackEvent event) {
        if (DuelManager.isDueling(event.getEntity())) {
            event.setCanceled(true);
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
        if (event.isCancelable() && DuelManager.isDueling(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (DuelManager.isDueling(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (DuelManager.isDueling(event.getPlayer())) {
            // Cancelar apaga o item jogado, então ele volta para o inventário.
            ItemStack stack = event.getEntity().getItem().copy();
            event.setCanceled(true);
            event.getPlayer().getInventory().add(stack);
        }
    }
}
