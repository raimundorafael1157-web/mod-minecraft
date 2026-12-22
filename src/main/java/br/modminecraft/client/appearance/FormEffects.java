package br.modminecraft.client.appearance;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.render.EnergyParticle;
import br.modminecraft.registry.ModParticles;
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

/** Energia em volta de quem se transforma. Fica no cliente para não tapar a visão em primeira pessoa. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class FormEffects {
    private static final ParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, 0.87F, 0.15F), 1.2F);
    private static final int AURA_TICKS = 16;
    /** Meio do corpo para baixo: o rosto fica livre. */
    private static final double AURA_HEIGHT = 0.75;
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
            int charging = ClientAppearance.nextChargeTick(player);
            if (charging >= 0) {
                charge(player, charging);
            } else if (ClientAppearance.formOf(player) != SaiyanForm.BASE && player.tickCount % GLOW_INTERVAL == 0) {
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

    private static void charge(AbstractClientPlayer player, int tick) {
        if (tick % AURA_TICKS == 0 && Minecraft.getInstance().particleEngine.createParticle(ModParticles.AURA.get(),
                player.getX(), player.getY() + AURA_HEIGHT, player.getZ(), 0, 0, 0) instanceof EnergyParticle aura) {
            aura.follow(player, AURA_HEIGHT);
        }
        burst(player, ModParticles.SPARK.get(), 2);
    }

    /** Troca de visual. */
    static void change(AbstractClientPlayer player) {
        if (isSeen(player)) {
            burst(player, GOLD, 35);
        }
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
