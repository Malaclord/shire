package hu.malaclord.shire.client.util;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Vec3i;

public record SimpleStructure(Object2ObjectMap<Vec3i, BlockState> blocks) {
    public SimpleStructure() {
        this(new Object2ObjectOpenHashMap<>());
    }

    public BlockState getBlock(Vec3i pos) {
        return blocks.get(pos);
    }

    public void setBlock(Vec3i pos, BlockState blockState) {
        blocks.put(pos, blockState);
    }
}
