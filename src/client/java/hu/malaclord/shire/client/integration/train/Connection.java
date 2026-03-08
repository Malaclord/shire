package hu.malaclord.shire.client.integration.train;

public class Connection {
    public boolean visible = false;

    public final LineSegment segment;

    public Connection(LineSegment segment) {
        this.segment = segment;
    }
}
