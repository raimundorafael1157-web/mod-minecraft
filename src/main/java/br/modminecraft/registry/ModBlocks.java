package br.modminecraft.registry;

import br.modminecraft.ModMinecraft;
import br.modminecraft.world.TimeDoorBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ModMinecraft.MOD_ID);

    /** Bloco provisório: serve só para confirmar no jogo que o mod carregou. */
    public static final RegistryObject<Block> TEST_BLOCK = BLOCKS.register("test_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS)));

    /** Não quebra: é a única entrada e a única saída da Sala do Tempo. */
    public static final RegistryObject<Block> TIME_DOOR = BLOCKS.register("time_door",
            () -> new TimeDoorBlock(BlockBehaviour.Properties.of().strength(-1, 3600000).lightLevel(state -> 10).noLootTable()));

    private ModBlocks() {}
}
