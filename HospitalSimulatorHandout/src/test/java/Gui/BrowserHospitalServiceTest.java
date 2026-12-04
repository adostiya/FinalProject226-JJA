package Gui;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BrowserHospitalServiceTest {
    @TempDir
    Path temporaryDirectory;

    private String previousRoot;

    @BeforeEach
    void setUp() throws Exception {
        previousRoot = System.getProperty("hospital.root");
        System.setProperty("hospital.root", temporaryDirectory.toString());
        Path sampleLayout = Path.of("data", "sample", "hospital-layout.csv");
        Path targetLayout = temporaryDirectory.resolve("data/sample/hospital-layout.csv");
        Files.createDirectories(targetLayout.getParent());
        Files.copy(sampleLayout, targetLayout);
    }

    @AfterEach
    void tearDown() {
        if (previousRoot == null) {
            System.clearProperty("hospital.root");
        } else {
            System.setProperty("hospital.root", previousRoot);
        }
    }

    @Test
    void workflowAndAssignmentsSurviveSavingAndReloadingFromSqlite() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();
        assertTrue(hospital.perform("route", Map.of(
                "start", "Entrance",
                "destination", "Radiology")).contains("Total weight: 18"));

        hospital.perform("register", Map.of(
                "id", "P00009",
                "first", "Priya",
                "last", "Nair",
                "age", "38",
                "complaint", "Minor burn",
                "triage", "1"));
        hospital.perform("assign", Map.of("seniority", "NURSE"));
        hospital.perform("care", Map.of("patient", "P00004", "care", "Wound cleaned"));
        hospital.perform("save", Map.of());

        BrowserHospitalService reloaded = new BrowserHospitalService();
        String restored = reloaded.getStateJson();
        assertTrue(restored.contains("\"patientId\":\"P00004\""));
        assertTrue(restored.contains("\"care\":\"Wound cleaned\""));
        assertTrue(restored.contains("\"visitId\":\"V00004\""));
        assertTrue(restored.contains("\"status\":\"ASSIGNED\""));
        assertTrue(restored.contains("\"id\":\"P00009\""));
        assertTrue(reloaded.perform("route", Map.of(
                "start", "Entrance",
                "destination", "Radiology")).contains("Total weight: 18"));

        reloaded.perform("complete", Map.of("patient", "P00004"));
        assertThrows(IllegalArgumentException.class,
                () -> reloaded.perform("complete", Map.of("patient", "P00004")));
        reloaded.perform("save", Map.of());

        String completed = new BrowserHospitalService().getStateJson();
        assertTrue(completed.contains("\"status\":\"COMPLETED\""));
        assertFalse(activeAssignments(completed).contains("\"patientId\":\"P00004\""));
        assertTrue(completed.contains("\"stage\":\"Completed\""));
        assertTrue(completed.contains("\"load\":0"));
    }

    @Test
    void intakeAppearsInWaitingRoomViewInTriageAndFifoOrder() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();
        assertTrue(hospital.getStateJson().contains("\"layoutCounts\":{\"locations\":12,\"connections\":16}"));
        assertTrue(hospital.perform("route", Map.of(
            "start", "Entrance",
            "destination", "Storage Annex")).contains("No route exists"));
        hospital.perform("register", Map.of(
                "id", "P00009",
                "first", "Priya",
                "last", "Nair",
                "age", "38",
                "complaint", "Minor burn",
                "triage", "1"));

        assertEquals(List.of("P00004", "P00005", "P00009", "P00002", "P00003", "P00001"),
                hospital.getWaitingPatients().stream().map(BrowserHospitalService.WaitingPatient::id).toList());
    }

    @Test
    void registrationRejectsPatientIdsWithoutExactlyFiveDigits() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();

        assertThrows(IllegalArgumentException.class, () -> hospital.perform("register", Map.of(
                "id", "P001",
                "first", "Priya",
                "last", "Nair",
                "age", "38",
                "complaint", "Minor burn",
                "triage", "1")));
    }

    private String activeAssignments(String stateJson) {
        int start = stateJson.indexOf("\"active\":[") + "\"active\":[".length();
        int end = stateJson.indexOf("],\"locations\"", start);
        return stateJson.substring(start, end);
    }
}
