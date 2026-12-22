package br.modminecraft;

import br.modminecraft.appearance.HairFit;
import br.modminecraft.appearance.Race;
import br.modminecraft.appearance.SkinSource;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.input.CombatAction;
import br.modminecraft.input.PadProfile;
import br.modminecraft.transformation.SaiyanForm;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** As duas traduções têm as mesmas chaves, e elas são exatamente as que o código usa. */
class LangTest {
    private static final Path SOURCES = Path.of("src/main/java");
    private static final Path LANG = Path.of("src/main/resources/assets", ModMinecraft.MOD_ID, "lang");
    private static final Pattern ENTRY = Pattern.compile("(?m)^\\s*\"([^\"]+)\"\\s*:");
    private static final Pattern FORMAT = Pattern.compile("%(?:\\d+\\$)?[a-zA-Z%]?");
    private static final Pattern KEY_IN_CODE = Pattern.compile("\"((?:key\\.categories|itemGroup|action|gui|hud|key|message|screen|tooltip|subtitles)\\."
            + ModMinecraft.MOD_ID + "[a-z0-9_.]*)\"");

    /** Chaves montadas em tempo de execução: trecho fixo no código e o que pode vir depois dele. */
    private static Map<String, List<String>> dynamicKeys() throws IOException {
        return Map.of(
                "action.modminecraft.", Stream.of(CombatAction.values()).map(CombatAction::id).toList(),
                "gui.modminecraft.icons.", names(PadProfile.values()),
                "gui.modminecraft.appearance.tail.", List.of("on", "off"),
                "gui.modminecraft.appearance.", Stream.of(prefixed("race", Race.values()), prefixed("skin", SkinSource.values()),
                        prefixed("fit", HairFit.values())).flatMap(List::stream).toList(),
                "message.modminecraft.form.", names(SaiyanForm.values()),
                "gui.modminecraft.result.", names(DuelMatch.Outcome.values()),
                "message.modminecraft.duel_", names(Stream.of(DuelManager.StartResult.values())
                        .filter(result -> result != DuelManager.StartResult.STARTED).toArray(Enum<?>[]::new)),
                "key.modminecraft.", find(source("client/input/ModKeys.java"), "= key\\(\"([a-z_]+)\""));
    }

    private static List<String> prefixed(String group, Enum<?>[] values) {
        return names(values).stream().map(name -> group + "." + name).toList();
    }

    private static List<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(value -> value.name().toLowerCase(Locale.ROOT)).toList();
    }

    private static String source(String file) throws IOException {
        return Files.readString(SOURCES.resolve("br/modminecraft").resolve(file));
    }

    private static List<String> find(String text, String regex) {
        List<String> found = new ArrayList<>();
        Matcher matcher = Pattern.compile(regex).matcher(text);
        while (matcher.find()) {
            found.add(matcher.group(1));
        }
        assertFalse(found.isEmpty(), "nada encontrado com " + regex);
        return found;
    }

    private static TreeSet<String> keysUsedByCode() throws IOException {
        Map<String, List<String>> dynamic = dynamicKeys();
        TreeSet<String> used = new TreeSet<>();
        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                Matcher matcher = KEY_IN_CODE.matcher(Files.readString(file));
                while (matcher.find()) {
                    String key = matcher.group(1);
                    if (key.endsWith(".") || key.endsWith("_")) {
                        assertTrue(dynamic.containsKey(key), "chave montada sem lista em dynamicKeys(): " + key + " em " + file);
                        dynamic.get(key).forEach(suffix -> used.add(key + suffix));
                    } else {
                        used.add(key);
                    }
                }
            }
        }
        assertTrue(source("registry/ModTabs.java").contains("\"itemGroup.\" + ModMinecraft.MOD_ID"), "nome da aba mudou");
        used.add("itemGroup.modminecraft");
        // Nomes que o Minecraft monta a partir do registro.
        find(source("registry/ModBlocks.java"), "\\.register\\(\"([a-z_]+)\"").forEach(id -> used.add("block.modminecraft." + id));
        find(source("registry/ModEntities.java"), "\\.register\\(\"([a-z_]+)\"").forEach(id -> used.add("entity.modminecraft." + id));
        find(source("registry/ModItems.java"), "\\.register\\(\"([a-z_]+_egg)\"").forEach(id -> used.add("item.modminecraft." + id));
        return used;
    }

    private static Map<String, String> load(String language) throws IOException {
        String json = Files.readString(LANG.resolve(language + ".json"));
        Map<String, String> entries = new TreeMap<>();
        JsonParser.parseString(json).getAsJsonObject().asMap().forEach((key, value) -> entries.put(key, value.getAsString()));
        assertEquals(entries.size(), find(json, ENTRY.pattern()).size(), "chave repetida em " + language);
        return entries;
    }

    private static List<String> formats(String text) {
        return FORMAT.matcher(text).results().map(result -> result.group()).sorted().toList();
    }

    @Test
    void bothLanguagesHaveTheSameKeysAndFormats() throws IOException {
        Map<String, String> pt = load("pt_br");
        Map<String, String> en = load("en_us");
        assertEquals(String.join("\n", pt.keySet()), String.join("\n", en.keySet()));
        pt.forEach((key, text) -> {
            assertFalse(text.isBlank() || en.get(key).isBlank(), "texto vazio: " + key);
            assertEquals(formats(text), formats(en.get(key)), key);
            // O Minecraft só aceita %s e %%; qualquer outro faz o texto aparecer cru na tela.
            formats(text).forEach(format -> assertTrue(format.equals("%%") || format.matches("%(\\d+\\$)?s"), key + ": " + format));
        });
    }

    @Test
    void translationsAreExactlyTheKeysUsedByTheCode() throws IOException {
        TreeSet<String> missing = keysUsedByCode();
        missing.removeAll(load("pt_br").keySet());
        assertTrue(missing.isEmpty(), "sem tradução: " + missing);
        TreeSet<String> unused = new TreeSet<>(load("pt_br").keySet());
        unused.removeAll(keysUsedByCode());
        assertTrue(unused.isEmpty(), "sem uso no código: " + unused);
    }
}
