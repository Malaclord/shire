package hu.malaclord.shire.client.tools;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.ArrayList;
import java.util.List;

public class Tools {
    private static final List<Tool> tools = new ArrayList<>();

    public static SimpleFiller SIMPLE_FILLER = register(new SimpleFiller());
    public static AxiomTool AXIOM = register(new AxiomTool());

    public static void init() {
        tools.forEach(Tool::init);
    }

    public static LiteralArgumentBuilder<FabricClientCommandSource> getCommand() {

        var toolsCommand = ClientCommandManager.literal("tool");
        tools.forEach(tool -> tool.getCommand().ifPresent(toolsCommand::then));

        return toolsCommand;
    }

    private static <T extends Tool> T register(T tool) {
        tools.add(tool);

        return tool;
    }
}
