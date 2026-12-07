package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import patient_intake.Patient;
import patient_intake.PatientRegistry;

public class PatientRepository {
    private static final String INSERT = "INSERT INTO patients (patient_id, first_name, last_name, age, "
            + "chief_complaint, triage_level, current_stage, assigned_room, arrival_hour, insurance_id, "
            + "service_minutes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    public void saveAll(Connection connection, PatientRegistry registry) throws PersistenceException {
        try {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM patients");
            }
            try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
                for (Patient patient : registry.getPatientRegistry()) {
                    if (patient == null) {
                        continue;
                    }
                    Validation.patient(patient);
                    insert.setString(1, patient.getPatientID());
                    insert.setString(2, patient.getFirstName());
                    insert.setString(3, patient.getLastName());
                    insert.setInt(4, patient.getAge());
                    insert.setString(5, patient.getChiefComplaint());
                    insert.setInt(6, patient.getTriageLevel());
                    insert.setString(7, patient.getCurrentStage());
                    insert.setString(8, patient.getAssignedRoom());
                    insert.setInt(9, patient.getArrivalHour());
                    insert.setString(10, patient.getInsuranceID());
                    insert.setInt(11, patient.getServiceMinutes());
                    insert.executeUpdate();
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not save patients", exception);
        }
    }

    public PatientRegistry loadAll(Connection connection) throws PersistenceException {
        PatientRegistry registry = new PatientRegistry();
        String sql = "SELECT patient_id, first_name, last_name, age, chief_complaint, triage_level, "
                + "current_stage, assigned_room, arrival_hour, insurance_id, service_minutes "
                + "FROM patients ORDER BY patient_id";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                String id = rows.getString("patient_id");
                try {
                    Patient patient = new Patient(id, rows.getString("first_name"), rows.getString("last_name"),
                            Validation.requiredInt(rows, "age", "Saved patient " + id),
                            rows.getString("chief_complaint"),
                            Validation.requiredInt(rows, "triage_level", "Saved patient " + id),
                            rows.getString("current_stage"), rows.getString("assigned_room"),
                            Validation.requiredInt(rows, "arrival_hour", "Saved patient " + id),
                            rows.getString("insurance_id"));
                    patient.setServiceMinutes(
                            Validation.requiredInt(rows, "service_minutes", "Saved patient " + id));
                    Validation.patient(patient);
                    registry.addPatient(patient);
                } catch (IllegalArgumentException exception) {
                    throw new PersistenceException("Saved patient " + id + " is not valid: "
                            + exception.getMessage(), exception);
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not load patients", exception);
        }
        return registry;
    }

    public int count(Connection connection) throws PersistenceException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM patients")) {
            return rows.next() ? rows.getInt(1) : 0;
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not count patients", exception);
        }
    }
}
