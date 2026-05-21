package hu.malaclord.shire.client.web.repository;

import hu.malaclord.shire.client.web.model.DynmapMarkerSet;
import hu.malaclord.shire.client.web.model.DynmapPlayer;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;

public interface DynmapRepository {
    public Map<String, DynmapMarkerSet> getMarkerSets();
    public CompletableFuture<List<DynmapPlayer>> fetchPlayers();
}
