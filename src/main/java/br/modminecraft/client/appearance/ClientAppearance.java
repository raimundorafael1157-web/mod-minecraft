package br.modminecraft.client.appearance;

import br.modminecraft.ModMinecraft;
import br.modminecraft.appearance.Appearance;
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
    private static final Map<UUID, Appearance> KNOWN = new HashMap<>();
    /** Só quem está fora da base. */
    private static final Map<UUID, SaiyanForm> FORMS = new HashMap<>();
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

    public static void onSync(UUID player, Optional<Appearance> appearance) {
        appearance.ifPresentOrElse(value -> KNOWN.put(player, value), () -> KNOWN.remove(player));
        if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.getUUID().equals(player)) {
            askFirstTime = appearance.isEmpty();
        }
    }

    public static void onForm(UUID player, SaiyanForm form) {
        if (form == SaiyanForm.BASE) {
            FORMS.remove(player);
        } else {
            FORMS.put(player, form);
        }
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
        if (!of(player).usesModSkin()) {
            return player.getSkinTextureLocation();
        }
        return (isSlim(player) ? SLIM : WIDE).get(formOf(player));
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
        askFirstTime = false;
    }
}
