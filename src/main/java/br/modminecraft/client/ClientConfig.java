package br.modminecraft.client;

import br.modminecraft.input.PadBindings;
import br.modminecraft.input.PadProfile;
import br.modminecraft.input.StickMath;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/** Opções do cliente, salvas em config/modminecraft-client.toml. */
public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue DEAD_ZONE;
    private static final ForgeConfigSpec.IntValue SENSITIVITY;
    private static final ForgeConfigSpec.EnumValue<PadProfile> PROFILE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> BINDINGS;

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
