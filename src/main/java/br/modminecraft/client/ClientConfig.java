package br.modminecraft.client;

import br.modminecraft.client.render.AuraMath;
import br.modminecraft.input.PadBindings;
import br.modminecraft.input.PadProfile;
import br.modminecraft.input.StickMath;
import br.modminecraft.transformation.AuraHues;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Arrays;
import java.util.List;

/** Opções do cliente, salvas em config/modminecraft-client.toml. */
public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue DEAD_ZONE;
    private static final ForgeConfigSpec.IntValue SENSITIVITY;
    private static final ForgeConfigSpec.EnumValue<PadProfile> PROFILE;
    private static final ForgeConfigSpec.BooleanValue REDUCED_MOTION;
    private static final ForgeConfigSpec.BooleanValue IMPACT_SHAKE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> BINDINGS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> AURA_HUES;
    private static final ForgeConfigSpec.IntValue AURA_INTENSITY;
    private static final ForgeConfigSpec.BooleanValue AURA_BOLTS;
    private static final ForgeConfigSpec.BooleanValue AURA_STONES;
    private static final ForgeConfigSpec.BooleanValue AURA_CALM;
    private static final ForgeConfigSpec.IntValue AURA_VOLUME;
    private static final ForgeConfigSpec.EnumValue<AuraMath.Quality> AURA_QUALITY;
    /** Lida a cada quadro; refeita só quando o jogador confirma. */
    private static Aura aura;

    /**
     * Preferências da aura.
     *
     * @param hues      matiz por forma, -1 para o original
     * @param intensity opacidade, de 30 a 100
     * @param calm      movimento reduzido: sem raios, pedras nem pulsação
     * @param volume    de 0 a 100
     */
    public record Aura(int[] hues, int intensity, boolean bolts, boolean stones, boolean calm, int volume, AuraMath.Quality quality) {
        public static final int MIN_INTENSITY = 30;

        public static Aura defaults() {
            return new Aura(AuraHues.defaults(), 85, true, true, false, 70, AuraMath.Quality.HIGH);
        }

        public boolean showsBolts() {
            return bolts && !calm;
        }
    }

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("gamepad");
        DEAD_ZONE = builder.comment("Zona morta dos analógicos, em %")
                .defineInRange("deadZone", percent(StickMath.DEFAULT_DEAD_ZONE), 0, percent(StickMath.MAX_DEAD_ZONE));
        SENSITIVITY = builder.comment("Sensibilidade da câmera, em %")
                .defineInRange("sensitivity", percent(StickMath.DEFAULT_SENSITIVITY),
                        percent(StickMath.MIN_SENSITIVITY), percent(StickMath.MAX_SENSITIVITY));
        PROFILE = builder.comment("Ícones dos botões").defineEnum("icons", PadProfile.AUTO);
        BINDINGS = builder.comment("Botões por ação").defineList("bindings", new PadBindings().serialize(), String.class::isInstance);
        builder.pop();
        builder.push("interface");
        REDUCED_MOTION = builder.comment("Desliga as animações dos menus").define("reducedMotion", false);
        IMPACT_SHAKE = builder.comment("Tremor curto da câmera nos golpes; o movimento reduzido também o desliga").define("impactShake", true);
        builder.pop();
        Aura aura = Aura.defaults();
        builder.push("aura");
        AURA_HUES = builder.comment("Matiz por forma (base, ssj, ssj2, ssj3), em graus; -1 usa a cor original")
                .defineList("hues", Arrays.stream(aura.hues()).boxed().toList(), Integer.class::isInstance);
        AURA_INTENSITY = builder.comment("Opacidade, em %").defineInRange("intensity", aura.intensity(), Aura.MIN_INTENSITY, 100);
        AURA_BOLTS = builder.comment("Raios").define("bolts", aura.bolts());
        AURA_STONES = builder.comment("Pedras").define("stones", aura.stones());
        AURA_CALM = builder.comment("Movimento reduzido: sem raios, pedras nem pulsação").define("reducedMotion", aura.calm());
        AURA_VOLUME = builder.comment("Volume, em %").defineInRange("volume", aura.volume(), 0, 100);
        AURA_QUALITY = builder.comment("Quantidade de detalhes").defineEnum("quality", aura.quality());
        builder.pop();
        SPEC = builder.build();
    }

    private ClientConfig() {}

    private static int percent(float value) {
        return Math.round(value * 100);
    }

    public static int deadZonePercent() {
        return DEAD_ZONE.get();
    }

    public static int sensitivityPercent() {
        return SENSITIVITY.get();
    }

    public static boolean reducedMotion() {
        return REDUCED_MOTION.get();
    }

    public static boolean impactShake() {
        return IMPACT_SHAKE.get();
    }

    public static void setImpactShake(boolean value) {
        IMPACT_SHAKE.set(value);
    }

    public static Aura aura() {
        if (aura == null) {
            int[] hues = AURA_HUES.get().stream().mapToInt(Integer::intValue).toArray();
            aura = new Aura(AuraHues.sanitize(hues), AURA_INTENSITY.get(), AURA_BOLTS.get(), AURA_STONES.get(), AURA_CALM.get(),
                    AURA_VOLUME.get(), AURA_QUALITY.get());
        }
        return aura;
    }

    public static void setAura(Aura value) {
        aura = value;
        AURA_HUES.set(Arrays.stream(value.hues()).boxed().toList());
        AURA_INTENSITY.set(value.intensity());
        AURA_BOLTS.set(value.bolts());
        AURA_STONES.set(value.stones());
        AURA_CALM.set(value.calm());
        AURA_VOLUME.set(value.volume());
        AURA_QUALITY.set(value.quality());
    }

    public static PadProfile profile() {
        return PROFILE.get();
    }

    public static void setDeadZonePercent(int value) {
        DEAD_ZONE.set(Math.max(0, Math.min(percent(StickMath.MAX_DEAD_ZONE), value)));
    }

    public static void setSensitivityPercent(int value) {
        SENSITIVITY.set(Math.max(percent(StickMath.MIN_SENSITIVITY), Math.min(percent(StickMath.MAX_SENSITIVITY), value)));
    }

    public static void setProfile(PadProfile value) {
        PROFILE.set(value);
    }

    public static void loadBindings(PadBindings target) {
        target.deserialize(BINDINGS.get());
    }

    public static void saveBindings(PadBindings source) {
        BINDINGS.set(source.serialize());
    }

    public static void save() {
        SPEC.save();
    }
}
