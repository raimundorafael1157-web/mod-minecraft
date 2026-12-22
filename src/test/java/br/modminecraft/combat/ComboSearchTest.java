package br.modminecraft.combat;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static br.modminecraft.combat.AttackType.*;
import static org.junit.jupiter.api.Assertions.*;

/** Busca em todos os comandos possíveis: nenhuma sequência pode prender o adversário para sempre. */
class ComboSearchTest {
    /** Ticks livres abaixo disto não dão chance real de reagir; a busca os trata como se não existissem. */
    private static final int UNUSABLE_FREE_TICKS = 2;
    private static final List<Field> FIELDS = new ArrayList<>();

    static {
        for (Field field : Fighter.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
                field.setAccessible(true);
                FIELDS.add(field);
            }
        }
    }

    private enum Command {
        NONE, PRESS, RELEASE, TAP, GUARD, UNGUARD, GUARD_TAP, DODGE;

        void apply(Fighter f) {
            switch (this) {
                case NONE -> { }
                case PRESS -> f.pressAttack();
                case RELEASE -> f.releaseAttack();
                case TAP -> tap(f);
                case GUARD -> f.setGuard(true);
                case UNGUARD -> f.setGuard(false);
                case GUARD_TAP -> {
                    f.setGuard(true);
                    f.setGuard(false);
                    tap(f);
                }
                case DODGE -> f.dodge();
            }
        }
    }

    private static void tap(Fighter f) {
        f.pressAttack();
        f.releaseAttack();
    }

    private static Fighter copy(Fighter source) {
        try {
            Fighter target = new Fighter();
            for (Field field : FIELDS) {
                Object value = field.get(source);
                if (value instanceof Deque<?> deque) {
                    @SuppressWarnings("unchecked")
                    Deque<Object> own = (Deque<Object>) field.get(target);
                    own.addAll(deque);
                } else {
                    field.set(target, value);
                }
            }
            return target;
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }

    /** Tudo o que influencia o futuro; vida, idade e número do golpe não influenciam. */
    private static String key(Fighter f) {
        try {
            StringBuilder key = new StringBuilder();
            for (Field field : FIELDS) {
                switch (field.getName()) {
                    case "health", "age", "attackSerial" -> { }
                    case "stateTicks" -> {
                        boolean open = f.state() == FighterState.IDLE || f.state() == FighterState.GUARDING;
                        key.append(open ? 0 : f.stateTicks()).append(',');
                    }
                    default -> key.append(field.get(f)).append(',');
                }
            }
            return key.toString();
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }

    private static void heal(Fighter f) {
        try {
            Field health = Fighter.class.getDeclaredField("health");
            health.setAccessible(true);
            health.set(f, CombatBalance.MAX_HEALTH);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private record Node(Fighter attacker, Fighter victim, int freeTicks) {
        String id() {
            return key(attacker) + '|' + key(victim) + '|' + freeTicks;
        }
    }

    /** Maior dano possível a partir de cada situação; um ciclo significa combo infinito. */
    private static final class Search {
        final Map<String, Float> best = new HashMap<>();
        final Set<String> open = new HashSet<>();
        final Deque<String> path = new ArrayDeque<>();
        final boolean victimLands;

        Search(boolean victimLands) {
            this.victimLands = victimLands;
        }

        float explore(Node node) {
            String id = node.id();
            Float known = best.get(id);
            if (known != null) {
                return known;
            }
            assertTrue(open.add(id), () -> "combo infinito: " + path);
            float result = 0;
            for (Command command : Command.values()) {
                Fighter attacker = copy(node.attacker);
                Fighter victim = copy(node.victim);
                command.apply(attacker);
                attacker.tick(true);
                victim.tick(victimLands);
                boolean strikes = attacker.isStriking();
                path.addLast(command + (strikes ? "(" + attacker.attack() + ")" : ""));
                if (strikes) {
                    // O alvo pode só entrar no alcance num tick ativo posterior, o que encurta a recuperação restante.
                    result = Math.max(result, step(copy(attacker), copy(victim), node.freeTicks, false));
                }
                result = Math.max(result, step(attacker, victim, node.freeTicks, strikes));
                path.removeLast();
            }
            open.remove(id);
            best.put(id, result);
            return result;
        }

        private float step(Fighter attacker, Fighter victim, int freeTicks, boolean strikes) {
            float damage = 0;
            if (strikes) {
                attacker.spendStrike();
                if (victim.receive(attacker.attack(), true) != HitResult.EVADED) {
                    damage = attacker.attack().damage;
                    freeTicks = 0;
                }
                heal(victim);
            }
            if (!victim.state().isReeling() && ++freeTicks > UNUSABLE_FREE_TICKS) {
                return damage;
            }
            return damage + explore(new Node(attacker, victim, freeTicks));
        }
    }

    /** Todas as situações em que alguém pode estar com um golpe prestes a acertar, sem adversário por perto. */
    private static List<Fighter> everyStrike() {
        Map<String, Fighter> seen = new HashMap<>();
        Deque<Fighter> pending = new ArrayDeque<>();
        List<Fighter> strikes = new ArrayList<>();
        Fighter first = new Fighter();
        seen.put(key(first), first);
        pending.add(first);
        while (!pending.isEmpty()) {
            Fighter from = pending.poll();
            for (Command command : Command.values()) {
                Fighter next = copy(from);
                command.apply(next);
                next.tick(true);
                if (seen.putIfAbsent(key(next), next) == null) {
                    pending.add(next);
                    if (next.isStriking()) {
                        strikes.add(next);
                    }
                }
            }
        }
        return strikes;
    }

    @Test
    void noInfiniteCombo() {
        List<Fighter> openings = everyStrike();
        assertTrue(openings.size() > 50);
        for (boolean lands : new boolean[]{true, false}) {
            Search search = new Search(lands);
            float worst = 0;
            for (Fighter opening : openings) {
                for (boolean broken : new boolean[]{false, true}) {
                    Fighter victim = new Fighter();
                    if (broken) {
                        victim.setGuard(true);
                        for (int i = 0; i < 3; i++) victim.receive(CHARGED, true);
                        victim.releaseAll();
                        heal(victim);
                    }
                    worst = Math.max(worst, search.step(copy(opening), victim, 0, true));
                }
            }
            System.out.println("maior sequência presa (no chão=" + lands + "): " + worst + " de dano, " + search.best.size() + " situações");
            assertTrue(worst < CombatBalance.MAX_HEALTH * 0.7F, "uma só sequência causa " + worst);
        }
    }

    /**
     * Toques humanos (intervalo de 4 a 8 ticks, botão pressionado por 1 a 3) chegando com atraso de rede
     * variável de 1 a 3 ticks, em ordem. O adversário segura a defesa: se houver brecha, ele bloqueia.
     */
    @Test
    void humanTapsWithLatencyChainAllFourHits() {
        Random random = new Random(7);
        for (int trial = 0; trial < 20000; trial++) {
            boolean worstCase = trial % 2 == 0;
            Map<Integer, List<Boolean>> arrivals = new HashMap<>();
            int sent = 0;
            int last = 0;
            for (int i = 0; i < 12; i++) {
                int hold = 1 + random.nextInt(3);
                for (boolean pressed : new boolean[]{true, false}) {
                    int delay = worstCase ? 1 + 2 * random.nextInt(2) : 1 + random.nextInt(3);
                    last = Math.max(last, sent + (pressed ? 0 : hold) + delay);
                    arrivals.computeIfAbsent(last, k -> new ArrayList<>()).add(pressed);
                }
                sent += worstCase ? 8 : 4 + random.nextInt(5);
            }
            Fighter attacker = new Fighter();
            Fighter victim = new Fighter();
            List<AttackType> landed = new ArrayList<>();
            for (int t = 0; t < 120 && landed.size() < 4; t++) {
                for (boolean pressed : arrivals.getOrDefault(t, List.of())) {
                    if (pressed) attacker.pressAttack();
                    else attacker.releaseAttack();
                }
                attacker.tick(true);
                victim.tick(true);
                if (attacker.isStriking()) {
                    attacker.spendStrike();
                    assertEquals(HitResult.HIT, victim.receive(attacker.attack(), true), "tentativa " + trial + ": " + landed);
                    landed.add(attacker.attack());
                    victim.setGuard(true);
                }
            }
            assertEquals(List.of(JAB, CROSS, KICK, FINISHER), landed, "tentativa " + trial);
        }
    }
}
