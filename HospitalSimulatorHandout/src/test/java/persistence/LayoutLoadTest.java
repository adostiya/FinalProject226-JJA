package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

class LayoutLoadTest {
    @Test
    void sampleLayoutHasTwelveLocationsAndSixteenConnections() throws PersistenceException {
        LayoutData layout = new LayoutRepository().load(Paths.get("data", "sample", "hospital-layout.csv"));

        assertEquals(12, layout.getLocationCount());
        assertEquals(16, layout.getConnectionCount());
        assertTrue(layout.hasLocation("Storage Annex"));
    }
}
