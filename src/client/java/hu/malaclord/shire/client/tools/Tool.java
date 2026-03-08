package hu.malaclord.shire.client.tools;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.Optional;

public abstract class Tool {
    public abstract Optional<LiteralArgumentBuilder<FabricClientCommandSource>> getCommand();
    public abstract void init();
}
