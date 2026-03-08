package hu.malaclord.shire.client.web.model;

import java.util.Map;

public record DynmapMarkerSet(
        String label,
        Map<String, DynmapMarker> markers,
        Map<String, DynmapLine> lines
) {
}
