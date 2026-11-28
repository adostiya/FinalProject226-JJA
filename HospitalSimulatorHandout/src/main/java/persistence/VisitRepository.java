package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Set;

import medical_action_tracking.TreatmentHistory;
import medical_action_tracking.TreatmentRecord;
import patient_intake.PatientRegistry;

public class VisitRepository {
    public void saveAll(Connection connection, TreatmentHistory history) throws PersistenceException {
        List<TreatmentRecord> newestFirst = history.getRecordsNewestFirst();
        try {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM treatment_records");
                statement.executeUpdate("DELETE FROM sqlite_sequence WHERE name = 'treatment_records'");
            }
            String sql = "INSERT INTO treatment_records (patient_id, treatment_name, timestamp, performed_by) "
                    + "VALUES (?, ?, ?, ?)";
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                for (int i = newestFirst.size() - 1; i >= 0; i--) {
                    TreatmentRecord record = newestFirst.get(i);
                    Validation.treatment(record.getPatientID(), record.getTreatmentName(), record.getTimestamp());
                    insert.setString(1, record.getPatientID());
                    insert.setString(2, record.getTreatmentName());
                    insert.setString(3, record.getTimestamp());
                    insert.setString(4, record.getPerformedBy() == null ? "" : record.getPerformedBy());
                    insert.executeUpdate();
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not save treatment records", exception);
        }
    }

    public TreatmentHistory loadAll(Connection connection, PatientRegistry patients, Set<String> staffIds)
            throws PersistenceException {
        TreatmentHistory history = new TreatmentHistory();
        String sql = "SELECT seq, patient_id, treatment_name, timestamp, performed_by "
                + "FROM treatment_records ORDER BY seq";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                int seq = rows.getInt("seq");
                String patientId = rows.getString("patient_id");
                String treatment = rows.getString("treatment_name");
                String timestamp = rows.getString("timestamp");
                String by = rows.getString("performed_by");
                Validation.treatment(patientId, treatment, timestamp);
                if (patients.getPatientByID(patientId) == null) {
                    throw new PersistenceException("Treatment record " + seq + ": patient " + patientId
                            + " is not in the saved patients.");
                }
                if (by == null || by.isEmpty()) {
                    history.addTreatment(patientId, treatment, timestamp);
                } else {
                    if (!staffIds.contains(by)) {
                        throw new PersistenceException("Treatment record " + seq + ": staff " + by
                                + " is not in the saved staff.");
                    }
                    history.addTreatment(patientId, treatment, timestamp, by);
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not load treatment records", exception);
        }
        return history;
    }
}
