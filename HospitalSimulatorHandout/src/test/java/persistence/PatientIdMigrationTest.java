package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PatientIdMigrationTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void migratesLegacyPatientIdsAndEveryStoredReference() throws Exception {
        DatabaseManager database = new DatabaseManager(temporaryDirectory.resolve("hospital.db"));
        try (Connection connection = database.openConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO patients (patient_id) VALUES ('P001')");
            statement.executeUpdate("INSERT INTO treatment_records (patient_id) VALUES ('P001')");
            statement.executeUpdate("INSERT INTO gui_assignments (patient_id, staff_id) VALUES ('P001', '00001')");
            statement.executeUpdate("INSERT INTO waiting_room (patient_id) VALUES ('P001')");
        }

        try (Connection connection = database.openConnection()) {
            assertEquals("P00001", patientId(connection, "patients"));
            assertEquals("P00001", patientId(connection, "treatment_records"));
            assertEquals("P00001", patientId(connection, "gui_assignments"));
            assertEquals("P00001", patientId(connection, "waiting_room"));
        }
    }

    @Test
    void preservesLegacyPatientWhenPaddedIdAlreadyBelongsToAnotherPatient() throws Exception {
        DatabaseManager database = new DatabaseManager(temporaryDirectory.resolve("conflicting-hospital.db"));
        try (Connection connection = database.openConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO patients (patient_id, first_name) VALUES ('P005', 'Elena')");
            statement.executeUpdate("INSERT INTO patients (patient_id, first_name) VALUES ('P00005', 'Jen')");
            statement.executeUpdate("INSERT INTO treatment_records (patient_id) VALUES ('P005')");
            statement.executeUpdate("INSERT INTO treatment_records (patient_id) VALUES ('P00005')");
            statement.executeUpdate("INSERT INTO gui_assignments (patient_id, staff_id) VALUES ('P005', '00001')");
            statement.executeUpdate("INSERT INTO waiting_room (patient_id) VALUES ('P005')");
            statement.executeUpdate("INSERT INTO waiting_room (patient_id) VALUES ('P00005')");
        }

        try (Connection connection = database.openConnection()) {
            assertTrue(hasPatient(connection, "P00006", "Elena"));
            assertTrue(hasPatient(connection, "P00005", "Jen"));
            assertTrue(hasId(connection, "treatment_records", "P00006"));
            assertTrue(hasId(connection, "treatment_records", "P00005"));
            assertTrue(hasId(connection, "gui_assignments", "P00006"));
            assertTrue(hasId(connection, "waiting_room", "P00006"));
            assertTrue(hasId(connection, "waiting_room", "P00005"));
        }
    }

    private String patientId(Connection connection, String table) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT patient_id FROM " + table)) {
            return rows.next() ? rows.getString(1) : null;
        }
    }

    private boolean hasId(Connection connection, String table, String id) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(
                     "SELECT 1 FROM " + table + " WHERE patient_id = '" + id + "'")) {
            return rows.next();
        }
    }

    private boolean hasPatient(Connection connection, String id, String firstName) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT first_name FROM patients WHERE patient_id = '" + id + "'")) {
            return rows.next() && firstName.equals(rows.getString(1));
        }
    }
}