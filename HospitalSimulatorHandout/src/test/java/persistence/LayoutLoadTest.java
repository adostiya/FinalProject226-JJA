package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LayoutLoadTest {
    @TempDir
    Path tempDir;

    @Test
    void sampleLayoutHasTwelveLocationsAndSixteenConnections() throws PersistenceException {
        LayoutData layout = new LayoutRepository().load(Paths.get("data", "sample", "hospital-layout.csv"));

        assertEquals(12, layout.getLocationCount());
        assertEquals(16, layout.getConnectionCount());
        assertTrue(layout.hasLocation("Storage Annex"));
    }

    @Test
    void failedAtomicWriteDoesNotReplaceExistingDestination() throws Exception {
        LayoutRepository repository = new LayoutRepository();
        LayoutData layout = repository.load(Paths.get("data", "sample", "hospital-layout.csv"));
        Path target = tempDir.resolve("destination");
        Files.createDirectory(target);

        assertThrows(PersistenceException.class, () -> repository.save(layout, target));
        assertTrue(Files.isDirectory(target));
        try (var files = Files.list(tempDir)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void refusesInvalidLayoutBeforeWriting() throws Exception {
        LayoutRepository repository = new LayoutRepository();
        Path target = tempDir.resolve("layout.csv");
        Files.writeString(target, "previous contents");
        LayoutData invalid = new LayoutData(List.of("A", "B"),
                List.of(new LayoutData.Connection("A", "B", 0)));

        assertThrows(PersistenceException.class, () -> repository.save(invalid, target));
        assertEquals("previous contents", Files.readString(target));
    }
}
