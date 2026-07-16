package hu.malaclord.shire.client;

import hu.malaclord.shire.client.config.*;

import java.nio.file.Path;

public class ShireClientConfig extends Config {
    public ConfigOption<String> xaeroMultiworldId = addOption(StringConfigOption.string(this,
            "xaero.multiworld.id",
            "mw$-1190363156",
            "Xaero's Multiworld ID for identifying the Shire, do not change unless it changes"
    ));

    public ConfigOption<Boolean> xaeroRailMapEnabled = addOption(BoolConfigOption.bool(this,
            "xaero.rail_map.enabled",
            true,
            "Enable Xaero's world map integration"
    ));
    public ConfigOption<Boolean> xaeroRailMapStationsShow = addOption(BoolConfigOption.bool(this,
            "xaero.rail_map.stations.show",
            true,
            "Show station markers on Xaero's world map"
    ));
    public ConfigOption<String> xaeroRailMapStationsItem = addOption(StringConfigOption.string(this,
            "xaero.rail_map.stations.item",
            "minecraft:minecart",
            "Identifier for the item to use as the station marker icon"
    ));
    public ConfigOption<Double> xaeroRailMapStationsFadeStart = addOption(DoubleConfigOption.doubleOption(this,
            "xaero.rail_map.stations.fade.start",
            0.5,
            "Zoom level where station markers begin fading in"
    ));
    public ConfigOption<Double> xaeroRailMapStationsFadeEnd = addOption(DoubleConfigOption.doubleOption(this,
            "xaero.rail_map.stations.fade.end",
            1.0,
            "Zoom level where station markers stop fading in"
    ));
    public ConfigOption<Boolean> xaeroRailMapLinesShow = addOption(BoolConfigOption.bool(this,
            "xaero.rail_map.lines.show",
            true,
            "Show railway lines on Xaero's world map"
    ));
    public ConfigOption<Integer> xaeroRailMapLinesWidth = addOption(IntConfigOption.integer(this,
            "xaero.rail_map.lines.width",
            1,
            "Show railway lines on Xaero's world map"
    ));
    public ConfigOption<Double> xaeroRailMapLinesFadeStart = addOption(DoubleConfigOption.doubleOption(this,
            "xaero.rail_map.lines.fade.start",
            0.25,
            "Zoom level where railway lines begin fading in"
    ));
    public ConfigOption<Double> xaeroRailMapLinesFadeEnd = addOption(DoubleConfigOption.doubleOption(this,
            "xaero.rail_map.lines.fade.end",
            0.5,
            "Zoom level where railway lines stop fading in"
    ));
    public ConfigOption<String> xaeroRailMapWarpsItem = addOption(StringConfigOption.string(this,
            "xaero.rail_map.warps.item",
            "minecraft:ender_eye",
            "Identifier for the item to use as the warp icon"
    ));
    public ConfigOption<Boolean> xaeroRailMapWarpsShow = addOption(BoolConfigOption.bool(this,
            "xaero.rail_map.warps.show",
            true,
            "Show warp markers on Xaero's world map"
    ));
    public ConfigOption<Boolean> xaeroRailMapPlayersShow = addOption(BoolConfigOption.bool(this,
            "xaero.rail_map.players.show",
            true,
            "Show player markers on Xaero's world map"
    ));
    public ConfigOption<Double> xaeroRailMapLinesOpacity = addOption(DoubleConfigOption.doubleOption(this,
            "xaero.rail_map.lines.opacity",
                    1.0,
            "Opacity of railway lines on Xaero's world map"
    ));
    public ConfigOption<String> webRailwayAllConnectionsEndpoint = addOption(StringConfigOption.string(this,
            "web.railway.all_connections.endpoint",
            "https://shirecraft.us/api/railway/connections",
            ""
    ));
    public ConfigOption<String> webRailwayAllStationsEndpoint = addOption(StringConfigOption.string(this,
            "web.railway.all_stations.endpoint",
            "https://shirecraft.us/api/railway/stations",
            ""
    ));
    public ConfigOption<String> webRailwayAllGroupsEndpoint = addOption(StringConfigOption.string(this,
            "web.railway.all_groups.endpoint",
            "https://shirecraft.us/api/railway/lines",
            ""
    ));
    public ConfigOption<String> webDynmapMarkersEndpoint = addOption(StringConfigOption.string(this,
            "web.dynmap.markers.endpoint",
            "https://shirecraft.us/dynmap/tiles/_markers_/marker_Nippopolis.json",
            ""
    ));
    public ConfigOption<String> webDynmapPlayersEndpoint = addOption(StringConfigOption.string(this,
            "web.dynmap.players.endpoint",
            "https://shirecraft.us/dynmap/up/world/Nippopolis/0",
            ""
    ));
    public ConfigOption<Double> webDynmapPlayersPollingInterval = addOption(DoubleConfigOption.doubleOption(this,
            "web.dynmap.players.polling_interval",
            5.0,
            "Interval in seconds between updating player positions",
            1.0, 10.0
    ));
    public ConfigOption<String> webDynmapMarkersStationsName = addOption(StringConfigOption.string(this,
            "web.dynmap.markers.stations.name",
            "stationgates_stations",
            "Name of the dynmap marker set for stations"
    ));
    public ConfigOption<String> webDynmapMarkersWarpsName = addOption(StringConfigOption.string(this,
            "web.dynmap.markers.warps.name",
            "essentials.warps",
            "Name of the dynmap marker set for warps"
    ));
    public ConfigOption<String> webDynmapMarkersLinesName = addOption(StringConfigOption.string(this,
            "web.dynmap.markers.lines.name",
            "rail",
            "Name of the dynmap marker set for railway lines"
    ));
    public ConfigOption<String> toolFillerTeleportCommand = addOption(StringConfigOption.string(this,
            "tool.filler.teleport.command",
            "tppos %d %d %d",
            "Command for teleporting to coordinates (without leading slash)"
    ));
    public ConfigOption<Boolean> toolFillerTeleportUse = addOption(BoolConfigOption.bool(this,
            "tool.filler.teleport.use",
            true,
            "Use teleportation"
    ));
    public ConfigOption<String> toolFillerCreativeCommand = addOption(StringConfigOption.string(this,
            "tool.filler.creative.command",
            "gmc",
            "Command to set gamemode to creative (without leading slash)"
    ));
    public ConfigOption<Integer> toolFillerViewDistance = addOption(IntConfigOption.integer(this,
            "tool.filler.view_distance",
            16,
            "Server-side view distance"
    ));
    public ConfigOption<Boolean> debug = addOption(BoolConfigOption.bool(this,
            "debug",
            false,
            "Enable debug graphics"
    ));
    public ConfigOption<Boolean> carHorseEnabled = addOption(BoolConfigOption.bool(this,
            "car_horse.enabled",
            false,
            "Enable car horse"
    ));
    public ConfigOption<Boolean> customMinecartEnabled = addOption(BoolConfigOption.bool(this,
            "minecart.enabled",
            false,
            "Enable custom minecart"
    ));

    public ShireClientConfig(Path path) {
        super(path);
    }
}
