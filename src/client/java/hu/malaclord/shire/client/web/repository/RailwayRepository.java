package hu.malaclord.shire.client.web.repository;

import hu.malaclord.shire.client.web.model.RailwayConnection;
import hu.malaclord.shire.client.web.model.RailwayGroup;
import hu.malaclord.shire.client.web.model.RailwayStation;

import java.util.List;

public interface RailwayRepository {
    public List<RailwayStation> getStations();
    public List<RailwayConnection> getConnections();
    public List<RailwayGroup> getGroups();
}
