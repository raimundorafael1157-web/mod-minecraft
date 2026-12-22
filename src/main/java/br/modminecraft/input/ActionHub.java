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

    public record Edge(CombatAction action, boolean pressed) {}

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
                edges.add(new Edge(action, after.contains(action)));
                heldTicks[action.ordinal()] = 0;
            }
        }
    }

    /** Fonte perdida (controle desconectado): solta com segurança tudo o que ela mantinha pressionado. */
    public void disconnect(Source source) {
        update(source, EnumSet.noneOf(CombatAction.class));
        blocked.get(source).clear();
    }

    /** Troca de contexto (abrir ou fechar tela): solta tudo e exige novo aperto. */
    public void suspend(Source source, Set<CombatAction> rawDown) {
        blocked.get(source).addAll(rawDown);
        update(source, rawDown);
    }

    public void tick() {
        for (CombatAction action : allDown()) {
            heldTicks[action.ordinal()]++;
        }
    }

    public boolean isDown(CombatAction action) {
        return down.values().stream().anyMatch(set -> set.contains(action));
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
