package br.modminecraft.planet;

import br.modminecraft.ModMinecraft;
import br.modminecraft.world.ModDimensions;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/** Protótipo da gravidade. /kaio raio leva ao planeta; /kaio peso gravidade velocidade ajusta; /kaio registrar grava o caminho. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class PlanetCommand {
    private PlanetCommand() {}

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        if (!ModList.get().isLoaded("gravitychanger")) {
            return;
        }
        event.getDispatcher().register(Commands.literal("kaio").requires(source -> source.hasPermission(2))
                .then(Commands.argument("raio", IntegerArgumentType.integer(1))
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Planet.ALL.stream().map(planet -> "" + planet.radius()), builder))
                        .executes(context -> visit(context.getSource(), IntegerArgumentType.getInteger(context, "raio"))))
                .then(Commands.literal("peso").then(Commands.argument("gravidade", DoubleArgumentType.doubleArg(0.1, 20))
                        .then(Commands.argument("velocidade", DoubleArgumentType.doubleArg(0.1, 3)).executes(context -> {
                            PlanetGravity.setWeight(context.getSource().getServer().getLevel(ModDimensions.KAIO),
                                    DoubleArgumentType.getDouble(context, "gravidade"), DoubleArgumentType.getDouble(context, "velocidade"));
                            return 1;
                        }))))
                .then(Commands.literal("registrar").executes(context -> {
                    PlanetGravity.trace = !PlanetGravity.trace;
                    return 1;
                })));
    }

    private static int visit(CommandSourceStack source, int radius) throws CommandSyntaxException {
        ServerLevel level = source.getServer().getLevel(ModDimensions.KAIO);
        for (Planet planet : Planet.ALL) {
            if (planet.radius() == radius && level != null) {
                build(level, planet);
                source.getPlayerOrException().teleportTo(level, planet.center().x, planet.center().y + radius + 1.5, planet.center().z, 0, 20);
                return 1;
            }
        }
        source.sendFailure(Component.literal("Tamanhos: 10, 16, 24, 32, 48"));
        return 0;
    }

    /** Casca de quatro blocos. Um caminho dá a volta pelos polos, e as listras ajudam a enxergar a curva. */
    private static void build(ServerLevel level, Planet planet) {
        BlockPos center = BlockPos.containing(planet.center());
        int r = planet.radius();
        if (!level.isEmptyBlock(center.above(r))) {
            return;
        }
        for (BlockPos offset : BlockPos.betweenClosed(-r, -r, -r, r, r, r)) {
            double distance = Math.sqrt(offset.distSqr(BlockPos.ZERO));
            if (distance < r + 0.5 && distance > r - 4) {
                level.setBlock(center.offset(offset), block(offset), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static BlockState block(BlockPos offset) {
        if (Math.abs(offset.getX()) <= 1) {
            return Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        }
        return (Math.floorMod(offset.getZ(), 8) == 0 ? Blocks.LIME_CONCRETE : Blocks.MOSS_BLOCK).defaultBlockState();
    }
}
