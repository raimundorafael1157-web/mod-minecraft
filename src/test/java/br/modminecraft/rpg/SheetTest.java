package br.modminecraft.rpg;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class SheetTest {
    private static final Attribute FORCA = Attribute.FORCA;

    private static BigInteger number(JsonObject from, String key) {
        return new BigInteger(from.get(key).getAsString());
    }

    /** Casos do lote 08. O mesmo número repetido é o mesmo toque entregue duas vezes. */
    @Test
    void designCases() throws Exception {
        JsonObject file;
        try (var reader = new InputStreamReader(getClass().getResourceAsStream("/rpg_compras.json"), StandardCharsets.UTF_8)) {
            file = JsonParser.parseReader(reader).getAsJsonObject();
        }
        int checked = 0;
        for (JsonElement element : file.getAsJsonArray("casos")) {
            JsonObject sample = element.getAsJsonObject();
            JsonObject expected = sample.getAsJsonObject("esperado");
            Sheet sheet = new Sheet();
            sheet.set(FORCA, number(sample, "comprados"), number(sample, "pratica"), sample.has("xp") ? sample.get("xp").getAsInt() : 0);
            if (sample.has("pressoes")) {
                sheet.setTp(number(sample, "tp"));
                int last = 0;
                for (JsonElement press : sample.getAsJsonArray("pressoes")) {
                    if (press.getAsInt() > last) {
                        last = press.getAsInt();
                        sheet.buy(FORCA);
                    }
                }
                assertEquals(number(expected, "comprados"), sheet.bought(FORCA), sample.toString());
                assertEquals(number(expected, "total"), sheet.total(FORCA), sample.toString());
                assertEquals(number(expected, "tp"), sheet.tp(), sample.toString());
                assertEquals(number(expected, "proximo_custo"), sheet.cost(FORCA), sample.toString());
            } else {
                sheet.practice(FORCA, sample.get("xp_recebido").getAsInt());
                assertEquals(expected.get("xp").getAsInt(), sheet.xp(FORCA));
            }
            assertEquals(number(expected, "pratica"), sheet.practiced(FORCA), sample.toString());
            checked++;
        }
        assertEquals(37, checked);
    }

    @Test
    void levelMatchesTheExampleSheet() {
        Sheet sheet = new Sheet();
        assertEquals(BigInteger.ONE, sheet.level());
        int[] points = {10, 9, 10, 12, 8, 10, 10, 11};
        for (Attribute attribute : Attribute.values()) {
            sheet.set(attribute, BigInteger.valueOf(points[attribute.ordinal()]), BigInteger.ZERO, 0);
        }
        assertEquals(BigInteger.valueOf(11), sheet.level());
        assertEquals(BigInteger.valueOf(12), sheet.highest());
    }
}
