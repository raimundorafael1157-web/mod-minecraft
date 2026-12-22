package br.modminecraft.client.appearance;

import br.modminecraft.ModMinecraft;
import br.modminecraft.client.ClientConfig;
import br.modminecraft.client.render.AuraMath;
import br.modminecraft.client.render.AuraTextures;
import br.modminecraft.network.AuraHuesPacket;
import br.modminecraft.network.AuraPacket;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.registry.ModSounds;
import br.modminecraft.transformation.AuraState;
import br.modminecraft.transformation.SaiyanForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Auras acesas que o cliente conhece e os sons delas. O desenho fica em AuraRenderer. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class ClientAura {
    private static final float RISE_VOLUME = 0.35F;
    private static final float LOOP_VOLUME = 0.18F;
    private static final float IMPACT_VOLUME = 0.46F;
    private static final float ARC_VOLUME = 0.14F;
    private static final float END_VOLUME = 0.20F;
    /** Quem some por mais tempo que isso é esquecido; ao voltar, o servidor conta tudo de novo. */
    private static final int FORGET_TICKS = 40;
    private static final int GLOW = 13;
    private static final Map<UUID, Aura> AURAS = new HashMap<>();

    private ClientAura() {}

    /** Aura de um jogador, da primeira luz até se dissipar. */
    public static final class Aura {
        private AuraPacket now;
        private long litSince;
        /** Instante em que apagou, ou -1 se está acesa. */
        private long endedAt = -1;
        /** Instante do último impacto, ou -1. */
        private long pulsedAt = -1;
        private int absent;
        @Nullable
        private SoundInstance rise;

        private Aura(AuraPacket packet) {
            now = packet;
            litSince = packet.since();
        }

        public SaiyanForm form() {
            return now.form();
        }

        public int hue() {
            return now.hue();
        }

        public boolean isLit() {
            return endedAt < 0;
        }

        /** @param time tick do mundo, com a fração do quadro */
        public float age(double time) {
            return (float) Math.max(0, time - litSince);
        }

        /** @return de 1, acesa, a 0, dissipada */
        public float strength(double time) {
            return isLit() ? 1 : (float) Math.max(0, 1 - Math.max(0, time - endedAt) / AuraMath.FADE_TICKS);
        }

        /** @return ticks desde o último impacto, ou -1 */
        public float pulseAge(double time) {
            return pulsedAt < 0 ? -1 : (float) Math.max(0, time - pulsedAt);
        }

        private boolean isOver(long time) {
            return !isLit() && time - endedAt > AuraMath.FADE_TICKS && (pulsedAt < 0 || time - pulsedAt > AuraMath.RISE_TICKS);
        }
    }

    public static Map<UUID, Aura> all() {
        return AURAS;
    }

    /** Se este jogador segura a carga de Ki agora. */
    public static boolean isCharging(UUID player) {
        Aura aura = AURAS.get(player);
        return aura != null && aura.now.state() == AuraState.CHARGING;
    }

    public static void onPacket(AuraPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        Aura aura = AURAS.get(packet.player());
        if (mc.level == null || aura != null && packet.sequence() <= aura.now.sequence()) {
            return;
        }
        boolean fresh = mc.level.getGameTime() - packet.since() <= AuraMath.FADE_TICKS;
        AuraState state = packet.state();
        if (aura == null) {
            // Quem chega depois do fim não precisa saber que houve uma aura.
            if (!state.isLit() && (state == AuraState.OFF || !fresh)) {
                return;
            }
            aura = new Aura(packet);
            AURAS.put(packet.player(), aura);
        }
        boolean wasLit = aura.now != packet && aura.isLit();
        aura.now = packet;
        if (state.isLit()) {
            if (!wasLit) {
                aura.litSince = packet.since();
                aura.endedAt = -1;
                aura.pulsedAt = -1;
                if (fresh) {
                    aura.rise = play(packet.player(), ModSounds.KI_RISE.get(), RISE_VOLUME);
                }
                mc.getSoundManager().play(new Loop(packet.player(), aura));
            }
        } else if (aura.isLit()) {
            aura.endedAt = packet.since();
            if (aura.rise != null) {
                mc.getSoundManager().stop(aura.rise);
                aura.rise = null;
            }
            if (wasLit) {
                play(packet.player(), ModSounds.KI_END.get(), END_VOLUME);
            }
        }
        if ((state == AuraState.FULL || state == AuraState.CHANGED) && fresh) {
            aura.pulsedAt = packet.since();
            play(packet.player(), ModSounds.KI_IMPACT.get(), IMPACT_VOLUME);
        }
    }

    /** Efeitos não podem denunciar quem está invisível. */
    public static boolean isHidden(AbstractClientPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        return player.isSpectator() || player.isInvisible() && player != mc.player;
    }

    /** A aura ilumina quem está dentro dela, para o corpo continuar legível no escuro. */
    public static int light(AbstractClientPlayer player, int packedLight) {
        Aura aura = AURAS.get(player.getUUID());
        if (aura == null || isHidden(player)) {
            return packedLight;
        }
        int glow = Math.round(GLOW * aura.strength(player.level().getGameTime()));
        return LightTexture.pack(Math.max(LightTexture.block(packedLight), glow), LightTexture.sky(packedLight));
    }

    @Nullable
    private static AbstractClientPlayer find(UUID id) {
        var level = Minecraft.getInstance().level;
        return level != null && level.getPlayerByUUID(id) instanceof AbstractClientPlayer player ? player : null;
    }

    @Nullable
    private static SoundInstance play(UUID id, SoundEvent sound, float volume) {
        AbstractClientPlayer player = find(id);
        if (player == null || isHidden(player) || ClientConfig.aura().volume() == 0) {
            return null;
        }
        SoundInstance instance = new Follow(id, sound, volume);
        Minecraft.getInstance().getSoundManager().play(instance);
        return instance;
    }

    /** Chamado quando um raio acende. */
    private static void arcs(Map.Entry<UUID, Aura> entry, long time) {
        Aura aura = entry.getValue();
        int age = (int) (time - aura.litSince);
        if (aura.isLit() && aura.form().ordinal() >= SaiyanForm.SSJ2.ordinal() && ClientConfig.aura().showsBolts()
                && AuraMath.isBoltCycleStart(age)) {
            play(entry.getKey(), ModSounds.KI_ARC.get(), ARC_VOLUME);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) {
            return;
        }
        long time = mc.level.getGameTime();
        AURAS.entrySet().removeIf(entry -> {
            Aura aura = entry.getValue();
            aura.absent = find(entry.getKey()) == null ? aura.absent + 1 : 0;
            arcs(entry, time);
            return aura.absent > FORGET_TICKS || aura.isOver(time);
        });
    }

    /** Som preso a um jogador. */
    private static class Follow extends AbstractTickableSoundInstance {
        protected final UUID id;
        private final float full;

        Follow(UUID id, SoundEvent sound, float volume) {
            super(sound, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.id = id;
            full = volume;
            place();
        }

        protected void place() {
            AbstractClientPlayer player = find(id);
            boolean heard = player != null && !isHidden(player);
            volume = heard ? full * ClientConfig.aura().volume() / 100F : 0;
            if (heard) {
                x = player.getX();
                y = player.getY();
                z = player.getZ();
            }
        }

        @Override
        public void tick() {
            place();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }

    /** Fluxo contínuo: para sozinho quando a aura apaga, some ou é trocada por outra. */
    private static final class Loop extends Follow {
        private final Aura aura;
        private final long since;

        Loop(UUID id, Aura aura) {
            super(id, ModSounds.KI_LOOP.get(), LOOP_VOLUME);
            this.aura = aura;
            since = aura.litSince;
            looping = true;
            delay = 0;
        }

        @Override
        public void tick() {
            if (AURAS.get(id) != aura || !aura.isLit() || aura.litSince != since) {
                stop();
            } else {
                place();
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        AuraTextures.preload();
        sendHues();
    }

    public static void sendHues() {
        ModNetwork.sendToServer(new AuraHuesPacket(ClientConfig.aura().hues()));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        AURAS.clear();
    }
}
