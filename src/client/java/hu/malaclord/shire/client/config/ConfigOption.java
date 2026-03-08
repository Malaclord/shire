package hu.malaclord.shire.client.config;

import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import org.yaml.snakeyaml.nodes.Tag;

import java.io.IOException;

public abstract class ConfigOption <T> {
    private final Config config;
    private T value;
    private final T defaultValue;
    public final String name;
    public final String description;

    ConfigOption(Config config, String name, T defaultValue) {
        this.config = config;
        this.name = name;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
        this.description = null;
    }

    ConfigOption(Config config, String name, T defaultValue, String description) {
        this.config = config;
        this.name = name;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
        this.description = description;
    }

    public T get() {
        return value;
    }

    public T getDefault() {
        return defaultValue;
    }

    public void set(T value) {
        this.value = value;

        try {
            this.config.save();
        } catch (IOException ignored) {

        }
    }

    public void trySet(Object value) {
        try {
            T v = (T) value;
            set(v);
        } catch (ClassCastException ignored) {

        }
    }

    public void reset() {
        this.value = defaultValue;
    }

    abstract protected Tag getYamlTag();

    abstract protected String format(T value);
    protected String formatted() {
        return format(get());
    }

    protected String formattedDefault() {
        return format(getDefault());
    }

    abstract protected <S> ArgumentBuilder<S, RequiredArgumentBuilder<S, T>> getArgumentBuilder();

    abstract protected <S> void setFromArgument(CommandContext<S> context);
}
