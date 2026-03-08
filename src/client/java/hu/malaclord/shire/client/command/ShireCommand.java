package hu.malaclord.shire.client.command;

import com.mojang.brigadier.CommandDispatcher;
import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.tools.AxiomTool;
import hu.malaclord.shire.client.tools.SimpleFiller;
import hu.malaclord.shire.client.tools.Tools;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.text.Text;
import xaero.map.core.XaeroWorldMapCore;

import java.util.concurrent.ExecutionException;

public class ShireCommand {
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandRegistryAccess registryAccess) {
        var configCommand = ClientCommandManager.literal("config");
        ShireClient.CONFIG.addCommand(configCommand);

        var toolsCommand = Tools.getCommand();

        dispatcher.register(
                ClientCommandManager.literal("shire")
                        .then(configCommand)
                        .then(toolsCommand)
                        .then(
                                ClientCommandManager.literal("reload").executes(
                                        context -> {
                                            try {
                                                ShireClient.INSTANCE.reloadAll();
                                            } catch (ExecutionException e) {
                                                throw new RuntimeException(e);
                                            } catch (InterruptedException e) {
                                                throw new RuntimeException(e);
                                            }

                                            return 0;
                                        }
                                )
                        ).then(
                                ClientCommandManager.literal("test").executes(
                                        context -> {
                                            context.getSource().sendFeedback(Text.of(XaeroWorldMapCore.currentSession.getMapProcessor().getMapWorld().getCurrentMultiworld()));

                                            return 0;
                                        }
                                )
                        )
        );
    }
}
