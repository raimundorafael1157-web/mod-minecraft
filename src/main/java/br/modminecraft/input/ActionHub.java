package br.modminecraft.input;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Une teclado/mouse e controle em uma só lista de ações. A mesma ação vinda de duas fontes
 * conta uma vez, então nunca gera comandos duplicados.
 */
public final class ActionHub {
    public enum Source { KEYBOARD, GAMEPAD }

    /** @param cancelled solta forçada (tela aberta, janela sem foco, controle perdido): não deve disparar o golpe */
    public record Edge(CombatAction action, boolean pressed, boolean cancelled) {
        public Edge(CombatAction action, boolean pressed) {
            this(action, pressed, false);
        }
    }

    private final Map<Source, EnumSet<CombatAction>> down = new EnumMap<>(Source.class);
    /** Botões que já estavam pressionados na troca de contexto; só voltam a valer depois de soltos. */
    private final Map<Source, EnumSet<CombatAction>> blocked = new EnumMap<>(Source.class);
    private final int[] heldTicks = new int[CombatAction.values().length];
    private final List<Edge> edges = new ArrayList<>();

    public ActionHub() {
        for (Source source : Source.values()) {
            down.put(source, EnumSet.noneOf(CombatAction.class));
            blocked.put(source, EnumSet.noneOf(CombatAction.class));
        }
    }

    public void update(Source source, Set<CombatAction> rawDown) {
        apply(source, rawDown, false);
    }

    /**
     * @param tapped ações apertadas de novo desde a última leitura, mesmo que já soltas;
     *               sem isto, um toque mais curto que um quadro se perderia
     */
    public void update(Source source, Set<CombatAction> rawDown, Set<CombatAction> tapped) {
        if (!tapped.isEmpty()) {
            EnumSet<CombatAction> step = EnumSet.noneOf(CombatAction.class);
            step.addAll(rawDown);
            step.removeAll(tapped);
            update(source, step);
            step.addAll(tapped);
            update(source, step);
        }
        update(source, rawDown);
    }

    private void apply(Source source, Set<CombatAction> rawDown, boolean cancelled) {
        EnumSet<CombatAction> stillBlocked = blocked.get(source);
        stillBlocked.retainAll(rawDown);
        EnumSet<CombatAction> effective = EnumSet.noneOf(CombatAction.class);
        effective.addAll(rawDown);
        effective.removeAll(stillBlocked);

        EnumSet<CombatAction> before = allDown();
        down.put(source, effective);
        EnumSet<CombatAction> after = allDown();
        for (CombatAction action : CombatAction.values()) {
            if (before.contains(action) != after.contains(action)) {
                edges.add(new Edge(action, after.contains(action), cancelled));
                heldTicks[action.ordinal()] = 0;
            }
        }
    }

    /** Fonte perdida (controle desconectado): solta com segurança tudo o que ela mantinha pressionado. */
    public void disconnect(Source source) {
        apply(source, EnumSet.noneOf(CombatAction.class), true);
        blocked.get(source).clear();
    }

    /** Troca de contexto (abrir ou fechar tela): solta tudo e exige novo aperto. */
    public void suspend(Source source, Set<CombatAction> rawDown) {
        blocked.get(source).addAll(rawDown);
        apply(source, rawDown, true);
    }

    public void tick() {
        for (CombatAction action : allDown()) {
            heldTicks[action.ordinal()]++;
        }
    }

    public boolean isDown(CombatAction action) {
        return down.values().stream().anyMatch(set -> set.contains(action));
    }

    public boolean isDown(Source source, CombatAction action) {
        return down.get(source).contains(action);
    }

    public int heldTicks(CombatAction action) {
        return heldTicks[action.ordinal()];
    }

    public List<Edge> drain() {
        List<Edge> result = List.copyOf(edges);
        edges.clear();
        return result;
    }

    private EnumSet<CombatAction> allDown() {
        EnumSet<CombatAction> all = EnumSet.noneOf(CombatAction.class);
        down.values().forEach(all::addAll);
        return all;
    }
}
