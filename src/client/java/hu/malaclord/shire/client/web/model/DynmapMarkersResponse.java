package hu.malaclord.shire.client.web.model;

import java.util.List;
import java.util.Map;

public record DynmapMarkersResponse(
        Map<String, DynmapMarkerSet> sets,
        long timestamp
) {
}
