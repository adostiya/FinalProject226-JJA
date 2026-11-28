package persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class LayoutRepository {
    public static final String FILE_NAME = "hospital-layout.csv";
    private static final String HEADER = "recordType,locationA,locationB,weight";

    public LayoutData load(Path file) throws PersistenceException {
        if (!Files.isRegularFile(file)) {
            throw new PersistenceException(file.getFileName() + ": file is missing.");
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new PersistenceException(file.getFileName() + ": could not be read.", exception);
        }
        if (lines.isEmpty() || !lines.get(0).replace("\uFEFF", "").trim().equals(HEADER)) {
            throw new PersistenceException(file.getFileName() + " line 1: expected header \"" + HEADER + "\".");
        }
        List<String> locations = new ArrayList<String>();
        Set<String> known = new HashSet<String>();
        List<String[]> edgeRows = new ArrayList<String[]>();
        List<Integer> edgeLines = new ArrayList<Integer>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).trim().isEmpty()) {
                continue;
            }
            String[] cells = lines.get(i).split(",", -1);
            if (cells.length != 4) {
                throw problem(file, i, "expected 4 columns but found " + cells.length + ".");
            }
            for (int c = 0; c < cells.length; c++) {
                cells[c] = cells[c].trim();
            }
            if (cells[0].equals("LOCATION")) {
                if (cells[1].isEmpty()) {
                    throw problem(file, i, "location name must not be empty.");
                }
                if (!known.add(cells[1])) {
                    throw problem(file, i, "duplicate location \"" + cells[1] + "\".");
                }
                locations.add(cells[1]);
            } else if (cells[0].equals("EDGE")) {
                edgeRows.add(cells);
                edgeLines.add(i);
            } else {
                throw problem(file, i, "recordType must be LOCATION or EDGE but was \"" + cells[0] + "\".");
            }
        }
        if (locations.isEmpty()) {
            throw new PersistenceException(file.getFileName() + ": no LOCATION rows found.");
        }
        List<LayoutData.Connection> connections = new ArrayList<LayoutData.Connection>();
        Set<List<String>> pairs = new HashSet<List<String>>();
        for (int e = 0; e < edgeRows.size(); e++) {
            String[] cells = edgeRows.get(e);
            int line = edgeLines.get(e);
            if (!known.contains(cells[1]) || !known.contains(cells[2])) {
                throw problem(file, line, "connection uses an unknown location.");
            }
            if (cells[1].equals(cells[2])) {
                throw problem(file, line, "a connection cannot join a location to itself.");
            }
            int weight;
            try {
                weight = Integer.parseInt(cells[3]);
            } catch (NumberFormatException exception) {
                throw problem(file, line, "weight must be a whole number but was \"" + cells[3] + "\".");
            }
            if (weight <= 0) {
                throw problem(file, line, "weight must be positive but was " + weight + ".");
            }
            List<String> key = cells[1].compareTo(cells[2]) < 0
                    ? Arrays.asList(cells[1], cells[2]) : Arrays.asList(cells[2], cells[1]);
            if (!pairs.add(key)) {
                throw problem(file, line, "duplicate connection.");
            }
            connections.add(new LayoutData.Connection(cells[1], cells[2], weight));
        }
        return new LayoutData(locations, connections);
    }

    public void save(LayoutData layout, Path file) throws PersistenceException {
        List<String> lines = new ArrayList<String>();
        lines.add(HEADER);
        for (String location : layout.getLocations()) {
            lines.add("LOCATION," + checked(location) + ",,");
        }
        for (LayoutData.Connection connection : layout.getConnections()) {
            lines.add("EDGE," + checked(connection.getFrom()) + "," + checked(connection.getTo()) + ","
                    + connection.getWeight());
        }
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new PersistenceException("Could not write " + file.getFileName() + ".", exception);
        }
    }

    private String checked(String value) throws PersistenceException {
        if (value.indexOf(',') >= 0 || value.indexOf('\n') >= 0) {
            throw new PersistenceException("Layout name \"" + value + "\" must not contain a comma or line break.");
        }
        return value;
    }

    private PersistenceException problem(Path file, int zeroBasedLine, String message) {
        return new PersistenceException(file.getFileName() + " line " + (zeroBasedLine + 1) + ": " + message);
    }
}
