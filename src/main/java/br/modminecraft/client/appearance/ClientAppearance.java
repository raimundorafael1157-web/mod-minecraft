package br.modminecraft.client.appearance;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
import br.modminecraft.appearance.SkinSource;
import br.modminecraft.client.screen.AppearanceScreen;
import br.modminecraft.transformation.SaiyanForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Aparências conhecidas pelo cliente, como o servidor informou. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID, value = Dist.CLIENT)
public final class ClientAppearance {
    private static final Map<SaiyanForm, ResourceLocation> WIDE = textures("wide");
    private static final Map<SaiyanForm, ResourceLocation> SLIM = textures("slim");
    private static final Map<SkinSource, ResourceLocation> OUTFIT_WIDE = outfits("wide");
    private static final Map<SkinSource, ResourceLocation> OUTFIT_SLIM = outfits("slim");
    private static final Map<UUID, Appearance> KNOWN = new HashMap<>();
    /** Só quem está fora da base. */
    private static final Map<UUID, SaiyanForm> FORMS = new HashMap<>();
    /** Ticks de preparação já mostrados de quem está reunindo energia. */
    private static final Map<UUID, Integer> CHARGING = new HashMap<>();
    @Nullable
    private static Appearance preview;
    private static boolean askFirstTime;

    private ClientAppearance() {}

    private static Map<SaiyanForm, ResourceLocation> textures(String arms) {
        Map<SaiyanForm, ResourceLocation> textures = new EnumMap<>(SaiyanForm.class);
        for (SaiyanForm form : SaiyanForm.values()) {
            textures.put(form, new ResourceLocation(ModMinecraft.MOD_ID,
                    "textures/entity/saiyan/" + form.name().toLowerCase(Locale.ROOT) + "_" + arms + ".png"));
        }
        return textures;
    }

    private static Map<SkinSource, ResourceLocation> outfits(String arms) {
        Map<SkinSource, ResourceLocation> textures = new EnumMap<>(SkinSource.class);
        for (SkinSource skin : SkinSource.values()) {
            if (skin.isOutfit()) {
                textures.put(skin, new ResourceLocation(ModMinecraft.MOD_ID,
                        "textures/entity/treino/" + skin.name().toLowerCase(Locale.ROOT) + "_" + arms + ".png"));
            }
        }
        return textures;
    }

    public static void onSync(UUID player, Optional<Appearance> appearance) {
        appearance.ifPresentOrElse(value -> KNOWN.put(player, value), () -> KNOWN.remove(player));
        if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.getUUID().equals(player)) {
            askFirstTime = appearance.isEmpty();
        }
    }

    public static void onForm(UUID id, SaiyanForm form, boolean preparing) {
        SaiyanForm before = form == SaiyanForm.BASE ? FORMS.remove(id) : FORMS.put(id, form);
        if (preparing) {
            CHARGING.putIfAbsent(id, 0);
        } else {
            CHARGING.remove(id);
        }
        // Só a troca feita agora solta o clarão; quem já chega transformado não.
        if (preparing && form != SaiyanForm.BASE && form != before && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getPlayerByUUID(id) instanceof AbstractClientPlayer player) {
            FormEffects.change(player);
        }
    }

    /** @return tick da preparação em curso, a partir de 0, ou -1 se não está preparando */
    static int nextChargeTick(AbstractClientPlayer player) {
        Integer tick = CHARGING.computeIfPresent(player.getUUID(), (id, value) -> value + 1);
        return tick == null ? -1 : tick - 1;
    }

    public static SaiyanForm formOf(AbstractClientPlayer player) {
        return FORMS.getOrDefault(player.getUUID(), SaiyanForm.BASE);
    }

    public static Appearance of(AbstractClientPlayer player) {
        if (preview != null && player == Minecraft.getInstance().player) {
            return preview;
        }
        return KNOWN.getOrDefault(player.getUUID(), Appearance.HUMAN);
    }

    public static ResourceLocation skinOf(AbstractClientPlayer player) {
        SkinSource skin = of(player).skin();
        if (skin == SkinSource.ACCOUNT) {
            return player.getSkinTextureLocation();
        }
        boolean slim = isSlim(player);
        return skin.isOutfit() ? (slim ? OUTFIT_SLIM : OUTFIT_WIDE).get(skin) : (slim ? SLIM : WIDE).get(formOf(player));
    }

    public static boolean isSlim(AbstractClientPlayer player) {
        return "slim".equals(player.getModelName());
    }

    /** Desenha algo com uma escolha ainda não confirmada, sem mudar o que o resto do jogo vê. */
    public static void withPreview(Appearance appearance, Runnable drawing) {
        preview = appearance;
        try {
            drawing.run();
        } finally {
            preview = null;
        }
    }

    /** Na primeira entrada, a escolha abre assim que nenhuma outra tela estiver na frente. */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.phase == TickEvent.Phase.END && askFirstTime && minecraft.player != null
                && minecraft.screen == null && minecraft.getOverlay() == null) {
            askFirstTime = false;
            minecraft.setScreen(new AppearanceScreen(null));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        KNOWN.clear();
        FORMS.clear();
        CHARGING.clear();
        askFirstTime = false;
    }
}
