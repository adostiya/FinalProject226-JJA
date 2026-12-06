package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import medical_action_tracking.EmergencyWaitingRoom;
import medical_action_tracking.TreatmentHistory;
import medical_action_tracking.TreatmentRecord;
import model.Visit;
import model.VisitStatus;
import patient_intake.Patient;
import patient_intake.PatientRegistry;
import staff_assignment.StaffMember;
import staff_assignment.StaffRoster;

public class VisitRepository {
    public void saveAll(Connection connection, TreatmentHistory history) throws PersistenceException {
        saveHistory(connection, history, null);
    }

    public void saveAll(Connection connection, TreatmentHistory history, List<Visit> visits,
                        PatientRegistry patients, StaffRoster roster, EmergencyWaitingRoom waitingRoom)
            throws PersistenceException {
        validateState(history, visits, patients, roster, waitingRoom);
        Map<String, Visit> visitsById = new HashMap<>();
        Map<String, List<Visit>> visitsByPatient = new HashMap<>();
        for (Visit visit : visits) {
            visitsById.put(visit.getVisitId(), visit);
            visitsByPatient.computeIfAbsent(visit.getPatientID(), ignored -> new ArrayList<>()).add(visit);
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM gui_assignments");
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not clear legacy assignments", exception);
        }
        saveHistory(connection, history, visitsByPatient);
        saveVisits(connection, visits);
        saveVisitIds(connection, history, visitsById, visitsByPatient);
    }

    private void saveHistory(Connection connection, TreatmentHistory history,
                             Map<String, List<Visit>> visitsByPatient) throws PersistenceException {
        try {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM treatment_records");
                statement.executeUpdate("DELETE FROM sqlite_sequence WHERE name = 'treatment_records'");
            }
            String sql = "INSERT INTO treatment_records "
                    + "(patient_id, treatment_name, timestamp, performed_by, visit_id) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                List<TreatmentRecord> newestFirst = history.getRecordsNewestFirst();
                for (int i = newestFirst.size() - 1; i >= 0; i--) {
                    TreatmentRecord record = newestFirst.get(i);
                    Validation.treatment(record.getPatientID(), record.getTreatmentName(), record.getTimestamp());
                    String visitId = record.getVisitId();
                    if (visitsByPatient != null && visitId == null) {
                        List<Visit> patientVisits = visitsByPatient.get(record.getPatientID());
                        if (patientVisits == null || patientVisits.isEmpty()) {
                            throw new PersistenceException("Treatment record for patient " + record.getPatientID()
                                    + " has no saved Visit.");
                        }
                        if (patientVisits.size() != 1) {
                            throw new PersistenceException("Treatment record for patient " + record.getPatientID()
                                    + " must identify its Visit because the patient has multiple Visits.");
                        }
                        visitId = patientVisits.get(0).getVisitId();
                    }
                    insert.setString(1, record.getPatientID());
                    insert.setString(2, record.getTreatmentName());
                    insert.setString(3, record.getTimestamp());
                    insert.setString(4, record.getPerformedBy());
                    insert.setString(5, visitId);
                    insert.executeUpdate();
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not save treatment records", exception);
        }
    }

    private void saveVisits(Connection connection, List<Visit> visits) throws PersistenceException {
        try {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM visits");
            }
            String sql = "INSERT INTO visits (visit_id, patient_id, complaint, arrival_time, triage_level, "
                    + "status, lane_order, assigned_staff_id, location) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                for (Visit visit : visits) {
                    insert.setString(1, visit.getVisitId());
                    insert.setString(2, visit.getPatientID());
                    insert.setString(3, visit.getComplaint());
                    insert.setString(4, visit.getArrivalTime().toString());
                    insert.setInt(5, visit.getTriageLevel());
                    insert.setString(6, visit.getStatus().name());
                    insert.setInt(7, visit.getLaneOrder());
                    insert.setString(8, visit.getAssignedStaffId());
                    insert.setString(9, visit.getLocation());
                    insert.executeUpdate();
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not save Visits", exception);
        }
    }

    private void saveVisitIds(Connection connection, TreatmentHistory history, Map<String, Visit> visitsById,
                              Map<String, List<Visit>> visitsByPatient) throws PersistenceException {
        String sql = "UPDATE treatment_records SET visit_id = ? WHERE seq = ?";
        try (PreparedStatement update = connection.prepareStatement(sql)) {
            List<TreatmentRecord> newestFirst = history.getRecordsNewestFirst();
            for (int i = newestFirst.size() - 1; i >= 0; i--) {
                TreatmentRecord record = newestFirst.get(i);
                String visitId = record.getVisitId();
                if (visitId == null) {
                    visitId = visitsByPatient.get(record.getPatientID()).get(0).getVisitId();
                }
                Visit visit = visitsById.get(visitId);
                if (visit == null || !visit.getPatientID().equals(record.getPatientID())) {
                    throw new PersistenceException("Treatment record for patient " + record.getPatientID()
                            + " references missing or mismatched Visit " + visitId + ".");
                }
                update.setString(1, visitId);
                update.setInt(2, newestFirst.size() - i);
                update.executeUpdate();
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not associate treatment records with Visits", exception);
        }
    }

    public List<Visit> loadVisits(Connection connection, PatientRegistry patients, Set<String> staffIds)
            throws PersistenceException {
        List<Visit> visits = new ArrayList<>();
        Set<String> visitIds = new HashSet<>();
        String sql = "SELECT visit_id, patient_id, complaint, arrival_time, triage_level, status, lane_order, "
                + "assigned_staff_id, location FROM visits ORDER BY visit_id";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                String id = rows.getString("visit_id");
                String patientId = rows.getString("patient_id");
                Patient patient = patients.getPatientByID(patientId);
                if (patient == null) {
                    throw new PersistenceException("Visit " + id + ": patient " + patientId
                            + " is not in the saved patients.");
                }
                if (!visitIds.add(id)) {
                    throw new PersistenceException("Saved Visits contain duplicate ID " + id + ".");
                }
                String statusText = rows.getString("status");
                VisitStatus status;
                try {
                    status = VisitStatus.valueOf(statusText);
                } catch (IllegalArgumentException | NullPointerException exception) {
                    throw new PersistenceException("Visit " + id + " has unknown status \"" + statusText + "\".",
                            exception);
                }
                String staffId = rows.getString("assigned_staff_id");
                if (staffId != null && !staffIds.contains(staffId)) {
                    throw new PersistenceException("Visit " + id + ": assigned staff " + staffId
                            + " is not in the saved staff.");
                }
                LocalDateTime arrival;
                try {
                    arrival = LocalDateTime.parse(rows.getString("arrival_time"));
                    visits.add(new Visit(id, patient, rows.getString("complaint"), arrival,
                            Validation.requiredInt(rows, "triage_level", "Saved Visit " + id), status,
                            Validation.requiredInt(rows, "lane_order", "Saved Visit " + id), staffId,
                            rows.getString("location"), new ArrayList<>()));
                } catch (IllegalArgumentException exception) {
                    throw new PersistenceException("Saved Visit " + id + " is not valid: "
                            + exception.getMessage(), exception);
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not load Visits", exception);
        }
        return visits;
    }

    public void validateStoredAssignments(Connection connection, List<Visit> visits) throws PersistenceException {
        Map<String, String> assignedStaffByPatient = new HashMap<>();
        for (Visit visit : visits) {
            if (visit.getStatus() == VisitStatus.ASSIGNED) {
                assignedStaffByPatient.put(visit.getPatientID(), visit.getAssignedStaffId());
            }
        }
        String sql = "SELECT patient_id, staff_id FROM gui_assignments ORDER BY patient_id";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                String patientId = rows.getString("patient_id");
                String staffId = rows.getString("staff_id");
                if (staffId == null || !staffId.equals(assignedStaffByPatient.get(patientId))) {
                    throw new PersistenceException("Saved active assignment for patient " + patientId
                            + " does not match an assigned Visit.");
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not validate saved assignments", exception);
        }
    }

    public Map<String, String> loadLegacyAssignments(Connection connection) throws PersistenceException {
        Map<String, String> assignments = new HashMap<>();
        String sql = "SELECT patient_id, staff_id FROM gui_assignments ORDER BY patient_id";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                assignments.put(rows.getString("patient_id"), rows.getString("staff_id"));
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not load legacy assignments", exception);
        }
        return assignments;
    }

    public TreatmentHistory loadAll(Connection connection, PatientRegistry patients, Set<String> staffIds)
            throws PersistenceException {
        return loadAll(connection, patients, staffIds, new ArrayList<>(), false);
    }

    public TreatmentHistory loadAll(Connection connection, PatientRegistry patients, Set<String> staffIds,
                                    List<Visit> visits) throws PersistenceException {
        return loadAll(connection, patients, staffIds, visits, true);
    }

    private TreatmentHistory loadAll(Connection connection, PatientRegistry patients, Set<String> staffIds,
                                      List<Visit> visits, boolean requireVisitAssociation)
            throws PersistenceException {
        TreatmentHistory history = new TreatmentHistory();
        Map<String, Visit> visitsById = new HashMap<>();
        Map<String, List<Visit>> visitsByPatient = new HashMap<>();
        for (Visit visit : visits) {
            visitsById.put(visit.getVisitId(), visit);
            visitsByPatient.computeIfAbsent(visit.getPatientID(), ignored -> new ArrayList<>()).add(visit);
        }
        String sql = "SELECT seq, patient_id, treatment_name, timestamp, performed_by, visit_id "
                + "FROM treatment_records ORDER BY seq";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                int seq = rows.getInt("seq");
                String patientId = rows.getString("patient_id");
                String treatment = rows.getString("treatment_name");
                String timestamp = rows.getString("timestamp");
                String by = rows.getString("performed_by");
                String visitId = rows.getString("visit_id");
                Validation.treatment(patientId, treatment, timestamp);
                if (patients.getPatientByID(patientId) == null) {
                    throw new PersistenceException("Treatment record " + seq + ": patient " + patientId
                            + " is not in the saved patients.");
                }
                if (by != null && !by.isEmpty() && !staffIds.contains(by)) {
                    throw new PersistenceException("Treatment record " + seq + ": staff " + by
                            + " is not in the saved staff.");
                }
                if (visitId == null) {
                    List<Visit> patientVisits = visitsByPatient.get(patientId);
                    if (patientVisits == null || patientVisits.isEmpty()) {
                        if (requireVisitAssociation) {
                            throw new PersistenceException("Treatment record " + seq + ": patient " + patientId
                                    + " has no saved Visit.");
                        }
                        if (by == null || by.isEmpty()) {
                            history.addTreatment(patientId, treatment, timestamp);
                        } else {
                            history.addTreatment(patientId, treatment, timestamp, by);
                        }
                        continue;
                    }
                    if (patientVisits.size() != 1) {
                        throw new PersistenceException("Treatment record " + seq
                                + " does not identify which Visit belongs to patient " + patientId + ".");
                    }
                    visitId = patientVisits.get(0).getVisitId();
                }
                Visit visit = visitsById.get(visitId);
                if (visit == null || !visit.getPatientID().equals(patientId)) {
                    throw new PersistenceException("Treatment record " + seq + ": Visit " + visitId
                            + " is missing or belongs to another patient.");
                }
                TreatmentRecord record = history.addTreatment(patientId, treatment, timestamp, by, visitId);
                visit.addCareEntry(record);
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not load treatment records", exception);
        }
        return history;
    }

    public void validateState(TreatmentHistory history, List<Visit> visits, PatientRegistry patients,
                              StaffRoster roster, EmergencyWaitingRoom waitingRoom) throws PersistenceException {
        Map<String, Visit> visitsById = new HashMap<>();
        Map<String, List<Visit>> visitsByPatient = new HashMap<>();
        Set<String> staffIds = new HashSet<>();
        Map<String, Integer> activeLoads = new HashMap<>();
        Set<String> activePatientIds = new HashSet<>();
        for (StaffMember member : roster.getAllStaff()) {
            Validation.staff(member);
            staffIds.add(member.getStaffId());
            activeLoads.put(member.getStaffId(), 0);
        }
        for (Visit visit : visits) {
            if (visit == null) {
                throw new PersistenceException("A Visit cannot be null.");
            }
            if (visitsById.put(visit.getVisitId(), visit) != null) {
                throw new PersistenceException("Duplicate Visit ID " + visit.getVisitId() + ".");
            }
            String patientId = visit.getPatientID();
            if (patients.getPatientByID(patientId) == null) {
                throw new PersistenceException("Visit " + visit.getVisitId() + ": patient " + patientId
                        + " is not in the patient registry.");
            }
            visitsByPatient.computeIfAbsent(patientId, ignored -> new ArrayList<>()).add(visit);
            if (visit.getAssignedStaffId() != null && !staffIds.contains(visit.getAssignedStaffId())) {
                throw new PersistenceException("Visit " + visit.getVisitId() + ": staff "
                        + visit.getAssignedStaffId() + " is not in the roster.");
            }
            if (visit.getStatus() == VisitStatus.ASSIGNED || visit.getStatus() == VisitStatus.WAITING) {
                if (!activePatientIds.add(patientId)) {
                    throw new PersistenceException("Patient " + patientId + " has more than one active Visit.");
                }
            }
            if (visit.getStatus() == VisitStatus.ASSIGNED) {
                activeLoads.compute(visit.getAssignedStaffId(), (ignored, load) -> load + 1);
            }
        }
        for (Patient patient : patients.getPatientRegistry()) {
            if (!visitsByPatient.containsKey(patient.getPatientID())) {
                throw new PersistenceException("Saved patient " + patient.getPatientID()
                        + " has no saved Visit.");
            }
        }
        for (StaffMember member : roster.getAllStaff()) {
            int assigned = activeLoads.get(member.getStaffId());
            if (member.getCaseLoad() != assigned) {
                throw new PersistenceException("Staff " + member.getStaffId() + " has workload "
                        + member.getCaseLoad() + " but " + assigned + " active assigned Visit(s).");
            }
        }

        Map<String, Integer> expectedLaneOrders = new HashMap<>();
        for (Patient patient : waitingRoom.getWaitingPatients()) {
            int laneOrder = expectedLaneOrders.merge(Integer.toString(patient.getTriageLevel()), 1, Integer::sum);
            Visit visit = findActiveVisit(visitsByPatient.get(patient.getPatientID()));
            if (visit == null || visit.getStatus() != VisitStatus.WAITING
                    || visit.getTriageLevel() != patient.getTriageLevel() || visit.getLaneOrder() != laneOrder) {
                throw new PersistenceException("Waiting patient " + patient.getPatientID()
                        + " does not match its saved Visit status and lane order.");
            }
        }
        for (Visit visit : visits) {
            if (visit.getStatus() == VisitStatus.WAITING) {
                if (!expectedLaneOrders.containsKey(Integer.toString(visit.getTriageLevel()))
                        || findPatientInQueue(waitingRoom, visit.getPatientID()) == null) {
                    throw new PersistenceException("Waiting Visit " + visit.getVisitId()
                            + " is not present in the saved waiting room.");
                }
            }
        }

        for (TreatmentRecord record : history.getRecordsNewestFirst()) {
            Validation.treatment(record.getPatientID(), record.getTreatmentName(), record.getTimestamp());
            if (patients.getPatientByID(record.getPatientID()) == null) {
                throw new PersistenceException("Treatment record references missing patient "
                        + record.getPatientID() + ".");
            }
            if (record.getPerformedBy() != null && !record.getPerformedBy().isEmpty()
                    && !staffIds.contains(record.getPerformedBy())) {
                throw new PersistenceException("Treatment record references missing staff "
                        + record.getPerformedBy() + ".");
            }
            Visit visit = record.getVisitId() == null ? null : visitsById.get(record.getVisitId());
            if (visit == null || !visit.getPatientID().equals(record.getPatientID())) {
                List<Visit> patientVisits = visitsByPatient.get(record.getPatientID());
                if (record.getVisitId() != null || patientVisits == null || patientVisits.size() != 1) {
                    throw new PersistenceException("Treatment record for patient " + record.getPatientID()
                            + " does not reference exactly one saved Visit.");
                }
            }
        }
        for (Visit visit : visits) {
            for (structures.TreatmentRecord record : visit.getCareEntries()) {
                if (!visit.getVisitId().equals(record.getVisitId())
                        || !visit.getPatientID().equals(record.getPatientID())) {
                    throw new PersistenceException("Visit " + visit.getVisitId()
                            + " contains a care entry for another Visit or patient.");
                }
            }
        }
    }

    private Visit findActiveVisit(List<Visit> patientVisits) {
        if (patientVisits == null) {
            return null;
        }
        for (Visit visit : patientVisits) {
            if (visit.getStatus() == VisitStatus.WAITING || visit.getStatus() == VisitStatus.ASSIGNED) {
                return visit;
            }
        }
        return null;
    }

    private Patient findPatientInQueue(EmergencyWaitingRoom waitingRoom, String patientId) {
        for (Patient patient : waitingRoom.getWaitingPatients()) {
            if (patient.getPatientID().equals(patientId)) {
                return patient;
            }
        }
        return null;
    }
}
