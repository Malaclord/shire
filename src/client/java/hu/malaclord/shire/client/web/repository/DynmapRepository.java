package hu.malaclord.shire.client.web.repository;

import hu.malaclord.shire.client.web.model.DynmapMarker;
import hu.malaclord.shire.client.web.model.DynmapMarkerSet;
import hu.malaclord.shire.client.web.model.DynmapPlayer;

import java.util.List;
import java.util.Map;

public interface DynmapRepository {
    public Map<String, DynmapMarkerSet> getMarkerSets();
    public List<DynmapPlayer> getPlayers();
}
