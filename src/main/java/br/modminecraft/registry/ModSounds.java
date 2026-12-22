package br.modminecraft.registry;

import br.modminecraft.ModMinecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Sons do mod; o alcance de cada um está em sounds.json. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ModMinecraft.MOD_ID);
    /** Começo da aura. */
    public static final RegistryObject<SoundEvent> KI_RISE = sound("ki.subida");
    /** Repete enquanto a aura está acesa. */
    public static final RegistryObject<SoundEvent> KI_LOOP = sound("ki.fluxo");
    /** Reserva cheia ou forma trocada. */
    public static final RegistryObject<SoundEvent> KI_IMPACT = sound("ki.impacto");
    public static final RegistryObject<SoundEvent> KI_ARC = sound("ki.arco");
    public static final RegistryObject<SoundEvent> KI_END = sound("ki.fim");

    /** Golpes do duelo. */
    public static final RegistryObject<SoundEvent> IMPACT_PUNCH = sound("impacto.soco");
    public static final RegistryObject<SoundEvent> IMPACT_BLOCK = sound("impacto.bloqueio");
    public static final RegistryObject<SoundEvent> IMPACT_WIND = sound("impacto.vento");
    public static final RegistryObject<SoundEvent> IMPACT_BURST = sound("impacto.estouro");
    public static final RegistryObject<SoundEvent> IMPACT_WALL = sound("impacto.colisao");

    private ModSounds() {}

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ModMinecraft.MOD_ID, name)));
    }
}
