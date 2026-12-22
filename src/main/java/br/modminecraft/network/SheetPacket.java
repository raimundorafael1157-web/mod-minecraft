package br.modminecraft.network;

import br.modminecraft.client.screen.rpg.ClientSheet;
import br.modminecraft.rpg.Attribute;
import br.modminecraft.rpg.Sheet;
import br.modminecraft.rpg.SheetStore;
import br.modminecraft.transformation.FormConfig;
import br.modminecraft.transformation.FormStats;
import br.modminecraft.transformation.SaiyanForm;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.math.BigInteger;
import java.util.EnumMap;
import java.util.Map;

/** Ficha do próprio jogador, o resultado da compra que a mudou e os números das formas neste servidor. */
public record SheetPacket(Sheet sheet, SheetStore.Result result, Map<SaiyanForm, FormStats> forms) {
    private static final int MAX_BYTES = SheetStore.MAX_DIGITS / 2;

    public static SheetPacket of(Sheet sheet, SheetStore.Result result) {
        Map<SaiyanForm, FormStats> forms = new EnumMap<>(SaiyanForm.class);
        for (SaiyanForm form : SaiyanForm.values()) {
            forms.put(form, FormConfig.of(form));
        }
        return new SheetPacket(sheet, result, forms);
    }

    void write(FriendlyByteBuf buf) {
        buf.writeEnum(result);
        write(buf, sheet.tp());
        for (Attribute attribute : Attribute.values()) {
            write(buf, sheet.bought(attribute));
            write(buf, sheet.practiced(attribute));
            buf.writeVarInt(sheet.xp(attribute));
        }
        for (SaiyanForm form : SaiyanForm.values()) {
            FormStats stats = forms.get(form);
            buf.writeVarInt(stats.kiPerSecond());
            buf.writeDouble(stats.damage());
            buf.writeDouble(stats.defense());
            buf.writeDouble(stats.speed());
        }
    }

    private static void write(FriendlyByteBuf buf, BigInteger value) {
        buf.writeByteArray(value.toByteArray());
    }

    private static BigInteger readNumber(FriendlyByteBuf buf) {
        return new BigInteger(buf.readByteArray(MAX_BYTES));
    }

    static SheetPacket read(FriendlyByteBuf buf) {
        SheetStore.Result result = buf.readEnum(SheetStore.Result.class);
        Sheet sheet = new Sheet();
        sheet.setTp(readNumber(buf));
        for (Attribute attribute : Attribute.values()) {
            sheet.set(attribute, readNumber(buf), readNumber(buf), buf.readVarInt());
        }
        Map<SaiyanForm, FormStats> forms = new EnumMap<>(SaiyanForm.class);
        for (SaiyanForm form : SaiyanForm.values()) {
            forms.put(form, new FormStats(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        return new SheetPacket(sheet, result, forms);
    }

    void handle(NetworkEvent.Context context) {
        ClientSheet.onSync(this);
    }
}
