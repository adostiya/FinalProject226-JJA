package Gui;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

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

    @Test
    void applicationStartupStartsWithoutPatientsOrAssignedVisits() throws Exception {
        Path savedLayout = temporaryDirectory.resolve("data/live/hospital-layout.csv");
        Files.createDirectories(savedLayout.getParent());
        Files.copy(Path.of("data", "sample", "hospital-layout.csv"), savedLayout);
        BrowserHospitalService hospital = BrowserHospitalService.withEmptyStart();

        assertTrue(hospital.getWaitingPatients().isEmpty());
        assertTrue(hospital.getActiveVisits().isEmpty());
        assertTrue(hospital.getCareHistory().isEmpty());
        assertEquals(5, hospital.getStaffSummary().size());
        assertTrue(hospital.getStaffSummary().stream().allMatch(staff -> staff.workload() == 0));
        assertTrue(hospital.getLayoutSummary().contains("12 locations, 16 connections"));

        BrowserHospitalService reloaded = BrowserHospitalService.withEmptyStart();
        assertTrue(reloaded.getWaitingPatients().isEmpty());
        assertTrue(reloaded.getActiveVisits().isEmpty());
        assertTrue(reloaded.getCareHistory().isEmpty());
    }

    @Test
    void swingSearchDoesNotDisplayUnregisteredWireframePatients() throws Exception {
        BrowserHospitalService hospital = BrowserHospitalService.withEmptyStart();
        AtomicReference<String> statusMessage = new AtomicReference<>();
        AtomicReference<SearchPanel> panelReference = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            SearchPanel panel = new SearchPanel(new UI.StatusSink() {
                @Override
                public void success(String message) {
                    statusMessage.set(message);
                }

                @Override
                public void error(String message) {
                    statusMessage.set(message);
                }
            }, hospital);
            panelReference.set(panel);
            findTextField(panel).setText("P00002");
            findButton(panel, "Search").doClick();
            assertTrue(statusMessage.get().contains("No patient found"));
            assertEquals("", findTextArea(panel).getText());
        });

        hospital.perform("register", Map.of(
                "id", "P00002",
                "first", "Alex",
                "last", "Rivera",
                "age", "27",
                "complaint", "Headache",
                "triage", "2"));
        SwingUtilities.invokeAndWait(() -> {
            findButton(panelReference.get(), "Search").doClick();
            assertTrue(statusMessage.get().contains("Found patient P00002"));
            assertTrue(findTextArea(panelReference.get()).getText().contains("Alex Rivera"));
            assertFalse(findTextArea(panelReference.get()).getText().contains("Jonas Okafor"));
        });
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

    @Test
    void registrationRejectsDuplicatePatientIdsWithoutChangingState() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();
        hospital.perform("register", Map.of(
                "id", "P00009",
                "first", "Priya",
                "last", "Nair",
                "age", "38",
                "complaint", "Minor burn",
                "triage", "1"));
        String validState = hospital.getStateJson();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> hospital.perform("register", Map.of(
                        "id", "P00009",
                        "first", "Alex",
                        "last", "Rivera",
                        "age", "27",
                        "complaint", "Headache",
                        "triage", "2")));

        assertTrue(error.getMessage().contains("P00009"));
        assertTrue(error.getMessage().contains("already registered"));
        assertEquals(validState, hospital.getStateJson());
    }

    @Test
    void activeVisitCanMoveToValidLocationAndMovementPersists() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();
        BrowserHospitalService.ActiveVisitSummary activeVisit = hospital.getActiveVisits().get(0);

        assertTrue(hospital.perform("move", Map.of(
                "visitId", activeVisit.visitId(),
                "destination", "Radiology")).contains("Radiology"));
        assertEquals("Radiology", hospital.getActiveVisits().stream()
                .filter(visit -> visit.visitId().equals(activeVisit.visitId()))
                .findFirst()
                .orElseThrow()
                .location());
        hospital.perform("save", Map.of());

        BrowserHospitalService reloaded = new BrowserHospitalService();
        assertEquals("Radiology", reloaded.getActiveVisits().stream()
                .filter(visit -> visit.visitId().equals(activeVisit.visitId()))
                .findFirst()
                .orElseThrow()
                .location());

        String validState = reloaded.getStateJson();
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reloaded.perform("move", Map.of(
                        "visitId", activeVisit.visitId(),
                        "destination", "Unknown Wing")));
        assertTrue(error.getMessage().contains("Unknown Wing"));
        assertEquals(validState, reloaded.getStateJson());
    }

    @Test
    void routingNamesTheInvalidLocation() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();

        IllegalArgumentException startError = assertThrows(IllegalArgumentException.class,
                () -> hospital.perform("route", Map.of(
                        "start", "Unknown Start",
                        "destination", "Radiology")));
        assertTrue(startError.getMessage().contains("Unknown Start"));

        IllegalArgumentException destinationError = assertThrows(IllegalArgumentException.class,
                () -> hospital.perform("route", Map.of(
                        "start", "Entrance",
                        "destination", "Unknown Destination")));
        assertTrue(destinationError.getMessage().contains("Unknown Destination"));
    }

    @Test
    void recordingCareDoesNotRemovePatientsFromWaitingQueues() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();
        List<String> waitingBefore = hospital.getWaitingPatients().stream()
                .map(BrowserHospitalService.WaitingPatient::id)
                .toList();

        assertFalse(waitingBefore.isEmpty());
        hospital.perform("care", Map.of(
                "patient", "P00006",
                "care", "Routine assessment"));

        assertEquals(waitingBefore, hospital.getWaitingPatients().stream()
                .map(BrowserHospitalService.WaitingPatient::id)
                .toList());
    }

    @Test
    void staffAndHistorySummariesReflectWorkflowAndSqliteReload() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();
        Map<String, Integer> workloadsBefore = hospital.getStaffSummary().stream()
                .collect(java.util.stream.Collectors.toMap(
                        BrowserHospitalService.StaffSummary::id,
                        BrowserHospitalService.StaffSummary::workload));
        hospital.perform("assign", Map.of("seniority", "NURSE"));
        BrowserHospitalService.ActiveVisitSummary activeVisit = hospital.getActiveVisits().stream()
                .filter(visit -> visit.patientId().equals("P00004"))
                .findFirst()
                .orElseThrow();
        int assignedWorkload = hospital.getStaffSummary().stream()
                .filter(member -> member.id().equals(activeVisit.staffId()))
                .findFirst()
                .orElseThrow().workload();
        assertEquals(workloadsBefore.get(activeVisit.staffId()) + 1, assignedWorkload);

        hospital.perform("care", Map.of(
                "patient", activeVisit.patientId(),
                "care", "Care entry shown in Swing"));
        BrowserHospitalService.CareEntrySummary newestCare = hospital.getCareHistory().get(0);
        assertEquals(activeVisit.visitId(), newestCare.visitId());
        assertEquals(activeVisit.patientId(), newestCare.patientId());
        assertEquals("Care entry shown in Swing", newestCare.description());

        hospital.perform("save", Map.of());
        BrowserHospitalService reloaded = new BrowserHospitalService();
        assertEquals("Care entry shown in Swing", reloaded.getCareHistory().get(0).description());
        assertTrue(reloaded.getActiveVisits().stream()
                .anyMatch(visit -> visit.visitId().equals(activeVisit.visitId())));

        reloaded.perform("complete", Map.of("patient", activeVisit.patientId()));
        assertFalse(reloaded.getActiveVisits().stream()
                .anyMatch(visit -> visit.visitId().equals(activeVisit.visitId())));
        assertEquals(workloadsBefore.get(activeVisit.staffId()), reloaded.getStaffSummary().stream()
                .filter(member -> member.id().equals(activeVisit.staffId()))
                .findFirst()
                .orElseThrow()
                .workload());
    }

    @Test
    void swingStaffCarePanelRunsLiveWorkflowActions() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();
        AtomicReference<StaffCarePanel> panelReference = new AtomicReference<>();
        AtomicReference<String> statusMessage = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            StaffCarePanel panel = new StaffCarePanel(new UI.StatusSink() {
                @Override
                public void success(String message) {
                    statusMessage.set(message);
                }

                @Override
                public void error(String message) {
                    statusMessage.set(message);
                }
            }, hospital, () -> panelReference.get().refresh());
            panelReference.set(panel);

            int waitingBefore = hospital.getWaitingPatients().size();
            findButton(panel, "Assign next patient").doClick();
            assertEquals(waitingBefore - 1, hospital.getWaitingPatients().size());

            findTextField(panel).setText("Swing panel care entry");
            findButton(panel, "Record care").doClick();
            BrowserHospitalService.CareEntrySummary recordedCare = hospital.getCareHistory().get(0);
            assertEquals("Swing panel care entry", recordedCare.description());

            findButton(panel, "Complete visit").doClick();
            assertFalse(hospital.getActiveVisits().stream()
                    .anyMatch(visit -> visit.patientId().equals(recordedCare.patientId())));
            assertTrue(statusMessage.get().contains("Completed visit"));
        });
    }

    @Test
    void swingHistoryPanelUsesLiveUndoSaveAndReloadActions() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();
        AtomicReference<HistoryPersistencePanel> panelReference = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            HistoryPersistencePanel panel = new HistoryPersistencePanel(
                    new UI.StatusSink() {
                        @Override
                        public void success(String message) {
                        }

                        @Override
                        public void error(String message) {
                            throw new AssertionError(message);
                        }
                    }, hospital, () -> panelReference.get().refresh());
            panelReference.set(panel);

            int initialCount = hospital.getCareHistory().size();
            findButton(panel, "Undo newest entry").doClick();
            assertEquals(initialCount - 1, hospital.getCareHistory().size());

            findButton(panel, "Save to SQLite").doClick();
            try {
                hospital.perform("care", Map.of(
                        "patient", "P00006",
                        "care", "Unsaved care entry"));
            } catch (Exception exception) {
                throw new AssertionError(exception);
            }
            assertEquals("Unsaved care entry", hospital.getCareHistory().get(0).description());

            findButton(panel, "Reload from SQLite").doClick();
            assertFalse(hospital.getCareHistory().stream()
                    .anyMatch(entry -> "Unsaved care entry".equals(entry.description())));
            assertEquals(initialCount - 1, hospital.getCareHistory().size());
        });
    }

    @Test
    void swingNavigationUsesLiveVisitsAndMovesTheSelectedVisit() throws Exception {
        BrowserHospitalService hospital = new BrowserHospitalService();
        if (hospital.getActiveVisits().isEmpty()) {
            hospital.perform("assign", Map.of("seniority", "NURSE"));
        }
        BrowserHospitalService.ActiveVisitSummary activeVisit = hospital.getActiveVisits().get(0);
        AtomicReference<NavigationPanel> panelReference = new AtomicReference<>();
        AtomicReference<String> statusMessage = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            NavigationPanel panel = new NavigationPanel(new UI.StatusSink() {
                @Override
                public void success(String message) {
                    statusMessage.set(message);
                }

                @Override
                public void error(String message) {
                    statusMessage.set(message);
                }
            }, hospital);
            panelReference.set(panel);

            List<JComboBox<?>> selectors = findComboBoxes(panel);
            assertEquals(3, selectors.size());
            BrowserHospitalService.ActiveVisitSummary selected =
                    (BrowserHospitalService.ActiveVisitSummary) selectors.get(0).getSelectedItem();
            assertEquals(activeVisit.visitId(), selected.visitId());
            findButton(panel, "Use visit location").doClick();
            assertEquals(activeVisit.location(), selectors.get(1).getSelectedItem());
            selectors.get(2).setSelectedItem("Radiology");
            findButton(panel, "Find route").doClick();
            assertTrue(statusMessage.get().contains("Route found"));
            findButton(panel, "Move visit here").doClick();
        });

        assertTrue(statusMessage.get().contains("Moved visit"));
        assertEquals("Radiology", hospital.getActiveVisits().stream()
                .filter(visit -> visit.visitId().equals(activeVisit.visitId()))
                .findFirst()
                .orElseThrow()
                .location());
        SwingUtilities.invokeAndWait(() -> {
            BrowserHospitalService.ActiveVisitSummary selected =
                    (BrowserHospitalService.ActiveVisitSummary) findComboBoxes(panelReference.get())
                            .get(0).getSelectedItem();
            assertEquals("Radiology", selected.location());
        });
    }

    private List<JComboBox<?>> findComboBoxes(Container container) {
        List<JComboBox<?>> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (component instanceof JComboBox<?> comboBox) {
                found.add(comboBox);
            }
            if (component instanceof Container child) {
                found.addAll(findComboBoxes(child));
            }
        }
        return found;
    }

    private JButton findButton(Container container, String text) {
        JButton found = findButtonOrNull(container, text);
        if (found == null) {
            throw new AssertionError("Could not find button: " + text);
        }
        return found;
    }

    private JButton findButtonOrNull(Container container, String text) {
        for (Component component : container.getComponents()) {
            if (component instanceof JButton button && text.equals(button.getText())) {
                return button;
            }
            if (component instanceof Container child) {
                JButton found = findButtonOrNull(child, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private JTextField findTextField(Container container) {
        JTextField found = findTextFieldOrNull(container);
        if (found == null) {
            throw new AssertionError("Could not find text field.");
        }
        return found;
    }

    private JTextArea findTextArea(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextArea area) {
                return area;
            }
            if (component instanceof Container child) {
                JTextArea found = findTextAreaOrNull(child);
                if (found != null) {
                    return found;
                }
            }
        }
        throw new AssertionError("Could not find text area.");
    }

    private JTextArea findTextAreaOrNull(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextArea area) {
                return area;
            }
            if (component instanceof Container child) {
                JTextArea found = findTextAreaOrNull(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private JTextField findTextFieldOrNull(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextField field) {
                return field;
            }
            if (component instanceof Container child) {
                JTextField found = findTextFieldOrNull(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private String activeAssignments(String stateJson) {
        int start = stateJson.indexOf("\"active\":[") + "\"active\":[".length();
        int end = stateJson.indexOf("],\"locations\"", start);
        return stateJson.substring(start, end);
    }
}
