package br.modminecraft.transformation;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Números das formas, em config/modminecraft-common.toml. Vale o arquivo do servidor; em um jogador, o do próprio computador.
 * Os multiplicadores saem em 1 até o projeto definir o balanceamento.
 */
public final class FormConfig {
    public static final ForgeConfigSpec SPEC;
    private static final double MAX_MULTIPLIER = 10;
    private static final Map<SaiyanForm, Entry> ENTRIES = new EnumMap<>(SaiyanForm.class);

    private record Entry(ForgeConfigSpec.IntValue ki, ForgeConfigSpec.DoubleValue damage,
                         ForgeConfigSpec.DoubleValue defense, ForgeConfigSpec.DoubleValue speed) {
        FormStats read() {
            return new FormStats(ki.get(), damage.get(), defense.get(), speed.get());
        }
    }

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Transformações do Saiyajin").push("formas");
        for (SaiyanForm form : SaiyanForm.values()) {
            if (form == SaiyanForm.BASE) {
                continue;
            }
            builder.push(form.name().toLowerCase(Locale.ROOT));
            ENTRIES.put(form, new Entry(
                    builder.comment("Ki gasto por segundo, de " + Transformation.MAX_KI)
                            .defineInRange("kiPorSegundo", form.defaults().kiPerSecond(), 0, Transformation.MAX_KI),
                    builder.comment("Multiplica o dano causado").defineInRange("dano", form.defaults().damage(), 0, MAX_MULTIPLIER),
                    builder.comment("Divide o dano recebido").defineInRange("defesa", form.defaults().defense(), 0.1, MAX_MULTIPLIER),
                    builder.comment("Multiplica a velocidade de movimento").defineInRange("velocidade", form.defaults().speed(), 0.1, 5)));
            builder.pop();
        }
        builder.pop();
        SPEC = builder.build();
    }

    private FormConfig() {}

    public static FormStats of(SaiyanForm form) {
        Entry entry = ENTRIES.get(form);
        return entry == null || !SPEC.isLoaded() ? form.defaults() : entry.read();
    }
}
