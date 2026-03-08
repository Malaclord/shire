package hu.malaclord.shire.client.integration.train;

import hu.malaclord.shire.client.web.model.DynmapMarkerSet;
import hu.malaclord.shire.client.web.model.RailwayConnection;
import hu.malaclord.shire.client.web.model.RailwayGroup;
import hu.malaclord.shire.client.web.model.RailwayStation;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class TrainMap {
    private List<Station>    stations    = new ArrayList<>();
    private List<Connection> connections = new ArrayList<>();
    private List<Group>      groups      = new ArrayList<>();

    private List<LineSegment> segments   = new ArrayList<>();

    public TrainMap(DynmapMarkerSet stationMarkerSet, DynmapMarkerSet lineMarkerSet, List<RailwayStation> stations, List<RailwayGroup> groups, List<RailwayConnection> connections) {

    }

    public List<LineSegment> getVisibleSegments() {
        return connections.stream().filter(c -> c.visible).map(c -> c.segment).toList();
    }
}
