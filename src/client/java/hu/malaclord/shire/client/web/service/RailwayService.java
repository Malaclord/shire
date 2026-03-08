package hu.malaclord.shire.client.web.service;

import com.google.gson.reflect.TypeToken;
import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.web.ShireClientWebManager;
import hu.malaclord.shire.client.web.model.ApiResponse;
import hu.malaclord.shire.client.web.model.RailwayConnection;
import hu.malaclord.shire.client.web.model.RailwayGroup;
import hu.malaclord.shire.client.web.model.RailwayStation;
import hu.malaclord.shire.client.web.repository.RailwayRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class RailwayService {
    private final ShireClientWebManager manager;
    private final List<RailwayConnection> connections = new ArrayList<>();
    private final List<RailwayStation>    stations    = new ArrayList<>();
    private final List<RailwayGroup>      groups      = new ArrayList<>();

    public RailwayRepository repository;

    public CompletableFuture<Void> update() {
        return CompletableFuture.allOf(
                updateStations(),
                updateConnections(),
                updateGroups()
        );
    }

    private CompletableFuture<Void> updateConnections() {
        return manager.getString(ShireClient.CONFIG.webRailwayAllConnectionsEndpoint.get()).thenAccept(res -> {
            ApiResponse<List<RailwayConnection>> connectionsResponse = manager.gson.fromJson(res.body(), new TypeToken<ApiResponse<List<RailwayConnection>>>() {}.getType());
            connections.clear();
            connections.addAll(connectionsResponse.data());
        });
    }

    private CompletableFuture<Void> updateStations() {
        return manager.getString(ShireClient.CONFIG.webRailwayAllStationsEndpoint.get()).thenAccept(res -> {
            ApiResponse<List<RailwayStation>> stationsResponse = manager.gson.fromJson(res.body(), new TypeToken<ApiResponse<List<RailwayStation>>>() {}.getType());
            stations.clear();
            stations.addAll(stationsResponse.data());
        });
    }

    private CompletableFuture<Void> updateGroups() {
        return manager.getString(ShireClient.CONFIG.webRailwayAllGroupsEndpoint.get()).thenAccept(res -> {
            ApiResponse<List<RailwayGroup>> groupsResponse = manager.gson.fromJson(res.body(), new TypeToken<ApiResponse<List<RailwayGroup>>>() {}.getType());
            groups.clear();
            groups.addAll(groupsResponse.data());
        });
    }

    private RailwayRepository getRepository() {
        return new RailwayRepository() {
            @Override
            public List<RailwayStation> getStations() {
                return stations;
            }

            @Override
            public List<RailwayConnection> getConnections() {
                return connections;
            }

            @Override
            public List<RailwayGroup> getGroups() {
                return groups;
            }
        };
    }

    public RailwayService(ShireClientWebManager manager) {
        this.manager = manager;
        this.repository = getRepository();
    }
}
