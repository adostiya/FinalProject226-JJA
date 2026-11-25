package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import medical_action_tracking.TreatmentHistory;
import patient_intake.Patient;
import patient_intake.PatientRegistry;

class TreatmentHistoryPersistenceTest {
    @TempDir
    Path tempDir;

    @Test
    void undoReturnsNewestRecordAfterReload() throws Exception {
        DatabaseManager database = new DatabaseManager(tempDir.resolve("test.db"));
        VisitRepository repository = new VisitRepository();
        PatientRegistry patients = new PatientRegistry();
        patients.addPatient(new Patient("P00001", "Mara", "Lindqvist", 34, "Ankle sprain", 4,
                "Waiting", "Waiting Room", 8, "INS-10001"));

        TreatmentHistory history = new TreatmentHistory();
        history.addTreatment("P00001", "Initial assessment", "11:30");
        history.addTreatment("P00001", "Pain relief", "12:00", "00002");

        try (Connection connection = database.openConnection()) {
            repository.saveAll(connection, history);
        }
        TreatmentHistory loaded;
        try (Connection connection = database.openConnection()) {
            loaded = repository.loadAll(connection, patients, Collections.singleton("00002"));
        }

        assertEquals(2, loaded.getRecordsNewestFirst().size());
        assertEquals("Pain relief", loaded.getRecordsNewestFirst().get(0).getTreatmentName());
        assertTrue(loaded.undoLastAction().toString().contains("Pain relief"));
    }
}
