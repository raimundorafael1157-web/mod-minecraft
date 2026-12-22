package br.modminecraft.duel;

import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.HitResult;
import br.modminecraft.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Sons e partículas provisórios: os do próprio Minecraft e o clarão de impacto do mod. */
final class DuelEffects {
    private DuelEffects() {}

    static void swing(ServerLevel level, LivingEntity attacker, AttackType attack) {
        boolean heavy = attack == AttackType.CHARGED || attack == AttackType.FINISHER;
        sound(level, attacker, heavy ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.PLAYER_ATTACK_NODAMAGE, heavy ? 0.8F : 1.3F);
    }

    static void impact(ServerLevel level, LivingEntity victim, AttackType attack, HitResult result) {
        Vec3 at = victim.getBoundingBox().getCenter().add(0, 0.3, 0);
        switch (result) {
            case EVADED -> burst(level, ParticleTypes.CLOUD, at, 6, 0.05);
            case BLOCKED -> {
                burst(level, ParticleTypes.ELECTRIC_SPARK, at, 10, 0.4);
                sound(level, victim, SoundEvents.SHIELD_BLOCK, 1.2F);
            }
            case GUARD_BROKEN -> {
                burst(level, ParticleTypes.ENCHANTED_HIT, at, 30, 0.6);
                sound(level, victim, SoundEvents.SHIELD_BREAK, 0.9F);
            }
            case HIT, KNOCKOUT -> {
                boolean heavy = attack == AttackType.CHARGED || attack == AttackType.FINISHER || result == HitResult.KNOCKOUT;
                burst(level, ParticleTypes.CRIT, at, heavy ? 24 : 14, heavy ? 0.9 : 0.5);
                if (heavy) {
                    level.sendParticles(ModParticles.IMPACT.get(), at.x, at.y, at.z, 1, 0, 0, 0, 0);
                }
                sound(level, victim, heavy ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG, heavy ? 0.7F : 1.0F);
            }
        }
    }

    private static void burst(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double speed) {
        level.sendParticles(particle, at.x, at.y, at.z, count, 0.1, 0.1, 0.1, speed);
    }

    private static void sound(ServerLevel level, LivingEntity at, SoundEvent sound, float pitch) {
        level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
