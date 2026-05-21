package hu.malaclord.shire.client.web.service;

import com.google.gson.JsonSyntaxException;
import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.web.ShireClientWebManager;
import hu.malaclord.shire.client.web.model.DynmapMarkerSet;
import hu.malaclord.shire.client.web.model.DynmapMarkersResponse;
import hu.malaclord.shire.client.web.model.DynmapPlayer;
import hu.malaclord.shire.client.web.model.DynmapResponse;
import hu.malaclord.shire.client.web.repository.DynmapRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class DynmapService {
    private final ShireClientWebManager manager;
    private Map<String, DynmapMarkerSet> markerSets = new HashMap<>();
    public final DynmapRepository repository;

    public CompletableFuture<Void> updateMarkers() {
        return manager.getString(ShireClient.CONFIG.webDynmapMarkersEndpoint.get()).thenAccept(
                res -> {
                    try {
                        DynmapMarkersResponse markersResponse = manager.gson.fromJson(res.body(), DynmapMarkersResponse.class);
                        markerSets = markersResponse.sets();
                    } catch (JsonSyntaxException e) {

                    }
                }
        );
    }

    private CompletableFuture<List<DynmapPlayer>> fetchPlayers() {
        return manager.getString(ShireClient.CONFIG.webDynmapPlayersEndpoint.get()).thenApply(
                s -> manager.gson.fromJson(s.body(), DynmapResponse.class).players()
        );
    }

    private DynmapRepository getRepository() {
        return new DynmapRepository() {
            @Override
            public Map<String, DynmapMarkerSet> getMarkerSets() {
                return markerSets;
            }

            @Override
            public CompletableFuture<List<DynmapPlayer>> fetchPlayers() {
                return DynmapService.this.fetchPlayers();
            }
        };
    }

    public DynmapService(ShireClientWebManager manager) {
        this.manager = manager;
        this.repository = getRepository();
    }
}
