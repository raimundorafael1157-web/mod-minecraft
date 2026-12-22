package br.modminecraft.duel;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Situação do jogador antes do duelo. Fica gravada nos dados dele, então sair do jogo ou uma
 * queda do servidor no meio da luta não o deixa preso na arena.
 */
public final class ReturnPoint {
    private static final String TAG = "modminecraft_duel_return";
    private static final int MAX_SEARCH_HEIGHT = 16;

    private ReturnPoint() {}

    public static void save(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", player.level().dimension().location().toString());
        tag.putDouble("x", player.getX());
        tag.putDouble("y", player.getY());
        tag.putDouble("z", player.getZ());
        tag.putFloat("yaw", player.getYRot());
        tag.putFloat("pitch", player.getXRot());
        tag.putBoolean("flying", player.getAbilities().flying);
        tag.putFloat("health", player.getHealth());
        CompoundTag food = new CompoundTag();
        player.getFoodData().addAdditionalSaveData(food);
        tag.put("food", food);
        player.getPersistentData().put(TAG, tag);
    }

    public static boolean exists(ServerPlayer player) {
        return player.getPersistentData().contains(TAG);
    }

    public static void clear(ServerPlayer player) {
        player.getPersistentData().remove(TAG);
    }

    /** Mantém fome e vida congeladas nos valores de antes do duelo. */
    public static void freezeVitals(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData().getCompound(TAG);
        player.getFoodData().readAdditionalSaveData(tag.getCompound("food"));
        player.setHealth(tag.getFloat("health"));
        player.clearFire();
    }

    /** Devolve o jogador ao lugar de origem e apaga o registro. */
    public static void restore(ServerPlayer player) {
        if (!exists(player)) {
            return;
        }
        CompoundTag tag = player.getPersistentData().getCompound(TAG);
        freezeVitals(player);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("dimension"));
        ServerLevel level = id == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        clear(player);
        if (level == null) {
            level = player.server.getLevel(Level.OVERWORLD);
            Vec3 spawn = Vec3.atBottomCenterOf(level.getSharedSpawnPos());
            tag.putDouble("x", spawn.x);
            tag.putDouble("y", spawn.y);
            tag.putDouble("z", spawn.z);
        }
        player.stopRiding();
        player.fallDistance = 0;
        double x = tag.getDouble("x");
        double z = tag.getDouble("z");
        double y = freeHeight(level, player, x, tag.getDouble("y"), z);
        player.teleportTo(level, x, y, z, tag.getFloat("yaw"), tag.getFloat("pitch"));
        player.setDeltaMovement(Vec3.ZERO);
        if (tag.getBoolean("flying") && player.getAbilities().mayfly) {
            player.getAbilities().flying = true;
        }
        player.onUpdateAbilities();
    }

    /** Se alguém construiu no lugar durante o duelo, sobe até o primeiro espaço livre. */
    private static double freeHeight(ServerLevel level, ServerPlayer player, double x, double y, double z) {
        var box = player.getDimensions(player.getPose()).makeBoundingBox(x, y, z);
        for (int up = 0; up <= MAX_SEARCH_HEIGHT; up++) {
            if (level.noCollision(box.move(0, up, 0))) {
                return y + up;
            }
        }
        return y;
    }
}
