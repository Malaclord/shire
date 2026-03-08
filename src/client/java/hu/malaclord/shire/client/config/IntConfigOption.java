package hu.malaclord.shire.client.config;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import org.yaml.snakeyaml.nodes.Tag;

public class IntConfigOption extends ConfigOption<Integer> {
    private static final String ARGUMENT_NAME = "integer";

    public static IntConfigOption integer(Config config, String name, Integer defaultValue, String description) {
        return new IntConfigOption(config, name, defaultValue, description);
    }

    public IntConfigOption(Config config, String name, Integer defaultValue) {
        super(config, name, defaultValue);
    }

    public IntConfigOption(Config config, String name, Integer defaultValue, String description) {
        super(config, name, defaultValue, description);
    }

    @Override
    protected Tag getYamlTag() {
        return Tag.INT;
    }

    @Override
    protected String format(Integer value) {
        return value.toString();
    }

    @Override
    protected <S> ArgumentBuilder<S, RequiredArgumentBuilder<S, Integer>> getArgumentBuilder() {
        return RequiredArgumentBuilder.argument(ARGUMENT_NAME, IntegerArgumentType.integer());
    }

    @Override
    protected <S> void setFromArgument(CommandContext<S> context) {
        set(IntegerArgumentType.getInteger(context, ARGUMENT_NAME));
    }
}
