package triage_efficiency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import structures.HospitalGraph;

class HospitalGraphEdgeCaseTest {
    @Test
    void returnsSameLocationAndHasNoRouteForUnknownOrDisconnectedLocations() {
        HospitalGraph graph = new HospitalGraph();
        graph.addLocation("A");
        graph.addLocation("B");

        HospitalGraph.Route same = graph.shortestRoute("A", "A").orElseThrow();
        assertEquals(List.of("A"), same.getLocations());
        assertEquals(0, same.getTotalWeight());
        assertTrue(graph.shortestRoute("missing", "A").isEmpty());
        assertTrue(graph.shortestRoute("A", "B").isEmpty());
    }

    @Test
    void supportsRouteWeightsBeyondIntegerRange() {
        HospitalGraph graph = new HospitalGraph();
        graph.addConnection("A", "B", Integer.MAX_VALUE);
        graph.addConnection("B", "C", Integer.MAX_VALUE);

        HospitalGraph.Route route = graph.shortestRoute("A", "C").orElseThrow();
        assertEquals(List.of("A", "B", "C"), route.getLocations());
        assertEquals(2L * Integer.MAX_VALUE, route.getTotalWeight());
    }

    @Test
    void equalCostPathsUseStableLexicographicTieBreakAndRejectInvalidWeights() {
        HospitalGraph graph = new HospitalGraph();
        graph.addConnection("Start", "C", 1);
        graph.addConnection("C", "End", 1);
        graph.addConnection("Start", "B", 1);
        graph.addConnection("B", "End", 1);

        for (int attempt = 0; attempt < 5; attempt++) {
            assertEquals(List.of("Start", "B", "End"),
                    graph.shortestRoute("Start", "End").orElseThrow().getLocations());
        }
        assertThrows(IllegalArgumentException.class, () -> graph.addConnection("X", "Y", 0));
        assertThrows(IllegalArgumentException.class, () -> graph.addConnection("X", "Y", -1));
    }

    @Test
    void routesIndependentlyOnSecondGraph() {
        HospitalGraph graph = new HospitalGraph();
        graph.addConnection("North", "South", 7);

        HospitalGraph.Route route = graph.shortestRoute("North", "South").orElseThrow();
        assertEquals(List.of("North", "South"), route.getLocations());
        assertEquals(7, route.getTotalWeight());
    }

    @Test
    void shortestRouteResultReturnsStructuredSuccessAndFailures() {
        HospitalGraph graph = new HospitalGraph();
        graph.addConnection("Entrance", "Triage", 4);
        graph.addLocation("Storage");

        HospitalGraph.RouteResult success =
                graph.shortestRouteResult("Entrance", "Triage");
        assertTrue(success.isSuccess());
        assertEquals(List.of("Entrance", "Triage"), success.getRoute());
        assertEquals(4L, success.getTotalWeight());

        HospitalGraph.RouteResult unreachable =
                graph.shortestRouteResult("Entrance", "Storage");
        assertFalse(unreachable.isSuccess());
        assertTrue(unreachable.getMessage().contains("No route exists"));

        HospitalGraph.RouteResult invalid =
                graph.shortestRouteResult("Entrance", "Unknown");
        assertFalse(invalid.isSuccess());
        assertTrue(invalid.getMessage().contains("Unknown"));
    }
}
