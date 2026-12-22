package br.modminecraft.registry;

import br.modminecraft.ModMinecraft;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ModMinecraft.MOD_ID);

    public static final RegistryObject<Item> TEST_BLOCK = ITEMS.register("test_block",
            () -> new BlockItem(ModBlocks.TEST_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<Item> IRAM_SPAWN_EGG = ITEMS.register("iram_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.IRAM, 0x1F6F6B, 0xE0913A, new Item.Properties()));
    public static final RegistryObject<Item> SURI_SPAWN_EGG = ITEMS.register("suri_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SURI, 0x8A3B2E, 0x5FD0C8, new Item.Properties()));

    private ModItems() {}
}
