package br.modminecraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Viagem de ida e volta da Sala do Tempo. As regras de tempo, treino e limite de visitas ainda não foram definidas:
 * quando forem, entram em {@link #enter} e {@link #leave}.
 */
public final class TimeRoom {
    private static final String RETURN = "modminecraft_sala_do_tempo";
    /** De frente para o anfitrião, com a porta logo atrás dele; o centro da construção é o bloco (8, 39, 8). */
    private static final Vec3 ARRIVAL = new Vec3(8.5, 40, -2.5);
    private static final float NORTH = 180;

    private TimeRoom() {}

    static void enter(ServerPlayer player) {
        ServerLevel room = player.server.getLevel(ModDimensions.TIME_ROOM);
        if (room == null) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", player.level().dimension().location().toString());
        tag.putDouble("x", player.getX());
        tag.putDouble("y", player.getY());
        tag.putDouble("z", player.getZ());
        player.getPersistentData().put(RETURN, tag);
        travel(player, room, ARRIVAL, NORTH);
    }

    static void leave(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData().getCompound(RETURN);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("dimension"));
        ServerLevel level = tag.isEmpty() || id == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level != null) {
            travel(player, level, new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")), 0);
        } else {
            // Quem chegou por comando não tem caminho de volta gravado.
            ServerLevel overworld = player.server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            overworld.getChunkAt(spawn);
            travel(player, overworld, Vec3.atBottomCenterOf(overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, spawn)), 0);
        }
        player.getPersistentData().remove(RETURN);
    }

    private static void travel(ServerPlayer player, ServerLevel level, Vec3 to, float yaw) {
        player.stopRiding();
        player.fallDistance = 0;
        player.teleportTo(level, to.x, to.y, to.z, yaw, 0);
    }
}
