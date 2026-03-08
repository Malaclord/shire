package hu.malaclord.shire.client.config;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import org.yaml.snakeyaml.nodes.Tag;

public class DoubleConfigOption extends ConfigOption<Double> {
    private static final String ARGUMENT_NAME = "integer";

    public static DoubleConfigOption doubleOption(Config config, String name, Double defaultValue, String description) {
        return new DoubleConfigOption(config, name, defaultValue, description);
    }

    public DoubleConfigOption(Config config, String name, Double defaultValue) {
        super(config, name, defaultValue);
    }

    public DoubleConfigOption(Config config, String name, Double defaultValue, String description) {
        super(config, name, defaultValue, description);
    }

    @Override
    protected Tag getYamlTag() {
        return Tag.FLOAT;
    }

    @Override
    protected String format(Double value) {
        return value.toString();
    }

    @Override
    protected <S> ArgumentBuilder<S, RequiredArgumentBuilder<S, Double>> getArgumentBuilder() {
        return RequiredArgumentBuilder.argument(ARGUMENT_NAME, DoubleArgumentType.doubleArg());
    }

    @Override
    protected <S> void setFromArgument(CommandContext<S> context) {
        set(DoubleArgumentType.getDouble(context, ARGUMENT_NAME));
    }
}
