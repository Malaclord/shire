package hu.malaclord.shire.client.integration.train;

import net.minecraft.world.phys.Vec2;

import java.util.List;

public record LineSegment(int color, List<Vec2> points) {
}
