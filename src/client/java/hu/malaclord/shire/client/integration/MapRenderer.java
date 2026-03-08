package hu.malaclord.shire.client.integration;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.util.Couple;
import hu.malaclord.shire.client.util.StringUtils;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.state.ItemGuiElementRenderState;
import net.minecraft.client.gui.render.state.TextGuiElementRenderState;
import net.minecraft.client.gui.render.state.TexturedQuadGuiElementRenderState;
import net.minecraft.client.render.*;
import net.minecraft.client.render.item.KeyedItemRenderState;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.client.util.math.Rect2i;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkStatus;
import org.joml.Matrix3x2f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

public class MapRenderer {
    public static final MapRenderer INSTANCE = new MapRenderer();
    private Object2ObjectMap<Couple<Integer>, TrainMapRegion> regions = new Object2ObjectOpenHashMap<>();
    private final List<MapMarker> markers = new ArrayList<>();
    private static final int WHITE = ColorHelper.fromFloats(1,1,1,1);
    public static final int REGION_WIDTH = 512, REGION_HEIGHT = 512;
    private final Object2ObjectMap<Couple<Integer>, FillerChunkState> fillerChunks = new Object2ObjectOpenHashMap<>();
    private NativeImageBackedTexture chunkTexture;
    private Identifier chunkTextureIdentifier;

    public enum FillerChunkState {
        FILLED(ColorHelper.fromFloats(.5f, 0, 1, 0)),
        WAITING(ColorHelper.fromFloats(.5f, 0, 0, 1)),
        BLOCKING(ColorHelper.fromFloats(.5f, 1, 0, 0));
        public final int color;

        FillerChunkState(int i) {
            this.color = i;
        }
    }

    private TrainMapRegion previouslyAccessedRegion;

    MapRenderer() {

    }

    public void register() {
        var chunkTextureName = "map/chunk";

        NativeImage image = new NativeImage(1, 1, true);
        image.setColor(0, 0, WHITE);
        chunkTexture = new NativeImageBackedTexture(() -> chunkTextureName, image);
        chunkTextureIdentifier = Identifier.of("shire", chunkTextureName);

        chunkTexture.upload();

        MinecraftClient.getInstance().getTextureManager().registerTexture(chunkTextureIdentifier, chunkTexture);
    }

    public void reload() {
        synchronized (new Object()) {
            var markerSets  = ShireClient.WEB.dynmapRepository.getMarkerSets();
            var stationsKey = ShireClient.CONFIG.webDynmapMarkersStationsName.get();
            var warpsKey = ShireClient.CONFIG.webDynmapMarkersWarpsName.get();
            var linesKey    = ShireClient.CONFIG.webDynmapMarkersLinesName.get();
            markers.clear();

            if (markerSets.containsKey(stationsKey)) {
                var markerSet = markerSets.get(stationsKey);

                ItemStack stack = Registries.ITEM.get(
                        Identifier.of(ShireClient.CONFIG.xaeroRailMapStationsItem.get())
                ).getDefaultStack();

                markerSet.markers().forEach((name, dynmapMarker) -> {
                    markers.add(new MapMarker(
                            (int) dynmapMarker.x(), (int) dynmapMarker.z(), StringUtils.removeSuffix(dynmapMarker.label(), "station").trim(), StringUtils.removePrefix(name, "stn_").toUpperCase(), stack, MapMarkerType.STATION
                    ));
                });
            }

            if (markerSets.containsKey(warpsKey)) {
                var markerSet = markerSets.get(warpsKey);

                ItemStack stack = Registries.ITEM.get(
                        Identifier.of(ShireClient.CONFIG.xaeroRailMapWarpsItem.get())
                ).getDefaultStack();

                markerSet.markers().forEach((name, dynmapMarker) -> {
                    markers.add(new MapMarker(
                            (int) dynmapMarker.x(), (int) dynmapMarker.z(), StringUtils.removePrefix(dynmapMarker.label(), "/warp").trim(), StringUtils.removePrefix(name, "Nippopolis/").toUpperCase(), stack, MapMarkerType.WARP
                    ));
                });
            }

            if (markerSets.containsKey(linesKey)) {
                clearLineRegions();

                var linesMarkerSet = markerSets.get(linesKey);
                linesMarkerSet.lines().forEach((name, line) -> {
                    int color = Integer.parseInt(StringUtils.removePrefix(line.color(), "#"), 16);

                    int finalColor = ColorHelper.fromAbgr(color+(255 << 24));

                    for (int i = 0; i < line.x().size()-1; i++) {
                        int x1 = line.x().get(i);
                        int z1 = line.z().get(i);

                        int x2 = line.x().get(i+1);
                        int z2 = line.z().get(i+1);

                        drawLine(x1, z1, x2, z2, 1, finalColor);
                    }
                });
            }


        }
    }

    private void clearLineRegions() {
        regions.forEach((k, region) -> {
            region.close();
        });

        regions.clear();
    }

    public void setChunk(Couple<Integer> pos, FillerChunkState state) {
        fillerChunks.put(pos, state);
    }

    public void removeChunk(Couple<Integer> pos) {
        fillerChunks.remove(pos);
    }

    public void clearChunks() {
        fillerChunks.clear();
    }

    private static final BiFunction<Identifier, Boolean, RenderLayer> TRAIN_MAP = Util.memoize(
            (id, linearFiltering) -> RenderLayer.of("shire:train_map",
                    RenderSetup.builder(
                            RenderPipelines.GUI_TEXTURED
                    ).build()
            )
    );

    private static final BiFunction<Identifier, Boolean, RenderLayer> TEXT = Util.memoize(
            (texture, b) -> RenderLayer.of("text", RenderSetup.builder(RenderPipelines.RENDERTYPE_TEXT).texture("Sampler0",texture).useLightmap().expectedBufferSize(786432).build())
    );

    public RegistryKey<World> world;
    private double scale = 0.0;
    private int stationNameColor = 0;
    private int railwayLineColor = 0;

    double stationNameFadeOutStart = 0.5;
    double stationNameFadeOutEnd = 1.0;

    double railwayLineFadeOutStart = 0.25;
    double railwayLineFadeOutEnd = 0.5;

    public void render(DrawContext context, Rect2i bounds, double scale) {
        this.scale = scale;

        stationNameFadeOutStart = ShireClient.CONFIG.xaeroRailMapStationsFadeStart.get();
        stationNameFadeOutEnd   = ShireClient.CONFIG.xaeroRailMapStationsFadeEnd  .get();
        railwayLineFadeOutStart = ShireClient.CONFIG.xaeroRailMapLinesFadeStart   .get();
        railwayLineFadeOutEnd   = ShireClient.CONFIG.xaeroRailMapLinesFadeEnd     .get();

        stationNameColor = ColorHelper.whiteWithAlpha(
                scale > stationNameFadeOutEnd ? 255 : (int)(((scale-stationNameFadeOutStart)/(stationNameFadeOutEnd-stationNameFadeOutStart)) * 255)
        );

        railwayLineColor = ColorHelper.whiteWithAlpha(
                scale > railwayLineFadeOutEnd ? 255 : (int)(((scale-railwayLineFadeOutStart)/(railwayLineFadeOutEnd-railwayLineFadeOutStart)) * 255)
        );


        if (ShireClient.CONFIG.xaeroRailMapLinesShow.get()) regions.forEach((key, region) -> {
            if (region.canBeSkipped(bounds)) return;

            region.draw(context);
        });

        markers.forEach(marker -> {
            if (marker.canBeSkipped(bounds)) return;

            marker.draw(context);
        });

        fillerChunks.forEach((chunk, state) -> {
            drawChunk(context, chunk, state);
        });
    }

    private void drawChunk(DrawContext context, Couple<Integer> chunk, FillerChunkState state) {
        context.state.addSimpleElement(
                new TexturedQuadGuiElementRenderState(
                        RenderPipelines.GUI_TEXTURED,
                        TextureSetup.of(chunkTexture.getGlTextureView(), chunkTexture.getSampler()),
                        new Matrix3x2f(context.getMatrices()),
                        chunk.left*16, chunk.right*16,
                        chunk.left*16+16, chunk.right*16+16,
                        0, 1, 0, 1,
                        state.color,
                        context.scissorStack.peekLast()
                )
        );
    }

    private void setPixel(int x, int z, int color) {
        var region = getOrCreateAt(x, z);
        x = MathHelper.floorMod(x, REGION_WIDTH);
        z = MathHelper.floorMod(z, REGION_HEIGHT);

        region.getImage().setColor(x, z, color);
    }

    private void drawLine(int x1, int z1, int x2, int z2, int radius, int color) {
        int radiusSquared = radius*radius;

        for (int[] p : bresenhamLine(x1*2, z1*2, x2*2, z2*2) ) {
            for (int i = -radius; i <= radius; i++) for (int j = -radius; j <= radius; j++) {
                //if (i*i+j*j > radiusSquared) continue;

                int x = Math.round((float)p[0] / 2.0f + i);
                int z = Math.round((float)p[1] / 2.0f + j);

                setPixel(x, z, color);
            }
        }
    }

    private Couple<Integer> toRegionKey(int x, int z) {
        return Couple.create(MathHelper.floor(x / (float) REGION_WIDTH), MathHelper.floor(z / (float) REGION_HEIGHT));
    }

    private TrainMapRegion getOrCreateAt(int x, int z) {
        var sectionKey = toRegionKey(x, z);
        if (previouslyAccessedRegion != null && previouslyAccessedRegion.regionKey.equals(sectionKey))
            return previouslyAccessedRegion;
        var region = regions.compute(sectionKey, (key, r) -> r == null ? new TrainMapRegion(key) : r );;
        previouslyAccessedRegion = region;

        return region;
    }

    private static List<int[]> bresenhamLine(int x0, int y0, int x1, int y1) {
        List<int[]> points = new ArrayList<>();

        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);

        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;

        int err = dx - dy;

        int x = x0;
        int y = y0;

        while (true) {
            points.add(new int[]{x, y});

            if (x == x1 && y == y1) {
                break;
            }

            int e2 = 2 * err;

            if (e2 > -dy) {
                err -= dy;
                x += sx;
            }

            if (e2 < dx) {
                err += dx;
                y += sy;
            }
        }

        return points;
    }

    public enum MapMarkerType {
        STATION,
        WARP
    }

    public class MapMarker {
        private final int x;
        private final int z;
        private final String name;
        private final String label;

        private final OrderedText nameText;
        private final ItemStack itemStack;
        private final MapMarkerType type;

        public MapMarker(int x, int z, String name, String label, ItemStack itemStack, MapMarkerType type) {
            this.x = x;
            this.z = z;
            this.name = name;
            this.label = label;
            this.type = type;

            nameText = Text.literal(name).asOrderedText();
            this.itemStack = itemStack;
        }

        private int getNameWidth() {
            return MinecraftClient.getInstance().textRenderer.getWidth(nameText);
        }

        private boolean canBeSkipped(Rect2i bounds) {
            return switch (type) {
                case STATION -> !ShireClient.CONFIG.xaeroRailMapStationsShow.get();
                case WARP -> !ShireClient.CONFIG.xaeroRailMapWarpsShow.get();
            };
        }

        private void draw(DrawContext ctx) {
            if (scale < railwayLineFadeOutStart) return;

            KeyedItemRenderState keyedItemRenderState = new KeyedItemRenderState();
            var client = MinecraftClient.getInstance();

            client.getItemModelManager().clearAndUpdate(keyedItemRenderState, itemStack, ItemDisplayContext.GUI, client.world, client.player, 0);
            try {
                ctx.state.addItem(new ItemGuiElementRenderState(
                        itemStack.getItem().getName().toString(),
                        new Matrix3x2f(ctx.getMatrices()),
                        keyedItemRenderState,
                        x-8, z-8,
                        ctx.scissorStack.peekLast()
                ));
            } catch (Throwable ignored) {

            }

            if (scale < stationNameFadeOutStart) return;

            ctx.state.addText(
                    new TextGuiElementRenderState(
                            MinecraftClient.getInstance().textRenderer,
                            nameText,
                            new Matrix3x2f(ctx.getMatrices()),
                            x-getNameWidth()/2, z+8,
                            stationNameColor,
                            stationNameColor,
                            true,
                            false,
                            ctx.scissorStack.peekLast()
                    )
            );

            if (ShireClient.CONFIG.debug.get()) ctx.state.addText(
                    new TextGuiElementRenderState(
                            MinecraftClient.getInstance().textRenderer,
                            Text.of(String.valueOf(scale > 1 ? 255 : (int)(((scale-0.5)*2) * 255) )).asOrderedText(),
                            new Matrix3x2f(ctx.getMatrices()),
                            x-getNameWidth()/2, z+16,
                            WHITE,
                            WHITE,
                            true,
                            false,
                            ctx.scissorStack.peekLast()
                    )
            );
        }
    }

    private class TrainMapRegion implements AutoCloseable {
        private final NativeImageBackedTexture texture;
        private RenderLayer layer;
        private boolean requiresUpload;
        private Rect2i bounds;

        private boolean untouched;
        private final Couple<Integer> regionKey;

        public Identifier identifier;

        public TrainMapRegion(Couple<Integer> regionKey) {
            this.regionKey = regionKey;

            var texManager = MinecraftClient.getInstance().getTextureManager();
            untouched = false;
            requiresUpload = true;
            var name = "shire_trainmap/" + regionKey.left + "_" + regionKey.right;

            texture = new NativeImageBackedTexture(name, REGION_WIDTH, REGION_HEIGHT, true);
            identifier = Identifier.of("shire", name);
            texManager.registerTexture(identifier, texture);

            layer = TRAIN_MAP.apply(identifier, false);

            bounds = new Rect2i(regionKey.left * REGION_WIDTH, regionKey.right * REGION_HEIGHT, REGION_WIDTH, REGION_HEIGHT);
        }

        public boolean canBeSkipped(Rect2i bounds) {
            return bounds.getX() + bounds.getWidth() < this.bounds.getX()
                    || this.bounds.getX() + this.bounds.getWidth() < bounds.getX()
                    || bounds.getY() + bounds.getHeight() < this.bounds.getY()
                    || this.bounds.getY() + this.bounds.getHeight() < bounds.getY()
                    || scale < railwayLineFadeOutStart;
        }

        public NativeImage getImage() {
            untouched = false;
            requiresUpload = true;
            return texture.getImage();
        }

        public void draw(DrawContext ctx) {
            if (requiresUpload) {
                requiresUpload = false;
                texture.upload();
            }

            int x = regionKey.left*REGION_WIDTH;
            int z = regionKey.right*REGION_HEIGHT;

            ctx.state.addSimpleElement(
                    new TexturedQuadGuiElementRenderState(
                            layer.getRenderPipeline(),
                            TextureSetup.of(texture.getGlTextureView(),
                                    RenderSystem.getSamplerCache().get(
                                            AddressMode.REPEAT,
                                            AddressMode.REPEAT,
                                            FilterMode.NEAREST,
                                            FilterMode.NEAREST,
                                            false)
                            ),
                            new Matrix3x2f(ctx.getMatrices()),
                            x, z,
                            x + REGION_WIDTH, z + REGION_HEIGHT,
                            0, 1, 0, 1,
                            railwayLineColor,
                            ctx.scissorStack.peekLast()
                    )
            );

            if (ShireClient.CONFIG.debug.get()) ctx.state.addText(
                    new TextGuiElementRenderState(
                            MinecraftClient.getInstance().textRenderer,
                            Text.of(regionKey.left + ", " + regionKey.right).asOrderedText(),
                            new Matrix3x2f(ctx.getMatrices()),
                            x, z,
                            WHITE,
                            WHITE,
                            true,
                            false,
                            ctx.scissorStack.peekLast()
                    )
            );


        }

        @Override
        public void close() {
            texture.close();
        }
    }

}
