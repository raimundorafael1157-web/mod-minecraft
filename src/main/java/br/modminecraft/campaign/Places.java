package br.modminecraft.campaign;

import br.modminecraft.world.Landmarks;
import br.modminecraft.world.ModDimensions;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Pontos de conversa e de interação dentro das construções, em relação ao centro do piso de cada uma. */
public final class Places {
    /** @param landmark marco que dá o endereço; vazio na Sala do Tempo, que é sempre no mesmo lugar */
    private record Entry(String landmark, BlockPos foot, BlockPos visitor, @Nullable BlockPos interact) {}

    /**
     * Um local já com posição no mundo.
     *
     * @param foot     onde fica o anfitrião; o bloco embaixo dele é o ponto de conversa
     * @param visitor  onde o jogador chega, de frente para o anfitrião
     * @param interact objeto das missões de examinar
     */
    public record Place(String id, ResourceKey<Level> dimension, BlockPos foot, BlockPos visitor, @Nullable BlockPos interact) {}

    private static final BlockPos TIME_ROOM_CENTER = new BlockPos(8, 39, 8);
    private static final Map<String, Entry> ENTRIES = load();

    private Places() {}

    private static Map<String, Entry> load() {
        Map<String, Entry> entries = new LinkedHashMap<>();
        for (JsonElement element : CampaignFiles.read("locais.json")) {
            JsonObject entry = element.getAsJsonObject();
            entries.put(entry.get("id").getAsString(), new Entry(entry.get("landmark").getAsString(), pos(entry.getAsJsonArray("foot")),
                    pos(entry.getAsJsonArray("visitor")), entry.has("interact") ? pos(entry.getAsJsonArray("interact")) : null));
        }
        return entries;
    }

    private static BlockPos pos(JsonArray array) {
        return new BlockPos(array.get(0).getAsInt(), array.get(1).getAsInt(), array.get(2).getAsInt());
    }

    public static Set<String> ids() {
        return ENTRIES.keySet();
    }

    /** @return nulo se a construção não tem lugar neste mundo */
    @Nullable
    public static Place find(String id) {
        Entry entry = ENTRIES.get(id);
        if (entry == null) {
            return null;
        }
        boolean timeRoom = entry.landmark().isEmpty();
        BlockPos center = timeRoom ? TIME_ROOM_CENTER : Landmarks.all().get(entry.landmark());
        return center == null ? null : new Place(id, timeRoom ? ModDimensions.TIME_ROOM : ModDimensions.TERRA, center.offset(entry.foot()),
                center.offset(entry.visitor()), entry.interact() == null ? null : center.offset(entry.interact()));
    }

    /** A Sala do Tempo só tem entrada pela porta do Templo, então o caminho até ela para lá. */
    public static String routeTo(String id) {
        return id.equals("tempo") ? "kami" : id;
    }
}
