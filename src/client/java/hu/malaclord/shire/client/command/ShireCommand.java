package hu.malaclord.shire.client.command;

import com.mojang.brigadier.CommandDispatcher;
import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.tools.Tools;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.network.chat.Component;
import xaero.map.core.XaeroWorldMapCore;

import java.util.concurrent.ExecutionException;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class ShireCommand {
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandBuildContext registryAccess) {
        var configCommand = literal("config");
        ShireClient.CONFIG.addCommand(configCommand);

        var toolsCommand = Tools.getCommand();

        dispatcher.register(
                literal("shire")
                        .then(configCommand)
                        .then(toolsCommand)
                        .then(
                                literal("reload").executes(
                                        context -> {
                                            try {
                                                ShireClient.INSTANCE.reloadAll();
                                            } catch (ExecutionException | InterruptedException e) {
                                                throw new RuntimeException(e);
                                            }

                                            return 0;
                                        }
                                )
                        ).then(
                                literal("test").executes(
                                        context -> {
                                            context.getSource().sendFeedback(Component.literal(XaeroWorldMapCore.currentSession.getMapProcessor().getMapWorld().getCurrentMultiworld()));

                                            return 0;
                                        }
                                )
                        )
        );
    }
}
