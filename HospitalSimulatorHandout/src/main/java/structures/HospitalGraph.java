package structures;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

public final class HospitalGraph {
    private final Map<String, Map<String, Integer>> adjacency = new LinkedHashMap<>();
    private int connectionCount;

    public void addLocation(String location) {
        if (location == null || location.trim().isEmpty()) {
            throw new IllegalArgumentException("Location must not be blank.");
        }
        adjacency.putIfAbsent(location, new LinkedHashMap<>());
    }

    public void addConnection(String from, String to, int weight) {
        if (from == null || from.trim().isEmpty() || to == null || to.trim().isEmpty()) {
            throw new IllegalArgumentException("Connection locations must not be blank.");
        }
        if (from.equals(to)) {
            throw new IllegalArgumentException("A location cannot connect to itself.");
        }
        if (weight <= 0) {
            throw new IllegalArgumentException("Connection weight must be positive.");
        }
        if (adjacency.getOrDefault(from, Collections.emptyMap()).containsKey(to)) {
            throw new IllegalArgumentException("Connection already exists between " + from + " and " + to + ".");
        }

        addLocation(from);
        addLocation(to);
        adjacency.get(from).put(to, weight);
        adjacency.get(to).put(from, weight);
        connectionCount++;
    }

    public int getLocationCount() {
        return adjacency.size();
    }

    public int getConnectionCount() {
        return connectionCount;
    }

    public Optional<Route> shortestRoute(String start, String destination) {
        if (!adjacency.containsKey(start) || !adjacency.containsKey(destination)) {
            return Optional.empty();
        }
        if (start.equals(destination)) {
            return Optional.of(new Route(Collections.singletonList(start), 0));
        }

        Map<String, Long> distances = new HashMap<>();
        Map<String, String> previous = new HashMap<>();
        PriorityQueue<Candidate> pending = new PriorityQueue<>(Comparator.comparingLong(Candidate::distance)
                .thenComparing(Candidate::location));
        distances.put(start, 0L);
        pending.add(new Candidate(start, 0));

        while (!pending.isEmpty()) {
            Candidate candidate = pending.remove();
            if (candidate.distance() != distances.get(candidate.location())) {
                continue;
            }
            if (candidate.location().equals(destination)) {
                break;
            }
            for (Map.Entry<String, Integer> connection : adjacency.get(candidate.location()).entrySet()) {
                long distance = candidate.distance() + connection.getValue();
                if (distance < distances.getOrDefault(connection.getKey(), Long.MAX_VALUE)) {
                    distances.put(connection.getKey(), distance);
                    previous.put(connection.getKey(), candidate.location());
                    pending.add(new Candidate(connection.getKey(), distance));
                }
            }
        }

        Long totalWeight = distances.get(destination);
        if (totalWeight == null) {
            return Optional.empty();
        }

        List<String> locations = new ArrayList<>();
        for (String location = destination; location != null; location = previous.get(location)) {
            locations.add(location);
        }
        Collections.reverse(locations);
        return Optional.of(new Route(locations, totalWeight));
    }

    public RouteResult shortestRouteResult(String start, String destination) {
        if (start == null || start.trim().isEmpty()) {
            return RouteResult.failure("Invalid start location: " + String.valueOf(start));
        }
        if (destination == null || destination.trim().isEmpty()) {
            return RouteResult.failure("Invalid destination location: " + String.valueOf(destination));
        }
        if (!adjacency.containsKey(start)) {
            return RouteResult.failure("Invalid location: " + start);
        }
        if (!adjacency.containsKey(destination)) {
            return RouteResult.failure("Invalid location: " + destination);
        }

        Optional<Route> route = shortestRoute(start, destination);
        if (route.isEmpty()) {
            return RouteResult.failure(
                    "No route exists from " + start + " to " + destination + ".");
        }

        Route found = route.get();
        return RouteResult.success(found.getLocations(), found.getTotalWeight(),
                "Route found.");
    }

    private record Candidate(String location, long distance) {
    }

    public static final class RouteResult {
        private final boolean success;
        private final List<String> route;
        private final long totalWeight;
        private final String message;

        private RouteResult(boolean success, List<String> route, long totalWeight, String message) {
            this.success = success;
            this.route = Collections.unmodifiableList(new ArrayList<>(route));
            this.totalWeight = totalWeight;
            this.message = message;
        }

        public static RouteResult success(List<String> route, long totalWeight, String message) {
            return new RouteResult(true, route, totalWeight, message);
        }

        public static RouteResult failure(String message) {
            return new RouteResult(false, Collections.emptyList(), 0L, message);
        }

        public boolean isSuccess() {
            return success;
        }

        public List<String> getRoute() {
            return route;
        }

        public long getTotalWeight() {
            return totalWeight;
        }

        public String getMessage() {
            return message;
        }
    }

    public static final class Route {
        private final List<String> locations;
        private final long totalWeight;

        private Route(List<String> locations, long totalWeight) {
            this.locations = Collections.unmodifiableList(new ArrayList<>(locations));
            this.totalWeight = totalWeight;
        }

        public List<String> getLocations() {
            return locations;
        }

        public long getTotalWeight() {
            return totalWeight;
        }
    }
}