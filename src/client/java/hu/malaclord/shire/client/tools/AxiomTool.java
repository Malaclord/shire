package hu.malaclord.shire.client.tools;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandExceptionType;
import com.moulberry.axiom.Axiom;
import com.moulberry.axiom.AxiomClient;
import com.moulberry.axiom.blueprint.Blueprint;
import com.moulberry.axiom.blueprint.BlueprintHeader;
import com.moulberry.axiom.blueprint.BlueprintIo;
import com.moulberry.axiom.blueprint.RawBlueprint;
import com.moulberry.axiom.editor.windows.clipboard.BlueprintBrowserWindow;
import com.moulberry.axiom.editor.windows.clipboard.BlueprintDirectory;
import com.moulberry.axiom.editor.windows.clipboard.BlueprintDirectoryLoader;
import com.moulberry.axiom.packets.blueprint.AxiomServerboundUploadBlueprint;
import com.moulberry.axiom.render.regions.ChunkedBlockRegion;
import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.integration.AxiomUtils;
import hu.malaclord.shire.client.util.SimpleStructure;
import it.unimi.dsi.fastutil.longs.Long2ObjectArrayMap;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.texture.NativeImage;

import javax.swing.*;
import java.io.*;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

public class AxiomTool extends Tool {
    @Override
    public Optional<LiteralArgumentBuilder<FabricClientCommandSource>> getCommand() {
        if (!ShireClient.INSTANCE.axiomInstalled) return Optional.empty();


        return Optional.of(ClientCommandManager.literal("axiom").then(
                ClientCommandManager.literal("map").then(
                        ClientCommandManager.argument("width", IntegerArgumentType.integer(1)).then(
                                ClientCommandManager.argument("height", IntegerArgumentType.integer(1)).then(
                                        ClientCommandManager.literal("instant").then(
                                                ClientCommandManager.literal("file").then(
                                                        ClientCommandManager.argument("path", StringArgumentType.string()).executes(ctx -> executeMap(ctx, OutputMode.INSTANT, FileMode.FILE_PICKER))
                                                )
                                        ).then(
                                                ClientCommandManager.literal("url").then(
                                                        ClientCommandManager.argument("url", StringArgumentType.string()).executes(ctx -> executeMap(ctx, OutputMode.INSTANT, FileMode.URL))
                                                )
                                        )
                                ).then(
                                        ClientCommandManager.literal("blueprint").then(
                                                ClientCommandManager.argument("name", StringArgumentType.string()).then(
                                                        ClientCommandManager.literal("file").then(
                                                                ClientCommandManager.argument("path", StringArgumentType.string()).executes(ctx -> executeMap(ctx, OutputMode.BLUEPRINT, FileMode.FILE_PICKER))
                                                        )
                                                ).then(
                                                        ClientCommandManager.literal("url").then(
                                                                ClientCommandManager.argument("url", StringArgumentType.string()).executes(ctx -> executeMap(ctx, OutputMode.BLUEPRINT, FileMode.URL))
                                                        )
                                                )
                                        )
                                )
                        )
                )
        ));
    }

    @Override
    public void init() {

    }

    private enum OutputMode {
        BLUEPRINT,
        INSTANT
    }
    private enum FileMode {
        URL,
        FILE_PICKER
    }

    public Blueprint createBlueprint(SimpleStructure structure, BlueprintHeader header) {
        var region = new ChunkedBlockRegion();

        structure.getBlocks().forEach((vec3i, blockState) -> {
            region.addBlock(vec3i.getX(), vec3i.getY(), vec3i.getZ(), blockState);
        });

        return new Blueprint(
                header,
                null,
                region,
                new Long2ObjectArrayMap<>(),
                List.of()
        );
    }

    private int executeMap(CommandContext<FabricClientCommandSource> context, OutputMode outputMode, FileMode fileMode) {
        InputStream imageStream = null;

        switch (fileMode) {
            case FILE_PICKER -> {
                var uri = StringArgumentType.getString(context, "path");

                File selected = new File(uri);

                try {
                    imageStream = new FileInputStream(selected);
                } catch (FileNotFoundException e) {
                    return -1;
                }
            }
            case URL -> {
                var uri = StringArgumentType.getString(context, "url");
                try {
                    imageStream = ShireClient.WEB.getStream(URI.create(uri)).get().body();
                } catch (ExecutionException | InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        }

        if (imageStream == null) return -1;
        NativeImage image;
        try {
            image = NativeImage.read(imageStream);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        int width = IntegerArgumentType.getInteger(context, "width");
        int height = IntegerArgumentType.getInteger(context, "height");

        var mapGenerator = new MapGenerator(image).width(width).height(height);
        var structure = mapGenerator.generate();

        String name = switch (outputMode) {
            case BLUEPRINT -> StringArgumentType.getString(context, "name");
            case INSTANT -> "shire_instant_map";
        };

        try (Blueprint blueprint = createBlueprint(structure, new BlueprintHeader(
                name, context.getSource().getPlayer().getStringifiedName(), List.of(), 0, 0, false, structure.getBlocks().size(), true
        ))) {
            Path bluePrintPath = Axiom.getInstance().getBlueprintDirectory().resolve("shire_maps").resolve(name+".bp");
            Files.createDirectories(bluePrintPath.getParent());
            Files.createFile(bluePrintPath);

            OutputStream outputStream = new FileOutputStream(bluePrintPath.toFile());

            BlueprintIo.write(outputStream, blueprint.header(), new NativeImage(1, 1, true), blueprint.blockRegion(), new Long2ObjectArrayMap<>(), null);
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        return 0;
    }
}
