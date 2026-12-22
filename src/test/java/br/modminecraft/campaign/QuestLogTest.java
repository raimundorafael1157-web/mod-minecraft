package br.modminecraft.campaign;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class QuestLogTest {
    private static void complete(QuestLog log, Quest quest) {
        assertTrue(log.accept(quest), quest.id());
        for (int i = 1; i < quest.target(); i++) {
            assertFalse(log.advance(quest, 1), quest.id());
        }
        assertTrue(log.advance(quest, 1), quest.id());
    }

    @Test
    void wholeCampaignPaysWhatTheDesignSays() {
        QuestLog log = new QuestLog();
        int[] paid = new int[Quest.Category.values().length];
        for (Quest quest : QuestBook.all()) {
            if (quest.category() == Quest.Category.STORY) {
                complete(log, quest);
                paid[0] += quest.tp();
            }
        }
        for (Quest quest : QuestBook.all()) {
            if (quest.category() != Quest.Category.STORY) {
                complete(log, quest);
                paid[quest.category().ordinal()] += quest.tp();
            }
        }
        assertArrayEquals(new int[] {900, 180, 120}, paid);
        assertEquals(27, log.done().size());
    }

    @Test
    void firstThreeOpenInOrderAndPayOnce() {
        QuestLog log = new QuestLog();
        Quest first = QuestBook.get("s01");
        Quest second = QuestBook.get("s02");
        assertTrue(log.isRevealed("iram"));
        assertFalse(log.isRevealed("kame"));
        assertFalse(log.accept(second));
        assertFalse(log.advance(first, 3), "contou sem aceitar");
        complete(log, first);
        assertFalse(log.advance(first, 3), "pagou duas vezes");
        assertFalse(log.accept(first), "aceitou de novo");
        complete(log, second);
        assertTrue(log.isRevealed("kame"));
        complete(log, QuestBook.get("s03"));
        assertEquals(QuestLog.State.AVAILABLE, log.state(QuestBook.get("s04")));
    }

    @Test
    void trackingOnlyMovesTheMarker() {
        QuestLog log = new QuestLog();
        complete(log, QuestBook.get("s01"));
        Quest story = QuestBook.get("s02");
        Quest training = QuestBook.get("t01");
        log.accept(story);
        log.accept(training);
        log.advance(training, 1);
        assertEquals("s02", log.tracked());
        assertTrue(log.track(training));
        assertEquals(QuestLog.State.ACCEPTED, log.state(story));
        assertEquals(1, log.count(training));
        assertFalse(log.track(QuestBook.get("s09")));
    }

    @Test
    void damagedSavesAreIgnored() {
        QuestLog log = QuestLog.restore(Map.of("s02", 999, "x99", 1, "s01", 2), List.of("s01", "nada"), "x99");
        assertEquals(Set.of("s01"), log.done());
        assertEquals(Map.of("s02", 0), log.accepted());
        assertEquals("", log.tracked());
    }

    /** O tempo só é acessível pelo Templo, então quem aparece no mapa é o Templo. */
    @Test
    void timeRoomLeadsToTheTemple() {
        assertEquals("kami", Places.routeTo("tempo"));
        assertEquals("kame", Places.routeTo("kame"));
    }

    private static void refuse(String json) {
        JsonArray entries = JsonParser.parseString(json).getAsJsonArray();
        assertThrows(IllegalArgumentException.class, () -> QuestBook.parse(entries, Set.of("iram")), json);
    }

    @Test
    void badBooksAreRefused() {
        String quest = "{\"id\":\"%s\",\"category\":\"story\",\"saga\":1,\"requires\":[%s],\"location\":\"%s\",\"event\":\"%s\",\"target\":%s,\"tp\":%s}";
        assertEquals(1, QuestBook.parse(JsonParser.parseString("[" + quest.formatted("s01", "", "iram", "guard", 3, 60) + "]").getAsJsonArray(), Set.of("iram")).size());
        refuse("[" + quest.formatted("s01", "\"s01\"", "iram", "guard", 3, 60) + "]");
        refuse("[" + quest.formatted("s01", "", "lua", "guard", 3, 60) + "]");
        refuse("[" + quest.formatted("s01", "", "iram", "danca", 3, 60) + "]");
        refuse("[" + quest.formatted("s01", "", "iram", "guard", 0, 60) + "]");
        refuse("[" + quest.formatted("s01", "", "iram", "guard", 3, -1) + "]");
        refuse("[" + quest.formatted("s01", "", "iram", "guard", 3, 60) + "," + quest.formatted("s01", "", "iram", "guard", 3, 60) + "]");
    }
}
