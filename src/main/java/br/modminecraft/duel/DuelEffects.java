package br.modminecraft.duel;

import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.ImpactKind;
import br.modminecraft.network.ImpactPacket;
import br.modminecraft.network.ModNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Avisos de contato para o cliente do duelo, e os sons do próprio Minecraft para o golpe no ar. */
final class DuelEffects {
    private final ServerPlayer player;
    private int lastId;

    DuelEffects(ServerPlayer player) {
        this.player = player;
    }

    void swing(ServerLevel level, LivingEntity attacker, AttackType attack) {
        boolean heavy = attack == AttackType.CHARGED || attack == AttackType.FINISHER;
        sound(level, attacker, heavy ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.PLAYER_ATTACK_NODAMAGE, heavy ? 0.8F : 1.3F);
    }

    void impact(LivingEntity victim, Vec3 point, Vec3 normal, ImpactKind kind, float ratio) {
        ModNetwork.send(player, new ImpactPacket(++lastId, victim.getId(), victim.level().getGameTime(), point, normal, kind, ratio));
    }

    void guardBroken(ServerLevel level, LivingEntity victim) {
        sound(level, victim, SoundEvents.SHIELD_BREAK, 0.9F);
    }

    private static void sound(ServerLevel level, LivingEntity at, SoundEvent sound, float pitch) {
        level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
