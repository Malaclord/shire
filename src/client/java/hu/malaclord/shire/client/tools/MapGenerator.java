package hu.malaclord.shire.client.tools;

import hu.malaclord.shire.client.util.Couple;
import hu.malaclord.shire.client.util.OklchColor;
import hu.malaclord.shire.client.util.SimpleStructure;
import hu.malaclord.shire.client.util.Tuple;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.core.Vec3i;
import org.joml.Vector2i;
import org.joml.Vector3d;

import java.util.*;

public class MapGenerator {
    private final NativeImage image;
    private int width = 1;
    private int height = 1;
    private ImageFitMethod method = ImageFitMethod.FIT;

    private final Object2ObjectMap<Vec3i, BlockState> blocks = new Object2ObjectOpenHashMap<>();
    private static final Object2ObjectMap<MapColor, Set<Block>> MAP_COLOR_BLOCKS = new Object2ObjectOpenHashMap<>();
    private static final Object2ObjectMap<Vector3d, Tuple<MapColor, MapColor.Brightness>> MAP_COLORS = new Object2ObjectOpenHashMap<>();

    static {
        ClientLifecycleEvents.CLIENT_STARTED.register(e -> {
            BuiltInRegistries.BLOCK.entrySet().forEach(registryKeyBlockEntry -> {
                var block = registryKeyBlockEntry.getValue();
                var color = block.defaultMapColor();

                Set<Block> blockSet;

                if (MAP_COLOR_BLOCKS.containsKey(color)) {
                    blockSet = MAP_COLOR_BLOCKS.get(color);
                } else {
                    blockSet = new HashSet<>();
                    MAP_COLOR_BLOCKS.put(color, blockSet);
                }

                blockSet.add(block);
            });

            var brightnesses = List.of(MapColor.Brightness.LOW, MapColor.Brightness.NORMAL, MapColor.Brightness.HIGH);

            MAP_COLOR_BLOCKS.forEach(((color, b) -> {
                brightnesses.forEach(brightness -> {
                    var colorInt = color.calculateARGBColor(brightness);

                    var colorRGB = new int[]{ARGB.red(colorInt), ARGB.green(colorInt), ARGB.blue(colorInt)};

                    var colorOkLCH = OklchColor.rgbToOklch(colorRGB[0], colorRGB[1], colorRGB[2]);
                    var colorOkLAB = new Vector3d(colorOkLCH[0], colorOkLCH[1] * Mth.cos(colorOkLCH[2]), colorOkLCH[1] * Mth.sin(colorOkLCH[2]));

                    MAP_COLORS.put(colorOkLAB, new Tuple<>(color, brightness));
                });
            }));
        });
    }

    public Tuple<MapColor, MapColor.Brightness> getClosestColor(Vector3d okLab) {
        return MAP_COLORS.entrySet().stream().min((a, b) -> {
            return (int) Math.signum(a.getKey().distance(okLab) - b.getKey().distance(okLab));
        }).map(Map.Entry::getValue).orElse(null);
    }


    public MapGenerator(NativeImage image) {
        this.image = image;
    }

    public MapGenerator width(int width) {
        this.width = width;
        return this;
    }

    public MapGenerator height(int height) {
        this.height = height;
        return this;
    }

    public MapGenerator method(ImageFitMethod method) {
        this.method = method;
        return this;
    }

    public SimpleStructure generate() {
        final var imageWidth = image.getWidth();
        final var imageHeight = image.getHeight();
        final var mapsWidth = width*128;
        final var mapsHeight = width*128;

        final double widthRatio = (double) imageWidth / mapsWidth;
        final double heightRatio = (double) imageHeight / mapsHeight;
        final Object2ObjectMap<Vector2i, Tuple<MapColor, MapColor.Brightness>> requiredMapColors = new Object2ObjectOpenHashMap<>();

        for (int x = 0; x < mapsWidth; x++) for (int y = 0; y < mapsHeight; y++) {
            var colorInt = image.getPixel((int)(x*widthRatio), (int)(y*heightRatio));
            var colorRGB = new int[]{ARGB.red(colorInt), ARGB.green(colorInt), ARGB.blue(colorInt)};
            var colorOkLCH = OklchColor.rgbToOklch(colorRGB[0], colorRGB[1], colorRGB[2]);
            var colorOkLAB = new Vector3d(colorOkLCH[0], colorOkLCH[1] * Mth.cos(colorOkLCH[2]), colorOkLCH[1] * Mth.sin(colorOkLCH[2]));

            var closestMapColor = getClosestColor(colorOkLAB);

            if (closestMapColor == null) continue;

            requiredMapColors.put(new Vector2i(x, y), closestMapColor);
        }

        blocks.clear();

        for (int x = 0; x < mapsWidth; x++) {
            int previousLevel = 0;

            for (int y = 0; y < mapsHeight; y++) {
                var color = requiredMapColors.get(new Vector2i(x, y));
                if (color == null) continue;

                var mapColor = color.left;
                var brightness = color.right;

                var blockOptional = MAP_COLOR_BLOCKS.get(mapColor).stream().findFirst();
                if (blockOptional.isEmpty()) continue;

                var block = blockOptional.get();

                int offset = switch (brightness) {
                    case LOW -> -1;
                    case NORMAL, LOWEST -> 0;
                    case HIGH -> 1;
                };

                int level = previousLevel+offset;

                blocks.put(new Vec3i(x, level, y), block.defaultBlockState());

                previousLevel = level;
            }
        }

        return new SimpleStructure(blocks);
    }

    public enum ImageFitMethod {
        STRETCH,
        FIT
    }
}
