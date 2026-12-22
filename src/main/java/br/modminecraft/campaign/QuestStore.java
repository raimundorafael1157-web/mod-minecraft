package br.modminecraft.campaign;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Guarda o diário junto da ficha, nos dados do jogador: progresso e prêmio vão para o disco no mesmo arquivo. */
final class QuestStore {
    private static final String TAG = "modminecraft_campanha";
    private static final int VERSION = 1;

    private QuestStore() {}

    static QuestLog get(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(TAG);
        CompoundTag saved = tag.getCompound("aceitas");
        Map<String, Integer> accepted = new HashMap<>();
        saved.getAllKeys().forEach(id -> accepted.put(id, saved.getInt(id)));
        List<String> done = tag.getList("concluidas", Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
        return QuestLog.restore(accepted, done, tag.getString("acompanhada"));
    }

    static void set(ServerPlayer player, QuestLog log) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("versao", VERSION);
        CompoundTag accepted = new CompoundTag();
        log.accepted().forEach(accepted::putInt);
        tag.put("aceitas", accepted);
        ListTag done = new ListTag();
        log.done().forEach(id -> done.add(StringTag.valueOf(id)));
        tag.put("concluidas", done);
        tag.putString("acompanhada", log.tracked());
        CompoundTag data = player.getPersistentData();
        CompoundTag kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        kept.put(TAG, tag);
        data.put(Player.PERSISTED_NBT_TAG, kept);
    }
}
