package hu.malaclord.shire.client.tools;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.command.argument.ChunkPosArgumentType;
import hu.malaclord.shire.client.config.Config;
import hu.malaclord.shire.client.integration.MapRenderer;
import hu.malaclord.shire.client.util.Couple;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.*;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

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
        return Optional.of(literal("filler").then(
                literal("start").executes(ctx -> {
                    if (northWest == null || southEast == null) return 0;

                    startingPos = northWest;
                    active = true;
                    teleport(ctx.getSource().getClient(), startingPos);

                    Config.giveFeedback(ctx, Component.literal("Started filling chunks."));

                    return 0;
                })
        ).then(
                literal("stop").executes(ctx -> {
                    active = false;
                    clearChunks();

                    Config.giveFeedback(ctx, Component.literal("Stopped filling chunks."));

                    return 0;
                })
        ).then(
                literal("area").then(
                        argument("from", ChunkPosArgumentType.chunkPos()).then(
                                argument("to", ChunkPosArgumentType.chunkPos()).executes(ctx -> {
                                    var from = ChunkPosArgumentType.getChunkPos(ctx, "from");
                                    var to   = ChunkPosArgumentType.getChunkPos(ctx, "to");

                                    northWest = new ChunkPos(Math.min(from.x(), to.x()), Math.min(from.z(), to.z()));
                                    southEast = new ChunkPos(Math.max(from.x(), to.x()), Math.max(from.z(), to.z()));

                                    Config.giveFeedback(ctx, Component.literal("Set chunk filler area."));

                                    return 0;
                                })
                        )
                )
        ).then(
                literal("skip").executes(ctx -> {
                    nextLine = true;
                    clearChunks();

                    Config.giveFeedback(ctx, Component.literal("Skipped line."));

                    return 0;
                })
        ));
    }

    private final Object2ObjectMap<ChunkPos, Boolean> chunks = new Object2ObjectOpenHashMap<>();

    private void setChunk(ChunkPos pos, boolean visited) {
        if (pos.x() > southEast.x() || pos.x() < northWest.x() || pos.z() > southEast.z() || pos.z() < northWest.z()) return;
        chunks.put(pos, visited);
        MapRenderer.INSTANCE.setChunk(Couple.create(pos.x(), pos.z()), visited ? MapRenderer.FillerChunkState.FILLED : MapRenderer.FillerChunkState.WAITING);
    }

    private void removeChunk(ChunkPos pos) {
        chunks.remove(pos);
        MapRenderer.INSTANCE.removeChunk(Couple.create(pos.x(), pos.z()));
    }

    private void chunkLoad(Level world, LevelChunk chunk) {
        if (chunks.containsKey(chunk.getPos())) {
            setChunk(chunk.getPos(), true);
        }
    }

    private void clearChunks() {
        chunks.clear();
        MapRenderer.INSTANCE.clearChunks();
    }

    private void tick(Minecraft client) {
        if (client.player == null || client.level == null) active = false;
        if (!active) return;
        var player = client.player;

        if (teleportDestination != null && player.chunkPosition() != teleportDestination && teleportTimeout-- > 0) return;
        else if (teleportDestination == player.chunkPosition()) teleportDestination = null;

        if (!player.isCreative() && creativeTimeout-- > 0) {
            return;
        } else if (!player.isCreative()) {
            creativeTimeout = 20;
            player.connection.sendCommand(ShireClient.CONFIG.toolFillerCreativeCommand.get());
            return;
        }

        if (player.getInventory().getItem(EquipmentSlot.CHEST.getIndex(Inventory.INVENTORY_SIZE)).getItem() != Items.ELYTRA) {
            player.getInventory().setItem(EquipmentSlot.CHEST.getIndex(Inventory.INVENTORY_SIZE), Items.ELYTRA.getDefaultInstance());
            var screen = client.gui.screen();

            client.gui.setScreen(new InventoryScreen(player));
            client.gui.setScreen(screen);
        }

        int viewDistance = ShireClient.CONFIG.toolFillerViewDistance.get();

        if (nextLine) {
            nextLine = false;
            startingPos = new ChunkPos(startingPos.x()+viewDistance*2+1, startingPos.z());
            teleport(client, startingPos);
            clearChunks();
            for (int j = 0; j <= viewDistance*2; j++) for (int i = -viewDistance; i <= viewDistance; i++) {
                ChunkPos newPos = new ChunkPos(startingPos.x()+i, startingPos.z()+j);

                if (chunks.containsKey(newPos)) continue;

                setChunk(newPos, false);
            }

            return;
        }

        boolean shouldMove = true;

        ChunkPos pos = player.chunkPosition();

        synchronized (chunks) {
            for (int i = -viewDistance; i <= viewDistance; i++) {
                ChunkPos newPos = new ChunkPos(startingPos.x()+i, pos.z()+viewDistance*2);

                if (chunks.containsKey(newPos)) continue;

                setChunk(newPos, false);
            }

            Deque<ChunkPos> chunksToRemove = new ArrayDeque<>();

            for (var entry : chunks.entrySet()) {
                ChunkPos newPos = entry.getKey();

                if (newPos.z() > player.chunkPosition().z()) continue;

                var blocking = !entry.getValue();

                if (blocking) {
                    MapRenderer.INSTANCE.setChunk(Couple.create(newPos.x(), newPos.z()), MapRenderer.FillerChunkState.BLOCKING);
                    shouldMove = false;
                } else
                    chunksToRemove.add(newPos);
            }

            chunksToRemove.forEach(this::removeChunk);
        }

        if (shouldMove) {
            player.getAbilities().flying = false;
            if (!player.isFallFlying()) player.startFallFlying();
        } else {
            if (player.isFallFlying()) {
                player.stopFallFlying();
                teleport(client, player.chunkPosition());
            }
            player.getAbilities().flying = true;
        }

        if (player.chunkPosition().x() != startingPos.x()) {
            var diff = player.chunkPosition().x() - startingPos.x();
            player.setYRot(Mth.sign(diff) * 90);
        }

        player.setYRot(0);
        player.setXRot(0);

        if (player.chunkPosition().z() >= southEast.z()) nextLine = true;
        if (player.chunkPosition().x() >= southEast.x()) {
            active = false;
            clearChunks();
        }

        if (player.getY() <= 400) teleport(client, (int)player.getX(), 4000, (int)player.getZ());
    }

    private void teleport(Minecraft client, ChunkPos pos) {
        teleport(client, pos.getMiddleBlockX(), 4000, pos.getMiddleBlockZ());
    }

    private void teleport(Minecraft client, int x, int y, int z) {
        if (client.getConnection() == null) return;
        teleportDestination = new ChunkPos(x, z);
        client.getConnection().sendCommand(String.format(ShireClient.CONFIG.toolFillerTeleportCommand.get(), x, y, z));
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
