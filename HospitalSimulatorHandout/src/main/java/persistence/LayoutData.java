package persistence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class LayoutData {
    public static final class Connection {
        private final String from;
        private final String to;
        private final int weight;

        public Connection(String from, String to, int weight) {
            this.from = from;
            this.to = to;
            this.weight = weight;
        }

        public String getFrom() {
            return from;
        }

        public String getTo() {
            return to;
        }

        public int getWeight() {
            return weight;
        }
    }

    private final List<String> locations;
    private final List<Connection> connections;
    private final Set<String> locationSet;

    public LayoutData(List<String> locations, List<Connection> connections) {
        this.locations = Collections.unmodifiableList(new ArrayList<String>(locations));
        this.connections = Collections.unmodifiableList(new ArrayList<Connection>(connections));
        this.locationSet = new HashSet<String>(locations);
    }

    public List<String> getLocations() {
        return locations;
    }

    public List<Connection> getConnections() {
        return connections;
    }

    public int getLocationCount() {
        return locations.size();
    }

    public int getConnectionCount() {
        return connections.size();
    }

    public boolean hasLocation(String name) {
        return locationSet.contains(name);
    }
}
