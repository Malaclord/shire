package hu.malaclord.shire.client.integration.train;

import net.minecraft.util.math.Vec2f;

import java.util.List;

public record LineSegment(int color, List<Vec2f> points) {
}
