package br.modminecraft.duel;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /duelo inicia; /duelo sair abandona. */
public final class DuelCommand {
    private DuelCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("duelo")
                .executes(context -> start(context.getSource()))
                .then(Commands.literal("sair").executes(context -> leave(context.getSource()))));
    }

    private static int start(CommandSourceStack source) throws CommandSyntaxException {
        return begin(source.getPlayerOrException()) ? 1 : 0;
    }

    private static int leave(CommandSourceStack source) throws CommandSyntaxException {
        if (DuelManager.leave(source.getPlayerOrException())) {
            return 1;
        }
        source.sendFailure(Component.translatable("message.modminecraft.not_dueling"));
        return 0;
    }

    /** Usado pelo comando e pelo menu; avisa o jogador se não for possível começar. */
    public static boolean begin(ServerPlayer player) {
        DuelManager.StartResult result = DuelManager.start(player);
        if (result != DuelManager.StartResult.STARTED) {
            player.sendSystemMessage(Component.translatable("message.modminecraft.duel_" + result.name().toLowerCase(java.util.Locale.ROOT)));
        }
        return result == DuelManager.StartResult.STARTED;
    }
}
