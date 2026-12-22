package br.modminecraft.campaign;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Missões lidas de campanha/missoes.json, conferidas antes de valer. A ordem do arquivo é a do diário. */
public final class QuestBook {
    private static final Map<String, Quest> QUESTS = parse(CampaignFiles.read("missoes.json"), Places.ids());

    private QuestBook() {}

    /** Uma missão só pode exigir outras que vieram antes dela, o que também impede dependência circular. */
    static Map<String, Quest> parse(JsonArray entries, Set<String> places) {
        Map<String, Quest> quests = new LinkedHashMap<>();
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            String id = entry.get("id").getAsString();
            List<String> requires = new ArrayList<>();
            entry.getAsJsonArray("requires").forEach(required -> requires.add(required.getAsString()));
            Quest quest = new Quest(id, switch (entry.get("category").getAsString()) {
                case "story" -> Quest.Category.STORY;
                case "training" -> Quest.Category.TRAINING;
                case "side" -> Quest.Category.OPTIONAL;
                default -> throw new IllegalArgumentException(id + ": categoria desconhecida");
            }, entry.has("saga") && !entry.get("saga").isJsonNull() ? entry.get("saga").getAsInt() : 0, List.copyOf(requires), entry.get("location").getAsString(),
                    QuestEvent.valueOf(entry.get("event").getAsString().toUpperCase(Locale.ROOT)), entry.get("target").getAsInt(),
                    entry.get("tp").getAsInt(), entry.has("form"));
            check(id.matches("[a-z][0-9]{2}") && !quests.containsKey(id), id, "nome inválido ou repetido");
            check(places.contains(quest.place()), id, "local desconhecido");
            check(quests.keySet().containsAll(requires), id, "exige uma missão que não veio antes");
            check(quest.target() > 0 && quest.tp() >= 0, id, "meta ou prêmio inválido");
            quests.put(id, quest);
        }
        return quests;
    }

    private static void check(boolean valid, String id, String problem) {
        if (!valid) {
            throw new IllegalArgumentException(id + ": " + problem);
        }
    }

    public static List<Quest> all() {
        return List.copyOf(QUESTS.values());
    }

    /** @return nulo se não existe */
    public static Quest get(String id) {
        return QUESTS.get(id);
    }
}
