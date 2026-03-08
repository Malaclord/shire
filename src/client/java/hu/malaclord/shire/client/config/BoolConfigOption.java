package hu.malaclord.shire.client.config;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import org.yaml.snakeyaml.nodes.Tag;

public class BoolConfigOption extends ConfigOption<Boolean> {
    private static final String ARGUMENT_NAME = "boolean";

    public static BoolConfigOption bool(Config config, String name, Boolean defaultValue, String description) {
        return new BoolConfigOption(config, name, defaultValue, description);
    }

    public BoolConfigOption(Config config, String name, Boolean defaultValue, String description) {
        super(config, name, defaultValue, description);
    }

    public BoolConfigOption(Config config, String name, Boolean defaultValue) {
        super(config, name, defaultValue);
    }

    @Override
    protected Tag getYamlTag() {
        return Tag.BOOL;
    }

    @Override
    protected String format(Boolean value) {
        return value.toString();
    }

    @Override
    protected <S> ArgumentBuilder<S, RequiredArgumentBuilder<S, Boolean>> getArgumentBuilder() {
        return RequiredArgumentBuilder.argument(ARGUMENT_NAME, BoolArgumentType.bool());
    }

    @Override
    protected <S> void setFromArgument(CommandContext<S> context) {
        set(BoolArgumentType.getBool(context, ARGUMENT_NAME));
    }
}
