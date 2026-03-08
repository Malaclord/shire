package hu.malaclord.shire.client.config;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.comments.CommentLine;
import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.Tag;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class Config {
    private final List<ConfigOption<?>> options = new ArrayList<>();
    private final Path path;
    private Boolean dirty = false;
    private final Yaml yaml;

    public Config(Path path) {
        this.path = path;

        var loaderOptions = new LoaderOptions();
        loaderOptions.setProcessComments(true);

        var dumperOptions = new DumperOptions();
        dumperOptions.setProcessComments(true);

        yaml = new Yaml(loaderOptions, dumperOptions);
    }

    public <S, T> void addCommand(LiteralArgumentBuilder<S> builder) {
        options.forEach(configOption -> {
            builder.then(
                    LiteralArgumentBuilder.<S>literal(configOption.name).then(
                            LiteralArgumentBuilder.<S>literal("get").executes(
                                    (ctx) -> {
                                        giveFeedback(
                                                ctx,
                                                Text.literal(configOption.name).setStyle(
                                                    Style.EMPTY.withColor(Formatting.AQUA).withUnderline(true)
                                                )
                                                .append(Text.literal(" = ").setStyle(
                                                        Style.EMPTY.withUnderline(false).withColor(Formatting.GRAY))
                                                )
                                                .append(Text.literal(configOption.formatted()).setStyle(
                                                        Style.EMPTY.withUnderline(false).withColor(Formatting.GREEN)
                                                        )
                                                )
                                        );

                                        return 0;
                                    }
                            )
                    ).then(
                            LiteralArgumentBuilder.<S>literal("set").then(
                                configOption.<S>getArgumentBuilder().executes(
                                        (ctx) -> {
                                            configOption.setFromArgument(ctx);

                                            giveFeedback(
                                                    ctx,
                                                    Text.literal(configOption.name).setStyle(
                                                                    Style.EMPTY.withColor(Formatting.AQUA).withUnderline(true)
                                                            )
                                                            .append(Text.literal(" has been set to value ").setStyle(
                                                                    Style.EMPTY.withUnderline(false).withColor(Formatting.GRAY))
                                                            )
                                                            .append(Text.literal(configOption.formatted()).setStyle(
                                                                            Style.EMPTY.withUnderline(false).withColor(Formatting.GREEN)
                                                                    )
                                                            )
                                            );

                                            return 0;
                                        }
                                )
                            )
                    ).then(
                            LiteralArgumentBuilder.<S>literal("reset").executes(
                                    (ctx) -> {
                                        configOption.reset();

                                        giveFeedback(
                                                ctx,
                                                Text.literal(configOption.name).setStyle(
                                                                Style.EMPTY.withColor(Formatting.AQUA).withUnderline(true)
                                                        )
                                                        .append(Text.literal(" has been reset to default value ").setStyle(
                                                                Style.EMPTY.withUnderline(false).withColor(Formatting.GRAY))
                                                        )
                                                        .append(Text.literal(configOption.formatted()).setStyle(
                                                                        Style.EMPTY.withUnderline(false).withColor(Formatting.GREEN)
                                                                )
                                                        )
                                        );

                                        return 0;
                                    }
                            )
                    ).then(
                            LiteralArgumentBuilder.<S>literal("help").executes(
                                    (ctx) -> {
                                        giveFeedback(
                                                ctx,
                                                Text.empty().append(
                                                        Text.literal(configOption.name).setStyle(
                                                                Style.EMPTY.withColor(Formatting.AQUA).withUnderline(true)
                                                        )
                                                ).append(
                                                        "\n"
                                                ).append(
                                                        Text.literal(configOption.description != null ? configOption.description : "No description").setStyle(
                                                                Style.EMPTY.withColor(Formatting.GRAY)
                                                        )
                                                ).append(
                                                        "\n"
                                                ).append(
                                                        Text.literal("default = ").setStyle(
                                                                Style.EMPTY.withColor(Formatting.GRAY)
                                                        )
                                                ).append(
                                                        Text.literal(configOption.formattedDefault()).setStyle(
                                                                Style.EMPTY.withColor(Formatting.GREEN)
                                                        )
                                                )
                                        );

                                        return 0;
                                    }
                            )
                    )
            );
        });
    }

    public void save() throws IOException {
        Path parent = path.getParent();

        if (parent != null) Files.createDirectories(parent);

        if (Files.notExists(path)) {
            Files.createFile(path);
        }

        Files.writeString(path, serialize());
    }

    public void load() throws IOException {
        if (Files.notExists(path)) {
            save();
        }

        deserialize(Files.readString(path));
    }

    private String serialize() {
        var nodes = new ArrayList<NodeTuple>();

        options.forEach(option -> {
            ScalarNode key = new ScalarNode(Tag.STR, option.name, null, null, DumperOptions.ScalarStyle.PLAIN);
            ScalarNode value = new ScalarNode(option.getYamlTag(), option.get().toString(), null, null, DumperOptions.ScalarStyle.PLAIN);

            var commentLines = new ArrayList<CommentLine>();

            if (option.description != null) {
                commentLines.add(new CommentLine(null, null, " "+option.description, CommentType.BLOCK));
            }

            commentLines.add(new CommentLine(null, null, " default = "+option.formattedDefault(), CommentType.BLOCK));

            key.setBlockComments(commentLines);

            nodes.add(new NodeTuple(key, value));
        });

        MappingNode root = new MappingNode(Tag.MAP, nodes, DumperOptions.FlowStyle.AUTO);

        StringWriter writer = new StringWriter();
        yaml.serialize(root, writer);
        return writer.toString();
    }

    private void deserialize(String from) {
        Map<String, Object> root = yaml.load(from);

        root.forEach((key, val) -> {
            var option = options.stream().filter(o -> o.name.equals(key)).findFirst();
            option.ifPresent(configOption -> configOption.trySet(val));
        });


    }

    public static void giveFeedback(CommandContext<?> ctx, Text feedback) {
        var source = ctx.getSource();
        var input = "/"+ctx.getInput();

        var full = Text.empty().append(Text.literal(input+"\n").setStyle(Style.EMPTY.withHoverEvent(new HoverEvent.ShowText(Text.of("Click to suggest."))).withClickEvent(new ClickEvent.SuggestCommand(input)).withColor(Formatting.DARK_GRAY).withItalic(true))).append(feedback);

        if (source instanceof ServerCommandSource) {
            ((ServerCommandSource) source).sendMessage(full);
        } else if (source instanceof FabricClientCommandSource) {
            ((FabricClientCommandSource) source).sendFeedback(full);
        }
    }

    public void markDirty() {
        dirty = true;
    }

    public <T> ConfigOption<T> addOption(ConfigOption<T> option) {
        options.add(option);
        return option;
    }

    public void addOptions(Collection<ConfigOption<?>> optionsToAdd) {
        optionsToAdd.forEach(this::addOption);
    }
}
