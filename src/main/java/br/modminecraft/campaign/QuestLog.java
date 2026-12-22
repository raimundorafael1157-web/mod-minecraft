package br.modminecraft.campaign;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Diário de um personagem. Não depende do Minecraft. */
public final class QuestLog {
    public enum State { LOCKED, AVAILABLE, ACCEPTED, DONE }

    /** Missões aceitas e quanto já foi feito em cada uma. */
    private final Map<String, Integer> accepted = new TreeMap<>();
    private final Set<String> done = new LinkedHashSet<>();
    private String tracked = "";

    public State state(Quest quest) {
        if (done.contains(quest.id())) {
            return State.DONE;
        }
        if (accepted.containsKey(quest.id())) {
            return State.ACCEPTED;
        }
        return done.containsAll(quest.requires()) ? State.AVAILABLE : State.LOCKED;
    }

    public boolean accept(Quest quest) {
        if (state(quest) != State.AVAILABLE) {
            return false;
        }
        accepted.put(quest.id(), 0);
        Quest current = QuestBook.get(tracked);
        if (current == null || state(current) != State.ACCEPTED) {
            tracked = quest.id();
        }
        return true;
    }

    /** @return verdadeiro só na vez em que a missão se completa; é o que autoriza o prêmio */
    public boolean advance(Quest quest, int amount) {
        if (state(quest) != State.ACCEPTED || amount <= 0) {
            return false;
        }
        int count = accepted.get(quest.id()) + Math.min(amount, quest.target());
        if (count < quest.target()) {
            accepted.put(quest.id(), count);
            return false;
        }
        accepted.remove(quest.id());
        done.add(quest.id());
        if (tracked.equals(quest.id())) {
            tracked = "";
        }
        return true;
    }

    public int count(Quest quest) {
        return done.contains(quest.id()) ? quest.target() : accepted.getOrDefault(quest.id(), 0);
    }

    public boolean track(Quest quest) {
        State state = state(quest);
        if (state != State.AVAILABLE && state != State.ACCEPTED) {
            return false;
        }
        tracked = quest.id();
        return true;
    }

    /** Um local aparece no mapa quando alguma missão dele deixa de estar trancada. */
    public boolean isRevealed(String place) {
        return QuestBook.all().stream().anyMatch(quest -> state(quest) != State.LOCKED && Places.routeTo(quest.place()).equals(place));
    }

    public String tracked() {
        return tracked;
    }

    public Map<String, Integer> accepted() {
        return Map.copyOf(accepted);
    }

    public Set<String> done() {
        return Set.copyOf(done);
    }

    /** Leitura do que foi gravado ou recebido: o que não existe mais no livro é ignorado. */
    public static QuestLog restore(Map<String, Integer> accepted, Iterable<String> done, String tracked) {
        QuestLog log = new QuestLog();
        for (String id : done) {
            if (QuestBook.get(id) != null) {
                log.done.add(id);
            }
        }
        accepted.forEach((id, count) -> {
            Quest quest = QuestBook.get(id);
            if (quest != null && !log.done.contains(id)) {
                log.accepted.put(id, Math.max(0, Math.min(count, quest.target() - 1)));
            }
        });
        log.tracked = QuestBook.get(tracked) == null || log.done.contains(tracked) ? "" : tracked;
        return log;
    }
}
