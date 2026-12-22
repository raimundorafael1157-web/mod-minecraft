package br.modminecraft.duel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Situação do jogador antes do duelo. Fica gravada nos dados dele, então sair do jogo ou uma
 * queda do servidor no meio da luta não o deixa preso na arena nem apaga nada.
 */
public final class ReturnPoint {
    private static final String TAG = "modminecraft_duel_return";

    private ReturnPoint() {}

    public static void save(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", player.level().dimension().location().toString());
        tag.putDouble("x", player.getX());
        tag.putDouble("y", player.getY());
        tag.putDouble("z", player.getZ());
        tag.putFloat("yaw", player.getYRot());
        tag.putFloat("pitch", player.getXRot());
        tag.putInt("gameMode", player.gameMode.getGameModeForPlayer().getId());
        tag.putBoolean("mayFly", player.getAbilities().mayfly);
        tag.putBoolean("flying", player.getAbilities().flying);
        tag.putBoolean("gliding", player.isFallFlying());
        tag.putFloat("health", player.getHealth());
        tag.putFloat("absorption", player.getAbsorptionAmount());
        CompoundTag food = new CompoundTag();
        player.getFoodData().addAdditionalSaveData(food);
        tag.put("food", food);
        ListTag effects = new ListTag();
        player.getActiveEffects().forEach(effect -> effects.add(effect.save(new CompoundTag())));
        tag.put("effects", effects);
        tag.put("items", new ListTag());
        player.getPersistentData().put(TAG, tag);
    }

    public static boolean exists(ServerPlayer player) {
        return player.getPersistentData().contains(TAG);
    }

    private static void clear(ServerPlayer player) {
        player.getPersistentData().remove(TAG);
    }

    /** Mantém fome e vida congeladas nos valores de antes do duelo. */
    static void freezeVitals(ServerPlayer player) {
        if (!exists(player)) {
            return;
        }
        CompoundTag tag = player.getPersistentData().getCompound(TAG);
        player.getFoodData().readAdditionalSaveData(tag.getCompound("food"));
        player.setHealth(tag.getFloat("health"));
        player.setAbsorptionAmount(tag.getFloat("absorption"));
        player.clearFire();
    }

    /** Devolve um item ao inventário; se não couber, guarda para entregar na volta. */
    static void keep(ServerPlayer player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        if (inventory.getSelected().isEmpty()) {
            inventory.setItem(inventory.selected, stack);
            return;
        }
        // No criativo, Inventory.add apaga o que não cabe; por isso o espaço é conferido antes.
        while (!stack.isEmpty() && (inventory.getFreeSlot() >= 0 || inventory.getSlotWithRemainingSpace(stack) >= 0)) {
            if (!inventory.add(stack)) {
                break;
            }
        }
        if (!stack.isEmpty()) {
            player.getPersistentData().getCompound(TAG).getList("items", Tag.TAG_COMPOUND).add(stack.save(new CompoundTag()));
        }
    }

    /**
     * Devolve o jogador ao lugar de origem e apaga o registro.
     *
     * @return falso se não havia registro ou se algo impediu a viagem; nesse caso o registro continua
     */
    public static boolean restore(ServerPlayer player) {
        if (!exists(player)) {
            return false;
        }
        CompoundTag tag = player.getPersistentData().getCompound(TAG);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("dimension"));
        ServerLevel level = id == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        boolean returned;
        // Quem começou o duelo já dentro da arena também precisa de uma saída.
        if (level == null || level.dimension() == TrainingArena.DIMENSION) {
            returned = sendToSpawn(player);
        } else {
            returned = travel(player, level, new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")),
                    tag.getFloat("yaw"), tag.getFloat("pitch"));
        }
        if (returned) {
            restoreState(player);
        }
        return returned;
    }

    /** Tira da arena quem ficou nela sem duelo, com ou sem registro de retorno. */
    static boolean rescue(ServerPlayer player) {
        if (exists(player)) {
            return restore(player);
        }
        return player.level().dimension() == TrainingArena.DIMENSION && sendToSpawn(player);
    }

    /** Devolve tudo menos a posição, e apaga o registro. */
    static void restoreState(ServerPlayer player) {
        if (!exists(player)) {
            return;
        }
        CompoundTag tag = player.getPersistentData().getCompound(TAG);
        restoreAbilities(player, tag);
        // Antes da vida: Vida Extra aumenta o máximo.
        for (Tag saved : tag.getList("effects", Tag.TAG_COMPOUND)) {
            MobEffectInstance effect = MobEffectInstance.load((CompoundTag) saved);
            if (effect != null) {
                player.forceAddEffect(effect, null);
            }
        }
        freezeVitals(player);
        clear(player);
        for (Tag saved : tag.getList("items", Tag.TAG_COMPOUND)) {
            player.getInventory().placeItemBackInInventory(ItemStack.of((CompoundTag) saved));
        }
        // A troca de dimensão por teletransporte zera a barra de experiência no cliente.
        player.connection.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));
    }

    private static void restoreAbilities(ServerPlayer player, CompoundTag tag) {
        Abilities abilities = player.getAbilities();
        if (player.gameMode.getGameModeForPlayer().getId() == tag.getInt("gameMode")) {
            abilities.mayfly = tag.getBoolean("mayFly");
            abilities.flying = abilities.mayfly && tag.getBoolean("flying");
        } else {
            player.gameMode.getGameModeForPlayer().updatePlayerAbilities(abilities);
        }
        player.onUpdateAbilities();
        if (tag.getBoolean("gliding")) {
            player.startFallFlying();
        }
    }

    private static boolean sendToSpawn(ServerPlayer player) {
        ServerLevel level = player.server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        level.getChunkAt(spawn);
        return travel(player, level, Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, spawn)),
                level.getSharedSpawnAngle(), 0);
    }

    private static boolean travel(ServerPlayer player, ServerLevel level, Vec3 to, float yaw, float pitch) {
        player.stopRiding();
        player.fallDistance = 0;
        player.teleportTo(level, to.x, freeHeight(level, player, to), to.z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
        return player.level() == level;
    }

    /** Se alguém construiu no lugar durante o duelo, procura o espaço livre mais próximo acima e depois abaixo. */
    private static double freeHeight(ServerLevel level, ServerPlayer player, Vec3 at) {
        // Um chunk descarregado conta como vazio na checagem de colisão, então é preciso carregá-lo antes.
        AABB standing = player.getDimensions(Pose.STANDING).makeBoundingBox(at).deflate(1.0e-7);
        level.getChunk(BlockPos.containing(standing.minX, at.y, standing.minZ));
        level.getChunk(BlockPos.containing(standing.maxX, at.y, standing.minZ));
        level.getChunk(BlockPos.containing(standing.minX, at.y, standing.maxZ));
        level.getChunk(BlockPos.containing(standing.maxX, at.y, standing.maxZ));
        // Quem estava rastejando num vão baixo volta exatamente para ele.
        if (level.noCollision(player.getDimensions(Pose.SWIMMING).makeBoundingBox(at).deflate(1.0e-7))) {
            return at.y;
        }
        int top = level.getMinBuildHeight() + level.getLogicalHeight();
        double floor = Math.floor(at.y);
        for (double y = floor + 1; y < top; y++) {
            if (level.noCollision(standing.move(0, y - at.y, 0))) {
                return y;
            }
        }
        for (double y = floor - 1; y > level.getMinBuildHeight(); y--) {
            if (level.noCollision(standing.move(0, y - at.y, 0))) {
                return y;
            }
        }
        return at.y;
    }
}
