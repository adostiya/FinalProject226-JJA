package structures;

import java.util.*;

public class Graph<T> {

    private final Map<T, List<T>> adjacencyList = new HashMap<>();

    public void addVertex(T vertex) {
        adjacencyList.putIfAbsent(vertex, new ArrayList<>());
    }

    public void addEdge(T from, T to) {
        addVertex(from);
        addVertex(to);

        adjacencyList.get(from).add(to);
        adjacencyList.get(to).add(from);
    }

    public List<T> getNeighbors(T vertex) {
        return adjacencyList.getOrDefault(
            vertex,
            Collections.emptyList()
        );
    }

    public boolean containsVertex(T vertex) {
        return adjacencyList.containsKey(vertex);
    }
}