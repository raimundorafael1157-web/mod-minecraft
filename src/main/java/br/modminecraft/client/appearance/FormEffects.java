package br.modminecraft.client.appearance;

import br.modminecraft.ModMinecraft;
import br.modminecraft.transformation.SaiyanForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** Brilho de quem está transformado, enquanto não há aura acesa. Fica no cliente para não tapar a visão em primeira pessoa. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class FormEffects {
    private static final ParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, 0.87F, 0.15F), 1.2F);
    private static final int GLOW_INTERVAL = 20;

    private FormEffects() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) {
            return;
        }
        for (AbstractClientPlayer player : mc.level.players()) {
            if (!isSeen(player)) {
                continue;
            }
            if (!ClientAura.all().containsKey(player.getUUID()) && ClientAppearance.formOf(player) != SaiyanForm.BASE
                    && player.tickCount % GLOW_INTERVAL == 0) {
                glow(player);
            }
        }
    }

    /** Partículas não podem denunciar quem está invisível, nem cobrir a câmera de quem as solta. */
    private static boolean isSeen(AbstractClientPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        return !player.isInvisible() && !player.isSpectator()
                && (player != mc.getCameraEntity() || !mc.options.getCameraType().isFirstPerson());
    }

    private static void glow(AbstractClientPlayer player) {
        burst(player, GOLD, 7);
        if (ClientAppearance.formOf(player).ordinal() >= SaiyanForm.SSJ2.ordinal()) {
            burst(player, ParticleTypes.ELECTRIC_SPARK, 12);
        }
    }

    private static void burst(AbstractClientPlayer player, ParticleOptions particle, int count) {
        RandomSource random = player.getRandom();
        for (int i = 0; i < count; i++) {
            player.level().addParticle(particle, player.getX() + random.nextGaussian() * 0.4,
                    player.getY() + 0.9 + random.nextGaussian() * 0.6, player.getZ() + random.nextGaussian() * 0.4, 0, 0, 0);
        }
    }
}
