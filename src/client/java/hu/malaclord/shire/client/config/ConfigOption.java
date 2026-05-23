package hu.malaclord.shire.client.config;

import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.yaml.snakeyaml.comments.CommentLine;
import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.nodes.Tag;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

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

    public List<CommentLine> getCommentLines() {
        var commentLines = new ArrayList<CommentLine>();

        if (description != null) {
            commentLines.add(new CommentLine(null, null, " "+description, CommentType.BLOCK));
        }

        commentLines.add(new CommentLine(null, null, " default = "+formattedDefault(), CommentType.BLOCK));

        return commentLines;
    }

    public MutableComponent getCommandHelp() {
        return net.minecraft.network.chat.Component.empty().append(
                net.minecraft.network.chat.Component.literal(name).setStyle(
                        Style.EMPTY.withColor(ChatFormatting.AQUA).withUnderlined(true)
                )
        ).append(
                "\n"
        ).append(
                net.minecraft.network.chat.Component.literal(description != null ? description : "No description").setStyle(
                        Style.EMPTY.withColor(ChatFormatting.GRAY)
                )
        ).append(
                "\n"
        ).append(
                net.minecraft.network.chat.Component.literal("default = ").setStyle(
                        Style.EMPTY.withColor(ChatFormatting.GRAY)
                )
        ).append(
                net.minecraft.network.chat.Component.literal(formattedDefault()).setStyle(
                        Style.EMPTY.withColor(ChatFormatting.GREEN)
                )
        );
    }
}
