package persistence;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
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
        validate(layout);
        List<String> lines = new ArrayList<String>();
        lines.add(HEADER);
        for (String location : layout.getLocations()) {
            lines.add("LOCATION," + checked(location) + ",,");
        }
        for (LayoutData.Connection connection : layout.getConnections()) {
            lines.add("EDGE," + checked(connection.getFrom()) + "," + checked(connection.getTo()) + ","
                    + connection.getWeight());
        }
        writeAtomically(file, String.join(System.lineSeparator(), lines)
                .concat(System.lineSeparator()).getBytes(StandardCharsets.UTF_8));
    }

    public byte[] readExisting(Path file) throws PersistenceException {
        try {
            return Files.exists(file) ? Files.readAllBytes(file) : null;
        } catch (IOException exception) {
            throw new PersistenceException("Could not read the previous " + file.getFileName() + ".", exception);
        }
    }

    public void restore(Path file, byte[] previousContents) throws PersistenceException {
        if (previousContents == null) {
            try {
                if (Files.exists(file)) {
                    Files.delete(file);
                }
            } catch (IOException exception) {
                throw new PersistenceException("Could not remove the incomplete " + file.getFileName() + ".", exception);
            }
        } else {
            writeAtomically(file, previousContents);
        }
    }

    private void writeAtomically(Path file, byte[] contents) throws PersistenceException {
        Path temporary = null;
        PersistenceException failure = null;
        try {
            Path absoluteFile = file.toAbsolutePath();
            Path parent = absoluteFile.getParent();
            if (parent == null) {
                throw new IOException("The destination has no parent directory.");
            }
            Files.createDirectories(parent);
            temporary = Files.createTempFile(parent, "." + file.getFileName() + ".", ".tmp");
            try (FileChannel output = FileChannel.open(temporary, StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING)) {
                ByteBuffer buffer = ByteBuffer.wrap(contents);
                while (buffer.hasRemaining()) {
                    output.write(buffer);
                }
                output.force(true);
            }
            Files.move(temporary, absoluteFile, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            temporary = null;
        } catch (AtomicMoveNotSupportedException exception) {
            failure = new PersistenceException("Atomic replacement is not supported for "
                    + file.getFileName() + ".", exception);
        } catch (IOException exception) {
            failure = new PersistenceException("Could not atomically write " + file.getFileName() + ".", exception);
        }
        if (temporary != null) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupException) {
                if (failure == null) {
                    failure = new PersistenceException("Could not remove temporary layout file "
                            + temporary.getFileName() + ".", cleanupException);
                } else {
                    failure.addSuppressed(cleanupException);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    private String checked(String value) throws PersistenceException {
        if (value == null || value.isBlank() || !value.equals(value.trim())
                || value.indexOf(',') >= 0 || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new PersistenceException("Layout names must be non-blank, trimmed, and contain no commas or line breaks.");
        }
        return value;
    }

    private void validate(LayoutData layout) throws PersistenceException {
        if (layout == null || layout.getLocations().isEmpty()) {
            throw new PersistenceException("A layout must contain at least one location.");
        }
        Set<String> known = new HashSet<String>();
        for (String location : layout.getLocations()) {
            checked(location);
            if (!known.add(location)) {
                throw new PersistenceException("Duplicate location \"" + location + "\".");
            }
        }
        Set<List<String>> pairs = new HashSet<List<String>>();
        for (LayoutData.Connection connection : layout.getConnections()) {
            if (connection == null) {
                throw new PersistenceException("A layout connection cannot be null.");
            }
            String from = checked(connection.getFrom());
            String to = checked(connection.getTo());
            if (!known.contains(from) || !known.contains(to)) {
                throw new PersistenceException("A layout connection uses an unknown location.");
            }
            if (from.equals(to)) {
                throw new PersistenceException("A connection cannot join a location to itself.");
            }
            if (connection.getWeight() <= 0) {
                throw new PersistenceException("Connection weight must be positive.");
            }
            List<String> key = from.compareTo(to) < 0
                    ? Arrays.asList(from, to) : Arrays.asList(to, from);
            if (!pairs.add(key)) {
                throw new PersistenceException("Duplicate connection between " + from + " and " + to + ".");
            }
        }
    }

    private PersistenceException problem(Path file, int zeroBasedLine, String message) {
        return new PersistenceException(file.getFileName() + " line " + (zeroBasedLine + 1) + ": " + message);
    }
}
