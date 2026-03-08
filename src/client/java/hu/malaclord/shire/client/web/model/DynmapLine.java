package hu.malaclord.shire.client.web.model;

import java.util.List;

public record DynmapLine(
        String color,
        boolean markup,
        String label,
        List<Integer> x,
        List<Integer> y,
        List<Integer> z,
        int weight,
        float opacity
) {
}
