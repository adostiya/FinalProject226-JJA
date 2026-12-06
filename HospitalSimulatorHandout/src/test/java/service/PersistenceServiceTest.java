package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import model.Visit;
import model.VisitStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import persistence.DatabaseManager;
import persistence.HospitalSnapshot;
import staff_assignment.Seniority;
import staff_assignment.StaffMember;

class PersistenceServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void fullStateRoundTripsAndEmptyDatabaseIsReportedWithoutChangingSnapshot() throws Exception {
        copySampleLayout();
        PersistenceService service = new PersistenceService(tempDir);
        OperationResult emptyLoad = service.loadSavedData();
        assertFalse(emptyLoad.isSuccess());
        assertFalse(service.hasData());

        assertTrue(service.loadSampleData().isSuccess());
        service.getSnapshot().getPatients().getPatientByID("P00001").setArrivalHour(0);
        service.getSnapshot().getPatients().getPatientByID("P00002").setArrivalHour(23);
        String before = snapshotState(service.getSnapshot());
        assertTrue(service.saveData().isSuccess());

        PersistenceService restored = new PersistenceService(tempDir);
        OperationResult reload = restored.loadSavedData();
        assertTrue(reload.isSuccess(), reload.getMessage());
        assertEquals(before, snapshotState(restored.getSnapshot()));
    }

    @Test
    void failedLayoutWriteRollsBackDatabaseAndPreservesPreviousState() throws Exception {
        copySampleLayout();
        PersistenceService service = new PersistenceService(tempDir);
        assertTrue(service.loadSampleData().isSuccess());
        service.getSnapshot().getPatients().getPatientByID("P00001").setFirstName("Changed");

        Files.writeString(tempDir.resolve("data/live"), "not a directory");
        OperationResult failedSave = service.saveData();
        assertFalse(failedSave.isSuccess());

        Files.delete(tempDir.resolve("data/live"));
        PersistenceService restored = new PersistenceService(tempDir);
        OperationResult reload = restored.loadSavedData();
        assertTrue(reload.isSuccess(), reload.getMessage());
        assertEquals("Mara", restored.getSnapshot().getPatients().getPatientByID("P00001").getFirstName());
    }

    @Test
    void databaseConstraintFailureRollsBackAllEarlierRepositoryWrites() throws Exception {
        copySampleLayout();
        PersistenceService service = new PersistenceService(tempDir);
        assertTrue(service.loadSampleData().isSuccess());
        service.getSnapshot().getPatients().getPatientByID("P00001").setFirstName("Changed");
        try (Connection connection = new DatabaseManager(tempDir.resolve("data/hospital.db")).openConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TRIGGER reject_visits BEFORE INSERT ON visits "
                    + "BEGIN SELECT RAISE(ABORT, 'test failure'); END");
        }

        assertFalse(service.saveData().isSuccess());
        try (Connection connection = new DatabaseManager(tempDir.resolve("data/hospital.db")).openConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("DROP TRIGGER reject_visits");
        }
        PersistenceService restored = new PersistenceService(tempDir);
        OperationResult reload = restored.loadSavedData();
        assertTrue(reload.isSuccess(), reload.getMessage());
        assertEquals("Mara", restored.getSnapshot().getPatients().getPatientByID("P00001").getFirstName());
    }

    @Test
    void corruptedPatientDataFailsReloadWithoutReplacingCurrentSnapshot() throws Exception {
        copySampleLayout();
        PersistenceService service = new PersistenceService(tempDir);
        assertTrue(service.loadSampleData().isSuccess());
        HospitalSnapshot prior = service.getSnapshot();
        try (Connection connection = new DatabaseManager(tempDir.resolve("data/hospital.db")).openConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE patients SET arrival_hour = 24 WHERE patient_id = 'P00001'");
        }

        OperationResult failedReload = service.loadSavedData();
        assertFalse(failedReload.isSuccess());
        assertSame(prior, service.getSnapshot());
    }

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

    @Test
    void visitsAssignmentsWorkloadsAndHistoryReconstructAcrossServiceInstances() throws Exception {
        copySampleLayout();
        PersistenceService first = new PersistenceService(tempDir);
        assertTrue(first.loadSampleData().isSuccess());
        first.getSnapshot().getRoster().assign(Seniority.TECH);
        assertFalse(first.saveData().isSuccess());
        assertTrue(first.loadSavedData().isSuccess());
        assertTrue(first.saveData().isSuccess());

        PersistenceService second = new PersistenceService(tempDir);
        OperationResult reloaded = second.loadSavedData();
        assertTrue(reloaded.isSuccess(), reloaded.getMessage());
        HospitalSnapshot restored = second.getSnapshot();
        assertEquals(8, restored.getVisits().size());
        assertEquals(5, restored.getHistory().getRecordsNewestFirst().size());
        assertEquals(12, restored.getLayout().getLocationCount());
        assertEquals(16, restored.getLayout().getConnectionCount());
        assertEquals(List.of("P00004", "P00005", "P00002", "P00003", "P00001"),
                restored.getWaitingRoom().getWaitingPatients().stream().map(patient -> patient.getPatientID()).toList());
        assertEquals(VisitStatus.ASSIGNED, findVisit(restored, "P00006").getStatus());
        assertEquals("00002", findVisit(restored, "P00006").getAssignedStaffId());
        assertEquals("Treatment Room 1", findVisit(restored, "P00006").getLocation());
        assertSame(restored.getPatients().getPatientByID("P00006"), findVisit(restored, "P00006").getPatient());
        assertEquals(2, findVisit(restored, "P00006").getCareEntries().size());
        assertEquals("V00006", restored.getHistory().getRecordsNewestFirst().get(0).getVisitId());
        assertWorkloadsMatchActiveVisits(restored);

        Visit completed = findVisit(restored, "P00006");
        for (StaffMember member : restored.getRoster().getAllStaff()) {
            if (member.getStaffId().equals(completed.getAssignedStaffId())) {
                restored.getRoster().release(member);
                break;
            }
        }
        completed.complete();
        restored.getPatients().getPatientByID("P00006").setCurrentStage("Completed");
        assertTrue(second.saveData().isSuccess());

        PersistenceService third = new PersistenceService(tempDir);
        assertTrue(third.loadSavedData().isSuccess());
        assertEquals(VisitStatus.COMPLETED, findVisit(third.getSnapshot(), "P00006").getStatus());
        assertWorkloadsMatchActiveVisits(third.getSnapshot());

        HospitalSnapshot unchanged = third.getSnapshot();
        try (Connection connection = new DatabaseManager(tempDir.resolve("data/hospital.db")).openConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE visits SET patient_id = 'P99999' WHERE visit_id = 'V00006'");
        }
        OperationResult failedReload = third.loadSavedData();
        assertFalse(failedReload.isSuccess());
        assertSame(unchanged, third.getSnapshot());
        assertEquals(VisitStatus.COMPLETED, findVisit(third.getSnapshot(), "P00006").getStatus());
    }

    @Test
    void migratesLegacyDatabaseWithoutVisitsAndAssociatesExistingCare() throws Exception {
        copySampleLayout();
        PersistenceService first = new PersistenceService(tempDir);
        assertTrue(first.loadSampleData().isSuccess());
        try (Connection connection = new DatabaseManager(tempDir.resolve("data/hospital.db")).openConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE staff SET case_load = 2 WHERE staff_id = '00002'");
            statement.executeUpdate("INSERT INTO treatment_records "
                    + "(patient_id, treatment_name, timestamp, performed_by, visit_id) "
                    + "VALUES ('P00004', 'Medecine', '06:09', '00005', NULL)");
            statement.executeUpdate("DELETE FROM waiting_room WHERE patient_id = 'P00004'");
            statement.executeUpdate("DELETE FROM visits");
            statement.executeUpdate("UPDATE treatment_records SET visit_id = NULL");
        }

        PersistenceService migrated = new PersistenceService(tempDir);
        OperationResult result = migrated.loadSavedData();
        assertTrue(result.isSuccess(), result.getMessage());
        HospitalSnapshot restored = migrated.getSnapshot();
        assertEquals(8, restored.getVisits().size());
        assertEquals(6, restored.getHistory().getRecordsNewestFirst().size());
        assertEquals("V00004", restored.getHistory().getRecordsNewestFirst().stream()
                .filter(record -> record.getPatientID().equals("P00004"))
                .findFirst().orElseThrow().getVisitId());
        assertEquals(2, findVisit(restored, "P00006").getCareEntries().size());
        assertEquals(1, findVisit(restored, "P00004").getCareEntries().size());
        assertEquals(VisitStatus.ASSIGNED, findVisit(restored, "P00008").getStatus());
        assertWorkloadsMatchActiveVisits(restored);

        PersistenceService reopened = new PersistenceService(tempDir);
        assertTrue(reopened.loadSavedData().isSuccess());
        assertEquals("V00004", reopened.getSnapshot().getHistory().getRecordsNewestFirst().stream()
                .filter(record -> record.getPatientID().equals("P00004"))
                .findFirst().orElseThrow().getVisitId());
    }

    private void copySampleLayout() throws Exception {
        Path sampleLayout = tempDir.resolve(PersistenceService.SAMPLE_LAYOUT);
        Files.createDirectories(sampleLayout.getParent());
        Files.copy(Paths.get("data", "sample", "hospital-layout.csv"), sampleLayout);
    }

    private Visit findVisit(HospitalSnapshot snapshot, String patientId) {
        return snapshot.getVisits().stream()
                .filter(visit -> visit.getPatientID().equals(patientId))
                .findFirst()
                .orElseThrow();
    }

    private void assertWorkloadsMatchActiveVisits(HospitalSnapshot snapshot) {
        Map<String, Integer> activeCounts = new HashMap<>();
        for (Visit visit : snapshot.getVisits()) {
            if (visit.getStatus() == VisitStatus.ASSIGNED) {
                activeCounts.merge(visit.getAssignedStaffId(), 1, Integer::sum);
            }
        }
        for (StaffMember member : snapshot.getRoster().getAllStaff()) {
            assertEquals(activeCounts.getOrDefault(member.getStaffId(), 0), member.getCaseLoad());
        }
    }

    private String snapshotState(HospitalSnapshot snapshot) {
        List<String> state = new ArrayList<>();
        for (patient_intake.Patient patient : snapshot.getPatients().getPatientRegistry()) {
            state.add("P:" + patient.getPatientID() + ":" + patient.getFirstName() + ":" + patient.getLastName()
                    + ":" + patient.getAge() + ":" + patient.getChiefComplaint() + ":" + patient.getTriageLevel()
                    + ":" + patient.getCurrentStage() + ":" + patient.getAssignedRoom() + ":"
                    + patient.getArrivalHour() + ":" + patient.getInsuranceID() + ":" + patient.getServiceMinutes());
        }
        for (patient_intake.Patient patient : snapshot.getWaitingRoom().getWaitingPatients()) {
            state.add("W:" + patient.getPatientID());
        }
        for (StaffMember member : snapshot.getRoster().getAllStaff()) {
            state.add("S:" + member.getStaffId() + ":" + member.getName() + ":" + member.getSeniority()
                    + ":" + member.getCaseLoad());
        }
        for (Visit visit : snapshot.getVisits()) {
            state.add("V:" + visit.getVisitId() + ":" + visit.getPatientID() + ":" + visit.getComplaint() + ":"
                    + visit.getArrivalTime() + ":" + visit.getTriageLevel() + ":" + visit.getStatus() + ":"
                    + visit.getLaneOrder() + ":" + visit.getAssignedStaffId() + ":" + visit.getLocation());
            for (structures.TreatmentRecord record : visit.getCareEntries()) {
                state.add("VC:" + record.getPatientID() + ":" + record.getVisitId() + ":"
                        + record.getTreatmentName() + ":" + record.getTimestamp() + ":" + record.getPerformedBy());
            }
        }
        for (medical_action_tracking.TreatmentRecord record : snapshot.getHistory().getRecordsNewestFirst()) {
            state.add("H:" + record.getPatientID() + ":" + record.getVisitId() + ":" + record.getTreatmentName()
                    + ":" + record.getTimestamp() + ":" + record.getPerformedBy());
        }
        for (String location : snapshot.getLayout().getLocations()) {
            state.add("L:" + location);
        }
        for (persistence.LayoutData.Connection connection : snapshot.getLayout().getConnections()) {
            state.add("E:" + connection.getFrom() + ":" + connection.getTo() + ":" + connection.getWeight());
        }
        return String.join("\n", state);
    }
}
