package hu.malaclord.shire.client.integration.train;

import hu.malaclord.shire.client.integration.MapRenderer;
import org.jetbrains.annotations.Nullable;

public class Station {
    @Nullable MapRenderer.MapMarker marker = null;
    private final String label;
    private final int id;

    public Station(String label, int id) {
        this.label = label;
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public int getId() {
        return id;
    }
}
