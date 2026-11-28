package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import medical_action_tracking.EmergencyWaitingRoom;
import patient_intake.Patient;
import patient_intake.PatientRegistry;

public class WaitingRoomRepository {
    public void saveAll(Connection connection, EmergencyWaitingRoom waitingRoom) throws PersistenceException {
        int[] positionInLane = new int[5];
        try {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM waiting_room");
            }
            String sql = "INSERT INTO waiting_room (patient_id, triage_level, lane_position) VALUES (?, ?, ?)";
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                for (Patient patient : waitingRoom.getWaitingPatients()) {
                    int level = patient.getTriageLevel();
                    if (level < 1 || level > 4) {
                        throw new PersistenceException("Waiting patient " + patient.getPatientID()
                                + " has triage level " + level + " (must be 1 to 4).");
                    }
                    positionInLane[level]++;
                    insert.setString(1, patient.getPatientID());
                    insert.setInt(2, level);
                    insert.setInt(3, positionInLane[level]);
                    insert.executeUpdate();
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not save the waiting room", exception);
        }
    }

    public EmergencyWaitingRoom loadAll(Connection connection, PatientRegistry patients)
            throws PersistenceException {
        EmergencyWaitingRoom room = new EmergencyWaitingRoom();
        String sql = "SELECT patient_id FROM waiting_room ORDER BY triage_level, lane_position";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                String id = rows.getString("patient_id");
                Patient patient = patients.getPatientByID(id);
                if (patient == null) {
                    throw new PersistenceException("Waiting room: patient " + id
                            + " is not in the saved patients.");
                }
                if (!room.addPatient(patient)) {
                    throw new PersistenceException("Waiting room: patient " + id
                            + " could not be placed in a triage lane.");
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not load the waiting room", exception);
        }
        return room;
    }
}
