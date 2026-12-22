package br.modminecraft.input;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Associação ação → botão. Cada botão pertence a no máximo uma ação: ao repetir, as duas trocam. */
public final class PadBindings {
    private final Map<CombatAction, PadButton> buttons = new EnumMap<>(CombatAction.class);

    public PadBindings() {
        reset();
    }

    public void reset() {
        for (CombatAction action : CombatAction.values()) {
            buttons.put(action, action.defaultButton());
        }
    }

    public PadButton get(CombatAction action) {
        return buttons.get(action);
    }

    /** O botão GUIDE é recusado: o sistema costuma capturá-lo, e a ação ficaria inacessível. */
    public void bind(CombatAction action, PadButton button) {
        if (button == PadButton.GUIDE) {
            return;
        }
        PadButton previous = buttons.get(action);
        for (CombatAction other : CombatAction.values()) {
            if (other != action && buttons.get(other) == button) {
                buttons.put(other, previous);
            }
        }
        buttons.put(action, button);
    }

    public Set<CombatAction> resolve(PadState state) {
        EnumSet<CombatAction> down = EnumSet.noneOf(CombatAction.class);
        buttons.forEach((action, button) -> {
            if (state.isDown(button)) {
                down.add(action);
            }
        });
        return down;
    }

    public List<String> serialize() {
        List<String> lines = new ArrayList<>();
        buttons.forEach((action, button) -> lines.add(action.id() + "=" + button.name()));
        return lines;
    }

    /** Ignora entradas inválidas, mantendo o padrão delas. */
    public void deserialize(List<? extends String> lines) {
        reset();
        for (String line : lines) {
            String[] parts = line.split("=", 2);
            for (CombatAction action : CombatAction.values()) {
                if (parts.length == 2 && action.id().equals(parts[0].trim())) {
                    try {
                        bind(action, PadButton.valueOf(parts[1].trim()));
                    } catch (IllegalArgumentException ignored) {
                        // Botão desconhecido no arquivo: mantém o padrão.
                    }
                }
            }
        }
    }
}
