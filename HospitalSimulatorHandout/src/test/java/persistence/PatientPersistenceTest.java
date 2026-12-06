package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.sql.Connection;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import patient_intake.Patient;
import patient_intake.PatientRegistry;

class PatientPersistenceTest {
    @TempDir
    Path tempDir;

    @Test
    void saveThenLoadRestoresPatientsAndServiceMinutes() throws Exception {
        DatabaseManager database = new DatabaseManager(tempDir.resolve("test.db"));
        PatientRepository repository = new PatientRepository();
        PatientRegistry registry = new PatientRegistry();
        Patient first = new Patient("P00001", "Mara", "Lindqvist", 34, "Ankle sprain", 4,
                "Waiting", "Waiting Room", 8, "INS-10001");
        first.setServiceMinutes(10);
        registry.addPatient(first);
        registry.addPatient(new Patient("P00002", "Jonas", "Okafor", 61, "Chest tightness", 2,
                "Waiting", "Triage", 9, "INS-10002"));

        try (Connection connection = database.openConnection()) {
            repository.saveAll(connection, registry);
        }
        PatientRegistry loaded;
        try (Connection connection = database.openConnection()) {
            loaded = repository.loadAll(connection);
        }

        assertEquals(2, loaded.getPatientRegistry().length);
        Patient back = loaded.getPatientByID("P00001");
        assertEquals("Mara", back.getFirstName());
        assertEquals("Ankle sprain", back.getChiefComplaint());
        assertEquals(4, back.getTriageLevel());
        assertEquals("Waiting Room", back.getAssignedRoom());
        assertEquals(10, back.getServiceMinutes());
    }

    @Test
    void rejectsInvalidPatientIdBeforeSaving() throws Exception {
        DatabaseManager database = new DatabaseManager(tempDir.resolve("invalid.db"));
        PatientRegistry registry = new PatientRegistry();
        registry.addPatient(new Patient("bad", "Test", "Patient", 30, "Complaint", 2,
                "Waiting", "Waiting Room", 8, "INS-1"));

        try (Connection connection = database.openConnection()) {
            assertThrows(PersistenceException.class, () -> new PatientRepository().saveAll(connection, registry));
        }
    }

    @Test
    void rejectsArrivalHoursOutsideDayRange() {
        Patient beforeDay = new Patient("P00001", "Mara", "Lindqvist", 34, "Ankle sprain", 4,
                "Waiting", "Waiting Room", -1, "INS-10001");
        Patient afterDay = new Patient("P00002", "Jonas", "Okafor", 61, "Chest tightness", 2,
                "Waiting", "Triage", 24, "INS-10002");

        assertThrows(PersistenceException.class, () -> Validation.patient(beforeDay));
        assertThrows(PersistenceException.class, () -> Validation.patient(afterDay));
    }

    @Test
    void rejectsNullNumericPatientFieldsWhenLoading() throws Exception {
        for (String column : new String[] {"age", "triage_level", "arrival_hour", "service_minutes"}) {
            DatabaseManager database = new DatabaseManager(tempDir.resolve(column + ".db"));
            try (Connection connection = database.openConnection();
                 var statement = connection.createStatement()) {
                statement.executeUpdate("INSERT INTO patients (patient_id, first_name, last_name, age, "
                        + "chief_complaint, triage_level, current_stage, assigned_room, arrival_hour, "
                        + "insurance_id, service_minutes) VALUES ('P00001', 'Test', 'Patient', "
                        + (column.equals("age") ? "NULL" : "30") + ", 'Complaint', "
                        + (column.equals("triage_level") ? "NULL" : "2") + ", 'Waiting', 'Triage', "
                        + (column.equals("arrival_hour") ? "NULL" : "8") + ", 'INS-1', "
                        + (column.equals("service_minutes") ? "NULL" : "10") + ")");
            }

            try (Connection connection = database.openConnection()) {
                assertThrows(PersistenceException.class,
                        () -> new PatientRepository().loadAll(connection), column);
            }
        }
    }
}
