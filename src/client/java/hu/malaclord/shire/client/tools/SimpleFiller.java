package hu.malaclord.shire.client.tools;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.command.argument.ChunkPosArgumentType;
import hu.malaclord.shire.client.config.Config;
import hu.malaclord.shire.client.integration.MapRenderer;
import hu.malaclord.shire.client.util.Couple;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

public class SimpleFiller extends Tool {
    private boolean active;
    private ChunkPos startingPos;
    private int teleportTimeout = 0;
    private int creativeTimeout = 0;
    private boolean nextLine = false;
    private ChunkPos teleportDestination;

    private ChunkPos northWest;
    private ChunkPos southEast;

    @Override
    public Optional<LiteralArgumentBuilder<FabricClientCommandSource>> getCommand() {
        return Optional.of(ClientCommandManager.literal("filler").then(
                ClientCommandManager.literal("start").executes(ctx -> {
                    if (northWest == null || southEast == null) return 0;

                    startingPos = northWest;
                    active = true;
                    teleport(ctx.getSource().getClient(), startingPos);

                    Config.giveFeedback(ctx, Text.of("Started filling chunks."));

                    return 0;
                })
        ).then(
                ClientCommandManager.literal("stop").executes(ctx -> {
                    active = false;
                    clearChunks();

                    Config.giveFeedback(ctx, Text.of("Stopped filling chunks."));

                    return 0;
                })
        ).then(
                ClientCommandManager.literal("area").then(
                        ClientCommandManager.argument("from", ChunkPosArgumentType.chunkPos()).then(
                                ClientCommandManager.argument("to", ChunkPosArgumentType.chunkPos()).executes(ctx -> {
                                    var from = ChunkPosArgumentType.getChunkPos(ctx, "from");
                                    var to   = ChunkPosArgumentType.getChunkPos(ctx, "to");

                                    northWest = new ChunkPos(Math.min(from.x, to.x), Math.min(from.z, to.z));
                                    southEast = new ChunkPos(Math.max(from.x, to.x), Math.max(from.z, to.z));

                                    Config.giveFeedback(ctx, Text.of("Set chunk filler area."));

                                    return 0;
                                })
                        )
                )
        ).then(
                ClientCommandManager.literal("skip").executes(ctx -> {
                    nextLine = true;
                    clearChunks();

                    Config.giveFeedback(ctx, Text.of("Skipped line."));

                    return 0;
                })
        ));
    }

    private final Object2ObjectMap<ChunkPos, Boolean> chunks = new Object2ObjectOpenHashMap<>();

    private void setChunk(ChunkPos pos, boolean visited) {
        if (pos.x > southEast.x || pos.x < northWest.x || pos.z > southEast.z || pos.z < northWest.z) return;
        chunks.put(pos, visited);
        MapRenderer.INSTANCE.setChunk(Couple.create(pos.x, pos.z), visited ? MapRenderer.FillerChunkState.FILLED : MapRenderer.FillerChunkState.WAITING);
    }

    private void removeChunk(ChunkPos pos) {
        chunks.remove(pos);
        MapRenderer.INSTANCE.removeChunk(Couple.create(pos.x, pos.z));
    }

    private void chunkLoad(World world, WorldChunk chunk) {
        if (chunks.containsKey(chunk.getPos())) {
            setChunk(chunk.getPos(), true);
        }
    }

    private void clearChunks() {
        chunks.clear();
        MapRenderer.INSTANCE.clearChunks();
    }

    private void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) active = false;
        if (!active) return;
        var player = client.player;

        if (teleportDestination != null && player.getChunkPos() != teleportDestination && teleportTimeout-- > 0) return;
        else if (teleportDestination == player.getChunkPos()) teleportDestination = null;

        if (!player.isInCreativeMode() && creativeTimeout-- > 0) {
            return;
        } else if (!player.isInCreativeMode()) {
            creativeTimeout = 20;
            player.networkHandler.sendChatCommand(ShireClient.CONFIG.toolFillerCreativeCommand.get());
            return;
        }

        if (player.getInventory().getStack(EquipmentSlot.CHEST.getOffsetEntitySlotId(PlayerInventory.MAIN_SIZE)).getItem() != Items.ELYTRA) {
            player.getInventory().setStack(EquipmentSlot.CHEST.getOffsetEntitySlotId(PlayerInventory.MAIN_SIZE), Items.ELYTRA.getDefaultStack());
            var screen = client.currentScreen;

            client.setScreen(new InventoryScreen(player));
            client.setScreen(screen);
        }

        int viewDistance = ShireClient.CONFIG.toolFillerViewDistance.get();

        if (nextLine) {
            nextLine = false;
            startingPos = new ChunkPos(startingPos.x+viewDistance*2+1, startingPos.z);
            teleport(client, startingPos);
            clearChunks();
            for (int j = 0; j <= viewDistance*2; j++) for (int i = -viewDistance; i <= viewDistance; i++) {
                ChunkPos newPos = new ChunkPos(startingPos.x+i, startingPos.z+j);

                if (chunks.containsKey(newPos)) continue;

                setChunk(newPos, false);
            }

            return;
        }

        boolean shouldMove = true;

        ChunkPos pos = player.getChunkPos();

        synchronized (chunks) {
            for (int i = -viewDistance; i <= viewDistance; i++) {
                ChunkPos newPos = new ChunkPos(startingPos.x+i, pos.z+viewDistance*2);

                if (chunks.containsKey(newPos)) continue;

                setChunk(newPos, false);
            }

            Deque<ChunkPos> chunksToRemove = new ArrayDeque<>();

            for (var entry : chunks.entrySet()) {
                ChunkPos newPos = entry.getKey();

                if (newPos.z > player.getChunkPos().z) continue;

                var blocking = !entry.getValue();

                if (blocking) {
                    MapRenderer.INSTANCE.setChunk(Couple.create(newPos.x, newPos.z), MapRenderer.FillerChunkState.BLOCKING);
                    shouldMove = false;
                } else
                    chunksToRemove.add(newPos);
            }

            chunksToRemove.forEach(this::removeChunk);
        }

        if (shouldMove) {
            player.getAbilities().flying = false;
            if (!player.isGliding()) player.startGliding();
        } else {
            if (player.isGliding()) {
                player.stopGliding();
                teleport(client, player.getChunkPos());
            }
            player.getAbilities().flying = true;
        }

        if (player.getChunkPos().x != startingPos.x) {
            var diff = player.getChunkPos().x - startingPos.x;
            player.setYaw(MathHelper.sign(diff) * 90);
        }

        player.setYaw(0);
        player.setPitch(0);

        if (player.getChunkPos().z >= southEast.z) nextLine = true;
        if (player.getChunkPos().x >= southEast.x) {
            active = false;
            clearChunks();
        }

        if (player.getY() <= 400) teleport(client, (int)player.getX(), 4000, (int)player.getZ());
    }

    private void teleport(MinecraftClient client, ChunkPos pos) {
        teleport(client, pos.getCenterX(), 4000, pos.getCenterZ());
    }

    private void teleport(MinecraftClient client, int x, int y, int z) {
        if (client.getNetworkHandler() == null) return;
        teleportDestination = new ChunkPos(x, z);
        client.getNetworkHandler().sendChatCommand(String.format(ShireClient.CONFIG.toolFillerTeleportCommand.get(), x, y, z));
        teleportTimeout = 20;
    }

    @Override
    public void init() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientChunkEvents.CHUNK_LOAD.register(this::chunkLoad);
        ClientPlayConnectionEvents.DISCONNECT.register((networkHandler, minecraftClient) -> {
            clearChunks();
            active = false;
            northWest = null;
            southEast = null;
        });
    }
}
