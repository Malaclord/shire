package hu.malaclord.shire.client.config;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.yaml.snakeyaml.comments.CommentLine;
import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.nodes.Tag;

import java.util.ArrayList;
import java.util.List;

public class DoubleConfigOption extends ConfigOption<Double> {
    private static final String ARGUMENT_NAME = "double";
    @Nullable
    private final Double min;
    @Nullable
    private final Double max;

    public static DoubleConfigOption doubleOption(Config config, String name, Double defaultValue, String description) {
        return new DoubleConfigOption(config, name, defaultValue, description);
    }

    public static DoubleConfigOption doubleOption(Config config, String name, Double defaultValue, String description, Double min) {
        return new DoubleConfigOption(config, name, defaultValue, description, min);
    }

    public static DoubleConfigOption doubleOption(Config config, String name, Double defaultValue, String description, Double min, Double max) {
        return new DoubleConfigOption(config, name, defaultValue, description, min, max);
    }

    public DoubleConfigOption(Config config, String name, Double defaultValue) {
        super(config, name, defaultValue);
        this.min = null;
        this.max = null;
    }

    public DoubleConfigOption(Config config, String name, Double defaultValue, String description) {
        super(config, name, defaultValue, description);
        this.min = null;
        this.max = null;
    }

    public DoubleConfigOption(Config config, String name, Double defaultValue, String description, @NotNull Double min) {
        super(config, name, defaultValue, description);
        this.min = min;
        this.max = null;
    }

    public DoubleConfigOption(Config config, String name, Double defaultValue, String description, @NotNull Double min, @NotNull Double max) {
        super(config, name, defaultValue, description);
        this.min = min;
        this.max = max;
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
        if (min != null && max != null) return RequiredArgumentBuilder.argument(ARGUMENT_NAME, DoubleArgumentType.doubleArg(min, max));
        if (min != null) return RequiredArgumentBuilder.argument(ARGUMENT_NAME, DoubleArgumentType.doubleArg(min));
        return RequiredArgumentBuilder.argument(ARGUMENT_NAME, DoubleArgumentType.doubleArg());
    }

    @Override
    protected <S> void setFromArgument(CommandContext<S> context) {
        set(DoubleArgumentType.getDouble(context, ARGUMENT_NAME));
    }

    @Override
    public List<CommentLine> getCommentLines() {
        ArrayList<CommentLine> commentLines = new ArrayList<>(super.getCommentLines());

        if (min != null && max != null) commentLines.add(new CommentLine(null, null, " min = %s, max = %s".formatted(min, max), CommentType.BLOCK));
        if (min != null && max == null) commentLines.add(new CommentLine(null, null, " min = %s".formatted(min), CommentType.BLOCK));

        return commentLines;
    }

    @Override
    public MutableComponent getCommandHelp() {
        MutableComponent component = super.getCommandHelp();

        if (min != null) component.append(
                Component.literal(", min = ").withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)).append(Component.literal(min.toString()).withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN)))
        );
        if (min != null && max != null) component.append(
                Component.literal(", max = ").withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)).append(Component.literal(max.toString()).withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN)))
        );

        return component;
    }
}
