package service;

import java.util.List;

import structures.Graph;

public class NavigationService {

    private Graph<String> hospitalMap;

    public NavigationService(Graph<String> hospitalMap) {
        this.hospitalMap = hospitalMap;
    }

    public boolean locationExists(String location) {
        return hospitalMap.containsVertex(location);
    }

    public List<String> getNearbyLocations(String location) {
        return hospitalMap.getNeighbors(location);
    }
}