package br.modminecraft.rpg;

import br.modminecraft.ModMinecraft;
import br.modminecraft.transformation.Transformation;
import br.modminecraft.transformation.TransformationManager;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.math.BigInteger;
import java.util.function.BiConsumer;

/** Para testar a ficha enquanto o jeito de ganhar TP não é definido. /ficha tp valor; /ficha atributo nome valor; /ficha ki valor. */
@Mod.EventBusSubscriber(modid = ModMinecraft.MOD_ID)
public final class SheetCommand {
    private static final String VALUE = "valor";

    private SheetCommand() {}

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var root = Commands.literal("ficha").requires(source -> source.hasPermission(2));
        root.then(Commands.literal("tp").then(Commands.argument(VALUE, StringArgumentType.word())
                .executes(context -> change(context, Sheet::setTp))));
        root.then(Commands.literal("ki").then(Commands.argument(VALUE, IntegerArgumentType.integer(0, Transformation.MAX_KI))
                .executes(context -> {
                    TransformationManager.setReserve(context.getSource().getPlayerOrException(),
                            IntegerArgumentType.getInteger(context, VALUE) * Transformation.UNIT);
                    return 1;
                })));
        var attributes = Commands.literal("atributo");
        for (Attribute attribute : Attribute.values()) {
            attributes.then(Commands.literal(attribute.id()).then(Commands.argument(VALUE, StringArgumentType.word())
                    .executes(context -> change(context, (sheet, value) ->
                            sheet.set(attribute, value, sheet.practiced(attribute), sheet.xp(attribute))))));
        }
        event.getDispatcher().register(root.then(attributes));
    }

    private static int change(CommandContext<CommandSourceStack> context, BiConsumer<Sheet, BigInteger> change) throws CommandSyntaxException {
        String text = StringArgumentType.getString(context, VALUE);
        if (!text.matches("[0-9]{1,100}")) {
            context.getSource().sendFailure(Component.translatable("message.modminecraft.invalid_number"));
            return 0;
        }
        ServerPlayer player = context.getSource().getPlayerOrException();
        Sheet sheet = SheetStore.get(player);
        change.accept(sheet, new BigInteger(text));
        SheetStore.set(player, sheet);
        SheetStore.send(player, SheetStore.Result.NONE);
        return 1;
    }
}
