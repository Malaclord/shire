package hu.malaclord.shire.client.integration;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.util.Couple;
import hu.malaclord.shire.client.util.StringUtils;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.texture.Dumpable;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

public class MapRenderer {
    public static final MapRenderer INSTANCE = new MapRenderer();
    private final Object2ObjectMap<Couple<Integer>, TrainMapRegion> regions = new Object2ObjectOpenHashMap<>();
    private final List<MapMarker> markers = new ArrayList<>();
    private final Map<String, MapMarker> players = new Object2ObjectOpenHashMap<>();
    private static final int WHITE = ARGB.colorFromFloat(1,1,1,1);
    public static final int REGION_WIDTH = 512, REGION_HEIGHT = 512;
    private final Object2ObjectMap<Couple<Integer>, FillerChunkState> fillerChunks = new Object2ObjectOpenHashMap<>();
    private DynamicTexture chunkTexture;

    private final UpdateScheduler playerUpdateScheduler = new UpdateScheduler(
            this::updatePlayers,
            () -> ShireClient.CONFIG.webDynmapPlayersPollingInterval.get()
    );

    private final Matrix3x2f renderPose = new Matrix3x2f();

    public enum FillerChunkState {
        FILLED(ARGB.colorFromFloat(.5f, 0, 1, 0)),
        WAITING(ARGB.colorFromFloat(.5f, 0, 0, 1)),
        BLOCKING(ARGB.colorFromFloat(.5f, 1, 0, 0));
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
        image.setPixelABGR(0, 0, WHITE);
        chunkTexture = new DynamicTexture(() -> chunkTextureName, image);
        Identifier chunkTextureIdentifier = Identifier.fromNamespaceAndPath("shire", chunkTextureName);

        chunkTexture.upload();

        Minecraft.getInstance().getTextureManager().register(chunkTextureIdentifier, chunkTexture);
    }

    private Instant lastUpdate;

    public void updatePlayers() {
        ShireClient.WEB.dynmapService.repository.fetchPlayers().thenAccept(dynmapPlayers -> {
            if (Minecraft.getInstance().player == null) return;
            lastUpdate = Instant.now();

            for (var account : this.players.keySet()) {
                if (dynmapPlayers.stream().noneMatch(m -> m.account().equals(account)))
                    this.players.remove(account);
            }

            dynmapPlayers.forEach(m -> {
                final MapMarker player;
                final String account = m.account();
                if (account.equals(Minecraft.getInstance().player.getPlainTextName())) return;
                if (players.containsKey(account)) {
                    player = players.get(account);
                } else {
                    var head = Items.PLAYER_HEAD.getDefaultInstance();
                    head.applyComponents(
                            DataComponentMap.builder()
                                    .set(DataComponents.PROFILE, ResolvableProfile.createUnresolved(account))
                                    .build()
                    );

                    player = new MapMarker(Mth.floor(m.x()), Mth.floor(m.z()), m.name(), account, head, null, MapMarkerType.PLAYER, () -> 0.0, () -> 0.0);
                    players.put(account, player);
                }

                player.updatePosition(Mth.floor(m.x()), Mth.floor(m.z()));
            });
        });
    }

    private final Supplier<Holder.Reference<Item>> barrierSupplier = () -> BuiltInRegistries.ITEM.createIntrusiveHolder(Items.BARRIER);

    public void reload() {
        var markerSets  = ShireClient.WEB.dynmapRepository.getMarkerSets();
        var stationsKey = ShireClient.CONFIG.webDynmapMarkersStationsName.get();
        var warpsKey = ShireClient.CONFIG.webDynmapMarkersWarpsName.get();
        var linesKey    = ShireClient.CONFIG.webDynmapMarkersLinesName.get();
        markers.clear();

        if (markerSets.containsKey(stationsKey)) {
            var markerSet = markerSets.get(stationsKey);

            ItemStack stack = BuiltInRegistries.ITEM.get(
                    Identifier.parse(ShireClient.CONFIG.xaeroRailMapStationsItem.get())
            ).orElseGet(barrierSupplier).value().getDefaultInstance();

            markerSet.markers().forEach((name, dynmapMarker) -> {
                markers.add(new MapMarker(
                        (int) dynmapMarker.x(),
                        (int) dynmapMarker.z(),
                        StringUtils.removeSuffix(dynmapMarker.label(), "station").trim(),
                        StringUtils.removePrefix(name, "stn_").toUpperCase(),
                        stack,
                        null,
                        MapMarkerType.STATION,
                        () -> ShireClient.CONFIG.xaeroRailMapStationsFadeStart.get(),
                        () -> ShireClient.CONFIG.xaeroRailMapStationsFadeEnd.get()
                ));
            });
        }

        if (markerSets.containsKey(warpsKey)) {
            var markerSet = markerSets.get(warpsKey);

            ItemStack stack = BuiltInRegistries.ITEM.get(
                    Identifier.parse(ShireClient.CONFIG.xaeroRailMapWarpsItem.get())
            ).orElseGet(barrierSupplier).value().getDefaultInstance();

            markerSet.markers().forEach((name, dynmapMarker) -> {
                markers.add(new MapMarker(
                        (int) dynmapMarker.x(),
                        (int) dynmapMarker.z(),
                        StringUtils.removePrefix(dynmapMarker.label(), "/warp").trim(),
                        StringUtils.removePrefix(name, "Nippopolis/").toUpperCase(),
                        stack,
                        null,
                        MapMarkerType.WARP,
                        () -> ShireClient.CONFIG.xaeroRailMapStationsFadeStart.get(),
                        () -> ShireClient.CONFIG.xaeroRailMapStationsFadeEnd.get()
                ));
            });
        }

        if (markerSets.containsKey(linesKey)) {
            clearLineRegions();

            var linesMarkerSet = markerSets.get(linesKey);
            linesMarkerSet.lines().forEach((name, line) -> {
                int color = Integer.parseInt(StringUtils.removePrefix(line.color(), "#"), 16);

                int finalColor = ARGB.fromABGR(color+(255 << 24));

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

    private static final BiFunction<Identifier, Boolean, RenderType> TRAIN_MAP = Util.memoize(
            (id, linearFiltering) -> RenderType.create("shire:train_map",
                    RenderSetup.builder(
                            RenderPipelines.GUI_TEXTURED
                    ).createRenderSetup()
            )
    );

    private static final BiFunction<Identifier, Boolean, RenderType> TEXT = Util.memoize(
            (texture, b) -> RenderType.create("text", RenderSetup.builder(RenderPipelines.TEXT).withTexture("Sampler0",texture).useLightmap()/*.bufferSize(786432)*/.createRenderSetup())
    );

    public ResourceKey<Level> world;
    private double scale = 0.0;
    private int railwayLineColor = 0;

    double railwayLineFadeOutStart = 0.25;
    double railwayLineFadeOutEnd = 0.5;

    public void render(GuiGraphicsExtractor context, Rect2i bounds, double scale) {
        this.scale = scale;

        renderPose.set(context.pose());

        railwayLineFadeOutStart = ShireClient.CONFIG.xaeroRailMapLinesFadeStart   .get();
        railwayLineFadeOutEnd   = ShireClient.CONFIG.xaeroRailMapLinesFadeEnd     .get();

        railwayLineColor = ARGB.white(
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

        if (lastUpdate != null) {
            double seconds = ((double)Duration.between(lastUpdate, Instant.now()).toMillis()) / 1000.0;

            players.values().forEach(marker -> {
                if (marker.canBeSkipped(bounds)) return;

                marker.draw(context, (float) (seconds / ShireClient.CONFIG.webDynmapPlayersPollingInterval.get()));
            });
        }


        fillerChunks.forEach((chunk, state) -> {
            drawChunk(context, chunk, state);
        });
    }

    private void drawChunk(GuiGraphicsExtractor context, Couple<Integer> chunk, FillerChunkState state) {
        context.guiRenderState.addGuiElement(
                new BlitRenderState(
                        RenderPipelines.GUI_TEXTURED,
                        TextureSetup.singleTexture(chunkTexture.getTextureView(), chunkTexture.getSampler()),
                        renderPose,
                        chunk.left*16, chunk.right*16,
                        chunk.left*16+16, chunk.right*16+16,
                        0, 1, 0, 1,
                        state.color,
                        context.scissorStack.peek()
                )
        );
    }

    private void setPixel(int x, int z, int color) {
        var region = getOrCreateAt(x, z);
        x = Mth.positiveModulo(x, REGION_WIDTH);
        z = Mth.positiveModulo(z, REGION_HEIGHT);

        region.getImage().setPixelABGR(x, z, color);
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
        return Couple.create(Mth.floor(x / (float) REGION_WIDTH), Mth.floor(z / (float) REGION_HEIGHT));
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
        WARP,
        PLAYER
    }

    public class MapMarker {
        private int x;
        private int z;

        private int lastX;
        private int lastZ;

        private final String name;
        private final String label;

        private final FormattedCharSequence nameText;
        @Nullable
        private final ItemStack itemStack;
        @Nullable
        private final Dumpable texture;
        private final MapMarkerType type;

        private final DoubleSupplier fadeOutStartSupplier;
        private final DoubleSupplier fadeOutEndSupplier;

        public MapMarker(int x, int z, String name, String label, @Nullable ItemStack itemStack, @Nullable Dumpable texture, MapMarkerType type, DoubleSupplier fadeOutStartSupplier, DoubleSupplier fadeOutEndSupplier) {
            this.x = x;
            this.z = z;
            updatePosition(x, z);
            this.name = name;
            this.label = label;
            this.type = type;

            nameText = FormattedCharSequence.forward(name, Style.EMPTY);
            this.itemStack = itemStack;
            this.texture = texture;

            this.fadeOutStartSupplier = fadeOutStartSupplier;
            this.fadeOutEndSupplier   = fadeOutEndSupplier;
        }

        public void updatePosition(int x, int z) {
            this.lastX = this.x;
            this.lastZ = this.z;
            this.x = x;
            this.z = z;
        }

        private int getNameWidth() {
            return Minecraft.getInstance().font.width(nameText);
        }

        private boolean canBeSkipped(Rect2i bounds) {
            return switch (type) {
                case STATION -> !ShireClient.CONFIG.xaeroRailMapStationsShow.get();
                case WARP -> !ShireClient.CONFIG.xaeroRailMapWarpsShow.get();
                case PLAYER -> !ShireClient.CONFIG.xaeroRailMapPlayersShow.get();
            };
        }

        private void draw(GuiGraphicsExtractor ctx) {
            draw(ctx, 0);
        }

        private void draw(GuiGraphicsExtractor ctx, float delta) {
            int renderX;
            int renderZ;
            double fadeOutEnd = fadeOutEndSupplier.getAsDouble();
            double fadeOutStart = fadeOutStartSupplier.getAsDouble();

            if (delta <= 0) {
                renderX = (lastX);
                renderZ = (lastZ);
            } else if (delta >= 1) {
                renderX = (x);
                renderZ = (z);
            } else {
                renderX = Mth.lerpDiscrete(delta, (lastX), (x));
                renderZ = Mth.lerpDiscrete(delta, (lastZ), (z));
            }

            Matrix3x2f mat = new Matrix3x2f(ctx.pose());

            int guiScale = Minecraft.getInstance().getWindow().getGuiScale();

            if (type == MapMarkerType.PLAYER && scale < guiScale) {
                float s = (float)(1.0/scale) * guiScale;
                mat.scale(s);
                mat.translate((float) (-renderX*(1f-1f/s)), (float) (-renderZ*(1f-1f/s)));
            }


            if (scale >= fadeOutStart) {
                TrackingItemStackRenderState keyedItemRenderState = new TrackingItemStackRenderState();
                var client = Minecraft.getInstance();

                try {
                    if (itemStack != null) {
                        client.getItemModelResolver().updateForTopItem(keyedItemRenderState, itemStack, ItemDisplayContext.GUI, client.level, client.player, 0);
                        ctx.guiRenderState.addItem(new GuiItemRenderState(
                                mat,
                                keyedItemRenderState,
                                (int)Math.round(renderX - 8), (int)Math.round(renderZ - 8),
                                ctx.scissorStack.peek()
                        ));
                    }
                } catch (Throwable ignored) {}
            }

            var nameColor = ARGB.white(
                    scale > fadeOutEnd ? 255 : (int)(((scale-fadeOutStart)/(fadeOutEnd-fadeOutStart)) * 255)
            );


            if (scale >= fadeOutStart) {
                ctx.guiRenderState.addText(
                        new GuiTextRenderState(
                                Minecraft.getInstance().font,
                                nameText,
                                mat,
                                (int)Math.round(renderX- (double) getNameWidth() /2), (int)Math.round(renderZ+8),
                                nameColor,
                                nameColor,
                                true,
                                false,
                                ctx.scissorStack.peek()
                        )
                );

                if (ShireClient.CONFIG.debug.get()) ctx.guiRenderState.addText(
                        new GuiTextRenderState(
                                Minecraft.getInstance().font,
                                FormattedCharSequence.forward(String.valueOf(scale > 1 ? 255 : (int)(((scale-0.5)*2) * 255) ), Style.EMPTY),
                                mat,
                                (int)Math.round(renderX- (double) getNameWidth() /2), (int)Math.round(renderZ+16),
                                WHITE,
                                WHITE,
                                true,
                                false,
                                ctx.scissorStack.peek()
                        )
                );
            }
        }
    }

    private class TrainMapRegion implements AutoCloseable {
        private final DynamicTexture texture;
        private final RenderType layer;
        private boolean requiresUpload;
        private final Rect2i bounds;

        private boolean untouched;
        private final Couple<Integer> regionKey;

        public Identifier identifier;

        public TrainMapRegion(Couple<Integer> regionKey) {
            this.regionKey = regionKey;

            var texManager = Minecraft.getInstance().getTextureManager();
            untouched = false;
            requiresUpload = true;
            var name = "shire_trainmap/" + regionKey.left + "_" + regionKey.right;

            texture = new DynamicTexture(name, REGION_WIDTH, REGION_HEIGHT, true);
            identifier = Identifier.fromNamespaceAndPath("shire", name);
            texManager.register(identifier, texture);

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
            return texture.getPixels();
        }

        public void draw(GuiGraphicsExtractor ctx) {
            if (requiresUpload) {
                requiresUpload = false;
                texture.upload();
            }

            int x = regionKey.left*REGION_WIDTH;
            int z = regionKey.right*REGION_HEIGHT;

            renderPose.set(ctx.pose());

            ctx.guiRenderState.addGuiElement(
                    new BlitRenderState(
                            layer.pipeline(),
                            TextureSetup.singleTexture(texture.getTextureView(),
                                    RenderSystem.getSamplerCache().getSampler(
                                            AddressMode.REPEAT,
                                            AddressMode.REPEAT,
                                            FilterMode.NEAREST,
                                            FilterMode.NEAREST,
                                            false)
                            ),
                            renderPose,
                            x, z,
                            x + REGION_WIDTH, z + REGION_HEIGHT,
                            0, 1, 0, 1,
                            railwayLineColor,
                            ctx.scissorStack.peek()
                    )
            );

            if (ShireClient.CONFIG.debug.get()) ctx.guiRenderState.addText(
                    new GuiTextRenderState(
                            Minecraft.getInstance().font,
                            FormattedCharSequence.forward(regionKey.left + ", " + regionKey.right, Style.EMPTY),
                            renderPose,
                            x, z,
                            WHITE,
                            WHITE,
                            true,
                            false,
                            ctx.scissorStack.peek()
                    )
            );


        }

        @Override
        public void close() {
            texture.close();
        }
    }

}
