package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import medical_action_tracking.EmergencyWaitingRoom;
import patient_intake.Patient;
import patient_intake.PatientRegistry;

class WaitingRoomPersistenceTest {
    @TempDir
    Path tempDir;

    private Patient patient(String id, int triage) {
        return new Patient(id, "Test", id, 30, "Complaint", triage, "Waiting", "Waiting Room", 8, "INS-1");
    }

    @Test
    void triagePriorityAndFifoOrderSurviveReload() throws Exception {
        DatabaseManager database = new DatabaseManager(tempDir.resolve("test.db"));
        WaitingRoomRepository repository = new WaitingRoomRepository();
        PatientRegistry registry = new PatientRegistry();
        EmergencyWaitingRoom room = new EmergencyWaitingRoom();
        Patient[] arrivals = {patient("P00001", 4), patient("P00002", 2), patient("P00003", 2), patient("P00004", 1)};
        for (Patient arrival : arrivals) {
            registry.addPatient(arrival);
            room.addPatient(arrival);
        }

        try (Connection connection = database.openConnection()) {
            repository.saveAll(connection, room);
        }
        EmergencyWaitingRoom loaded;
        try (Connection connection = database.openConnection()) {
            loaded = repository.loadAll(connection, registry);
        }

        List<String> ids = new ArrayList<String>();
        for (Patient waiting : loaded.getWaitingPatients()) {
            ids.add(waiting.getPatientID());
        }
        assertEquals(Arrays.asList("P00004", "P00002", "P00003", "P00001"), ids);
        assertEquals("P00004", loaded.nextPatient().getPatientID());
    }
}
