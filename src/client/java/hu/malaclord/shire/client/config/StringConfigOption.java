package hu.malaclord.shire.client.config;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.arguments.StringRepresentableArgument;
import org.yaml.snakeyaml.nodes.Tag;

public class StringConfigOption extends ConfigOption<String> {
    private static final String ARGUMENT_NAME = "string";

    public static StringConfigOption string(Config config, String name, String defaultValue, String description) {
        return new StringConfigOption(config, name, defaultValue, description);
    }

    public StringConfigOption(Config config, String name, String defaultValue, String description) {
        super(config, name, defaultValue, description);
    }

    public StringConfigOption(Config config, String name, String defaultValue) {
        super(config, name, defaultValue);
    }

    @Override
    protected Tag getYamlTag() {
        return Tag.STR;
    }

    @Override
    protected String format(String value) {
        return "\""+value+"\"";
    }

    @Override
    protected <S> ArgumentBuilder<S, RequiredArgumentBuilder<S, String>> getArgumentBuilder() {
        return RequiredArgumentBuilder.argument(ARGUMENT_NAME, StringArgumentType.string());
    }

    @Override
    protected <S> void setFromArgument(CommandContext<S> context) {
        set(StringArgumentType.getString(context, ARGUMENT_NAME));
    }
}
