package triage_efficiency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

import persistence.LayoutData;
import persistence.LayoutRepository;
import structures.HospitalGraph;

class Phase1RouteTest {
    @Test
    void predictedShortestRouteMatchesPhase1() {
        HospitalGraph graph = loadSampleGraph();

        HospitalGraph.Route route = graph.shortestRoute("Entrance", "Radiology").orElseThrow();

        assertEquals(java.util.List.of("Entrance", "Waiting Room", "Triage", "Elevator Lobby", "Radiology"),
                route.getLocations());
        assertEquals(18, route.getTotalWeight());
    }

    @Test
    void disconnectedStorageAnnexHasNoRoute() {
        HospitalGraph graph = loadSampleGraph();

        assertTrue(graph.shortestRoute("Entrance", "Storage Annex").isEmpty());
    }

    private HospitalGraph loadSampleGraph() {
        LayoutData layout;
        try {
            layout = new LayoutRepository().load(Paths.get("data", "sample", "hospital-layout.csv"));
        } catch (Exception exception) {
            throw new AssertionError("Could not load sample hospital layout.", exception);
        }

        HospitalGraph graph = new HospitalGraph();
        layout.getLocations().forEach(graph::addLocation);
        layout.getConnections().forEach(connection -> graph.addConnection(
                connection.getFrom(), connection.getTo(), connection.getWeight()));
        assertEquals(12, graph.getLocationCount());
        assertEquals(16, graph.getConnectionCount());
        return graph;
    }
}
