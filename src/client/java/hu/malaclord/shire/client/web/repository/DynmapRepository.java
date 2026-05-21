package hu.malaclord.shire.client.web.repository;

import hu.malaclord.shire.client.web.model.DynmapMarkerSet;
import hu.malaclord.shire.client.web.model.DynmapPlayer;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public interface DynmapRepository {
    Map<String, DynmapMarkerSet> getMarkerSets();
    CompletableFuture<List<DynmapPlayer>> fetchPlayers();
}
