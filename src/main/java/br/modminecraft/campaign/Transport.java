package br.modminecraft.campaign;

import br.modminecraft.duel.DuelManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Transporte de treino: grátis, fora de combate, até um local já revelado e de volta ao ponto de partida. */
final class Transport {
    private static final double CARPET = 1 / 16.0;
    private static final String RETURN = "modminecraft_viagem";
    private static final int CALM_TICKS = 100;
    /** Quem viaja de um local da campanha para outro mantém a origem de antes. */
    private static final double NEAR = 96;
    private static final float NORTH = 180;

    private Transport() {}

    static boolean hasReturn(ServerPlayer player) {
        return kept(player).contains(RETURN);
    }

    private static CompoundTag kept(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static boolean isBusy(ServerPlayer player) {
        boolean hurt = player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < CALM_TICKS;
        if (hurt) {
            say(player, "in_combat");
        }
        return hurt || DuelManager.get(player) != null || !player.isAlive() || player.isSpectator() || player.isSleeping();
    }

    private static void say(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.translatable(key.equals("in_combat") ? "message.modminecraft.campaign.in_combat"
                : "message.modminecraft.campaign.place_missing"));
    }

    static void travel(ServerPlayer player, String id) {
        if (isBusy(player)) {
            return;
        }
        Places.Place place = Places.find(id);
        ServerLevel level = place == null ? null : player.server.getLevel(place.dimension());
        Vec3 to = level == null ? null : standingAt(level, place.visitor());
        if (to == null || !isSafe(player, level, to)) {
            say(player, "place_missing");
            return;
        }
        if (!hasReturn(player) || !isAtAnyPlace(player)) {
            CompoundTag tag = new CompoundTag();
            tag.putString("dimension", player.level().dimension().location().toString());
            tag.putDouble("x", player.getX());
            tag.putDouble("y", player.getY());
            tag.putDouble("z", player.getZ());
            CompoundTag kept = kept(player);
            kept.put(RETURN, tag);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        }
        go(player, level, to, NORTH);
    }

    static void comeBack(ServerPlayer player) {
        CompoundTag tag = kept(player).getCompound(RETURN);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("dimension"));
        ServerLevel level = tag.isEmpty() || id == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null || isBusy(player)) {
            return;
        }
        kept(player).remove(RETURN);
        go(player, level, new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")), player.getYRot());
    }

    private static boolean isAtAnyPlace(ServerPlayer player) {
        return Places.ids().stream().map(Places::find).anyMatch(place -> place != null && place.dimension() == player.level().dimension()
                && place.foot().closerToCenterThan(player.position(), NEAR));
    }

    /** Em cima do tapete, se houver um. Gera o lugar se ninguém esteve lá ainda. */
    private static Vec3 standingAt(ServerLevel level, BlockPos feet) {
        level.getChunk(feet);
        VoxelShape shape = level.getBlockState(feet).getCollisionShape(level, feet);
        double height = shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
        return Vec3.atBottomCenterOf(feet).add(0, height <= CARPET ? height : 0, 0);
    }

    /** Chão firme embaixo e espaço para o corpo. */
    private static boolean isSafe(ServerPlayer player, ServerLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        return level.noCollision(player.getDimensions(player.getPose()).makeBoundingBox(at))
                && !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty();
    }

    private static void go(ServerPlayer player, ServerLevel level, Vec3 to, float yaw) {
        player.stopRiding();
        player.fallDistance = 0;
        player.teleportTo(level, to.x, to.y, to.z, yaw, 0);
        Campaign.send(player);
    }
}
