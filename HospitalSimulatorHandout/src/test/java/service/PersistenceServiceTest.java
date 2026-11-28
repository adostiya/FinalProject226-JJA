package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import persistence.HospitalSnapshot;
import persistence.PersistenceException;

class PersistenceServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void sampleDataLoadsAndInvalidSaveRollsBackDatabaseChanges() throws Exception {
        Path sampleLayout = tempDir.resolve(PersistenceService.SAMPLE_LAYOUT);
        Files.createDirectories(sampleLayout.getParent());
        Files.copy(Paths.get("data", "sample", "hospital-layout.csv"), sampleLayout);
        PersistenceService service = new PersistenceService(tempDir);

        OperationResult initialLoad = service.loadSampleData();
        assertTrue(initialLoad.isSuccess(), initialLoad.getMessage());
        assertEquals(8, initialLoad.getPatientCount());
        assertEquals(5, initialLoad.getStaffCount());
        assertEquals(5, initialLoad.getWaitingCount());
        assertEquals(5, initialLoad.getCareRecordCount());

        HospitalSnapshot snapshot = service.getSnapshot();
        snapshot.getPatients().getPatientByID("P00001").setPatientID("invalid");
        OperationResult failedSave = service.saveData();
        assertFalse(failedSave.isSuccess());

        OperationResult reload = service.loadSavedData();
        assertTrue(reload.isSuccess(), reload.getMessage());
        assertEquals("P00001", service.getSnapshot().getPatients().getPatientByID("P00001").getPatientID());
    }
}
