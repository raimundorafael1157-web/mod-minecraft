package br.modminecraft.campaign;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Dados da campanha que vão dentro do mod, iguais no cliente e no servidor. */
final class CampaignFiles {
    private static final String FOLDER = "/data/modminecraft/campanha/";

    private CampaignFiles() {}

    static JsonArray read(String file) {
        try (Reader reader = new InputStreamReader(CampaignFiles.class.getResourceAsStream(FOLDER + file), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
