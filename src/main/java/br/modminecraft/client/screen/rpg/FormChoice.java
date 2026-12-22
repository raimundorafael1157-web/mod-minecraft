package br.modminecraft.client.screen.rpg;

import br.modminecraft.client.appearance.ClientAppearance;
import br.modminecraft.network.FormChoicePacket;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.transformation.SaiyanForm;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.Locale;

/** O que o jogador pode fazer com cada forma agora. O servidor confere de novo. */
final class FormChoice {
    private FormChoice() {}

    /** @return o motivo de não poder, ou nulo se pode */
    @Nullable
    static Component refusal(LocalPlayer player, SaiyanForm form) {
        SaiyanForm current = ClientAppearance.formOf(player);
        if (form != SaiyanForm.BASE && !ClientAppearance.of(player).canTransform()) {
            return ScrollBase.text("form.only_saiyan");
        }
        if (form == current) {
            return ScrollBase.text("form.current");
        }
        if (form == SaiyanForm.BASE) {
            return null;
        }
        if (ClientAppearance.isPreparing(player)) {
            return ScrollBase.text("form.preparing");
        }
        if (form.follows(current)) {
            return null;
        }
        return form.ordinal() < current.ordinal() ? ScrollBase.text("form.base_first")
                : ScrollBase.text("form.requires", name(SaiyanForm.values()[form.ordinal() - 1]));
    }

    static void send(SaiyanForm form) {
        ModNetwork.sendToServer(new FormChoicePacket(form));
    }

    static Component name(SaiyanForm form) {
        return Component.translatable("message.modminecraft.form." + form.name().toLowerCase(Locale.ROOT));
    }

    static Component shortName(SaiyanForm form) {
        return form == SaiyanForm.BASE ? name(form) : Component.literal("SSJ " + form.ordinal());
    }

    static String icon(SaiyanForm form) {
        return form.name().toLowerCase(Locale.ROOT);
    }
}
