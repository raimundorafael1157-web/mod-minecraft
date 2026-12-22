package br.modminecraft.world;

import br.modminecraft.ModMinecraft;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Para testar a Terra enquanto a chegada até ela não é definida. Exige comandos ativados.
 * /terra leva ao centro; /terra marcos lista; /terra marco nome leva até ele.
 */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class WorldCommand {
    /** Distância do centro do marco em que o visitante chega, para vê-lo inteiro. */
    private static final int VIEW_DISTANCE = 56;

    private WorldCommand() {}

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("terra").requires(source -> source.hasPermission(2))
                .executes(context -> visit(context.getSource(), BlockPos.ZERO, 0))
                .then(Commands.literal("marcos").executes(context -> list(context.getSource())))
                .then(Commands.literal("marco").then(Commands.argument("nome", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Landmarks.all().keySet(), builder))
                        .executes(context -> landmark(context.getSource(), StringArgumentType.getString(context, "nome"))))));
    }

    private static int list(CommandSourceStack source) {
        Landmarks.all().forEach((id, pos) -> source.sendSuccess(() ->
                Component.literal(id + ": " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), false));
        return Landmarks.all().size();
    }

    private static int landmark(CommandSourceStack source, String id) throws CommandSyntaxException {
        BlockPos pos = Landmarks.all().get(id);
        if (pos == null) {
            source.sendFailure(Component.translatable("message.modminecraft.unknown_landmark", id));
            return 0;
        }
        return visit(source, pos, VIEW_DISTANCE);
    }

    private static int visit(CommandSourceStack source, BlockPos pos, int distance) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getServer().getLevel(ModDimensions.TERRA);
        if (level == null) {
            return 0;
        }
        BlockPos at = pos.offset(0, 0, distance);
        level.getChunk(at);
        player.teleportTo(level, at.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), at.getZ() + 0.5, 180, 0);
        return 1;
    }
}
