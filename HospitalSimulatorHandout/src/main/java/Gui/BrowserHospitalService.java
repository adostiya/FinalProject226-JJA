package Gui;

import medical_action_tracking.EmergencyWaitingRoom;
import medical_action_tracking.TreatmentHistory;
import medical_action_tracking.TreatmentRecord;
import patient_intake.Patient;
import patient_intake.PatientRegistry;
import persistence.DatabaseManager;
import persistence.HospitalSnapshot;
import persistence.LayoutData;
import service.OperationResult;
import service.PersistenceService;
import staff_assignment.Seniority;
import staff_assignment.StaffMember;
import staff_assignment.StaffRoster;
import structures.HospitalGraph;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/** Bridges browser requests to the existing hospital services and SQLite persistence. */
public final class BrowserHospitalService {
    private static final DateTimeFormatter CARE_TIME = DateTimeFormatter.ofPattern("HH:mm");

    public record WaitingPatient(String id, String name, String complaint, int triageLevel, int arrivalHour) {
    }

    private final Path dataRoot = Paths.get(System.getProperty("hospital.root", "."))
            .toAbsolutePath().normalize();
    private final PersistenceService persistence = new PersistenceService(
            dataRoot, dataRoot.resolve("data").resolve("hospital.db"));
    private final DatabaseManager database = new DatabaseManager(dataRoot.resolve("data").resolve("hospital.db"));
    private final Map<String, String> activeAssignments = new LinkedHashMap<>();
        private HospitalGraph graph;

        public BrowserHospitalService() throws java.io.IOException {
        Path savedLayout = dataRoot.resolve(PersistenceService.LIVE_LAYOUT);
        OperationResult result = Files.isRegularFile(savedLayout)
                ? persistence.loadSavedData()
                : persistence.loadSampleData();
        if (!result.isSuccess()) {
            throw new java.io.IOException(result.getMessage());
        }
        try {
            loadAssignments();
        } catch (SQLException | persistence.PersistenceException exception) {
            throw new java.io.IOException("Could not load active assignments: " + exception.getMessage(), exception);
        }
        rebuildGraph();
    }

    public synchronized String getStateJson() {
        HospitalSnapshot snapshot = requireSnapshot();
        PatientRegistry registry = snapshot.getPatients();
        EmergencyWaitingRoom waitingRoom = snapshot.getWaitingRoom();
        StaffRoster roster = snapshot.getRoster();
        TreatmentHistory history = snapshot.getHistory();
        Set<String> waitingIds = new HashSet<>();
        for (Patient patient : waitingRoom.getWaitingPatients()) {
            waitingIds.add(patient.getPatientID());
        }

        StringBuilder json = new StringBuilder("{\"patients\":[");
        Patient[] patients = registry.getPatientRegistry();
        for (int i = 0; i < patients.length; i++) {
            if (i > 0) json.append(',');
            Patient patient = patients[i];
            json.append("{\"id\":").append(quote(patient.getPatientID()))
                    .append(",\"first\":").append(quote(patient.getFirstName()))
                    .append(",\"last\":").append(quote(patient.getLastName()))
                    .append(",\"name\":").append(quote(patient.getFirstName() + " " + patient.getLastName()))
                    .append(",\"age\":").append(patient.getAge())
                    .append(",\"complaint\":").append(quote(patient.getChiefComplaint()))
                    .append(",\"triage\":").append(patient.getTriageLevel())
                    .append(",\"stage\":").append(quote(patient.getCurrentStage()))
                    .append(",\"room\":").append(quote(patient.getAssignedRoom()))
                    .append(",\"arrivalHour\":").append(patient.getArrivalHour())
                    .append(",\"waiting\":").append(waitingIds.contains(patient.getPatientID()))
                    .append('}');
        }

        json.append("],\"waiting\":[");
        List<Patient> waiting = waitingRoom.getWaitingPatients();
        for (int i = 0; i < waiting.size(); i++) {
            if (i > 0) json.append(',');
            json.append(quote(waiting.get(i).getPatientID()));
        }

        json.append("],\"staff\":[");
        List<StaffMember> staff = roster.getAllStaff();
        for (int i = 0; i < staff.size(); i++) {
            if (i > 0) json.append(',');
            StaffMember member = staff.get(i);
            json.append("{\"id\":").append(quote(member.getStaffId()))
                    .append(",\"name\":").append(quote(member.getName()))
                    .append(",\"role\":").append(quote(member.getSeniority().name()))
                    .append(",\"load\":").append(member.getCaseLoad()).append('}');
        }

        json.append("],\"care\":[");
        List<TreatmentRecord> records = history.getRecordsNewestFirst();
        for (int i = 0; i < records.size(); i++) {
            if (i > 0) json.append(',');
            TreatmentRecord record = records.get(i);
            json.append("{\"patient\":").append(quote(record.getPatientID()))
                    .append(",\"care\":").append(quote(record.getTreatmentName()))
                    .append(",\"timestamp\":").append(quote(record.getTimestamp()))
                    .append(",\"by\":").append(quote(record.getPerformedBy())).append('}');
        }

        json.append("],\"active\":[");
        int index = 0;
        for (Map.Entry<String, String> assignment : activeAssignments.entrySet()) {
            if (index++ > 0) json.append(',');
            json.append("{\"patientId\":").append(quote(assignment.getKey()))
                    .append(",\"staffId\":").append(quote(assignment.getValue())).append('}');
        }

        json.append("],\"locations\":[");
        List<String> locations = snapshot.getLayout().getLocations();
        for (int i = 0; i < locations.size(); i++) {
            if (i > 0) json.append(',');
            json.append(quote(locations.get(i)));
        }
        return json.append("],\"layoutCounts\":{\"locations\":")
                .append(graph.getLocationCount())
                .append(",\"connections\":")
                .append(graph.getConnectionCount())
                .append("}}").toString();
    }

    public synchronized List<WaitingPatient> getWaitingPatients() {
        List<WaitingPatient> waiting = new ArrayList<>();
        for (Patient patient : requireSnapshot().getWaitingRoom().getWaitingPatients()) {
            waiting.add(new WaitingPatient(patient.getPatientID(),
                    patient.getFirstName() + " " + patient.getLastName(), patient.getChiefComplaint(),
                    patient.getTriageLevel(), patient.getArrivalHour()));
        }
        return waiting;
    }

    public synchronized String getLayoutSummary() {
        return "Loaded hospital layout: " + graph.getLocationCount() + " locations, "
                + graph.getConnectionCount() + " connections.";
    }

    public synchronized String perform(String action, Map<String, String> fields) throws Exception {
        switch (action) {
            case "register":
                return register(fields);
            case "assign":
                return assign(fields);
            case "care":
                return recordCare(fields);
            case "complete":
                return complete(fields);
            case "undo":
                return undo();
            case "save":
                return save();
            case "reload":
                return reload();
            case "route":
                return route(fields);
            default:
                throw new IllegalArgumentException("Unknown action.");
        }
    }

    private String register(Map<String, String> fields) {
        String id = value(fields, "id").trim().toUpperCase();
        String first = value(fields, "first").trim();
        String last = value(fields, "last").trim();
        String complaint = value(fields, "complaint").trim();
        int age = parseInteger(fields, "age", "Age must be a whole number from 0 to 120.");
        int triage = parseInteger(fields, "triage", "Triage level must be from 1 to 4.");
        if (!id.matches("P\\d{5}")) throw new IllegalArgumentException("Patient ID must be P followed by 5 digits.");
        if (first.isEmpty()) throw new IllegalArgumentException("First name is required.");
        if (last.isEmpty()) throw new IllegalArgumentException("Last name is required.");
        if (complaint.isEmpty()) throw new IllegalArgumentException("Chief complaint is required.");
        if (age < 0 || age > 120) throw new IllegalArgumentException("Age must be a whole number from 0 to 120.");
        if (triage < 1 || triage > 4) throw new IllegalArgumentException("Triage level must be from 1 to 4.");
        if (requireSnapshot().getPatients().getPatientByID(id) != null) {
            throw new IllegalArgumentException("Patient ID " + id + " is already registered.");
        }

        Patient patient = new Patient(id, first, last, age, complaint, triage, "Waiting",
                "Waiting Room", LocalDateTime.now().getHour(), "");
        requireSnapshot().getPatients().addPatient(patient);
        if (!requireSnapshot().getWaitingRoom().addPatient(patient)) {
            requireSnapshot().getPatients().removePatient(id);
            throw new IllegalStateException("The patient could not be added to the waiting room.");
        }
        return "Registered patient " + id + " in triage lane " + triage + ".";
    }

    private String assign(Map<String, String> fields) {
        HospitalSnapshot snapshot = requireSnapshot();
        EmergencyWaitingRoom waitingRoom = snapshot.getWaitingRoom();
        if (waitingRoom.isEmpty()) throw new NoSuchElementException("The waiting room is empty.");
        Seniority required;
        try {
            required = Seniority.valueOf(value(fields, "seniority"));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Select a valid minimum seniority.");
        }

        StaffMember member = snapshot.getRoster().assign(required);
        Patient patient = waitingRoom.nextPatient();
        patient.setCurrentStage("In Treatment");
        patient.setAssignedRoom("Treatment Room 1");
        activeAssignments.put(patient.getPatientID(), member.getStaffId());
        return "Assigned " + member.getName() + " (" + member.getStaffId() + ") to "
                + patient.getPatientID() + ".";
    }

    private String recordCare(Map<String, String> fields) {
        String patientId = value(fields, "patient").trim();
        String description = value(fields, "care").trim();
        String staffId = activeAssignments.get(patientId);
        if (staffId == null) throw new IllegalArgumentException("Select an active assigned patient.");
        if (description.isEmpty()) throw new IllegalArgumentException("Care description is required.");
        requireSnapshot().getHistory().addTreatment(patientId, description,
                LocalDateTime.now().format(CARE_TIME), staffId);
        return "Recorded care for " + patientId + ".";
    }

    private String complete(Map<String, String> fields) {
        String patientId = value(fields, "patient").trim();
        String staffId = activeAssignments.remove(patientId);
        if (staffId == null) throw new IllegalArgumentException("Select an active assigned patient.");
        StaffRoster roster = requireSnapshot().getRoster();
        for (StaffMember member : roster.getAllStaff()) {
            if (member.getStaffId().equals(staffId)) {
                roster.release(member);
                break;
            }
        }
        Patient patient = requireSnapshot().getPatients().getPatientByID(patientId);
        patient.setCurrentStage("Completed");
        return "Completed visit for " + patientId + ".";
    }

    private String undo() {
        TreatmentRecord removed = requireSnapshot().getHistory().undoLastAction();
        if (removed == null) throw new IllegalArgumentException("There is no care entry to undo.");
        return "Removed newest care entry for " + removed.getPatientID() + ".";
    }

    private String save() throws Exception {
        OperationResult result = persistence.saveData();
        if (!result.isSuccess()) throw new IllegalStateException(result.getMessage());
        saveAssignments();
        return result.getMessage();
    }

    private String reload() throws Exception {
        OperationResult result = persistence.loadSavedData();
        if (!result.isSuccess()) throw new IllegalStateException(result.getMessage());
        loadAssignments();
        rebuildGraph();
        return result.getMessage();
    }

    private String route(Map<String, String> fields) {
        String start = value(fields, "start");
        String destination = value(fields, "destination");
        LayoutData layout = requireSnapshot().getLayout();
        if (!layout.hasLocation(start) || !layout.hasLocation(destination)) {
            throw new IllegalArgumentException("Choose valid start and destination locations.");
        }
        if (start.equals(destination)) return "Already at " + start + ". Total weight: 0.";

        HospitalGraph.Route route = graph.shortestRoute(start, destination).orElse(null);
        if (route == null) {
            return "No route exists from " + start + " to " + destination + ".";
        }
        return "Route found: " + String.join(" → ", route.getLocations())
                + ". Total weight: " + route.getTotalWeight() + ".";
    }

    private void rebuildGraph() {
        graph = new HospitalGraph();
        LayoutData layout = requireSnapshot().getLayout();
        for (String location : layout.getLocations()) graph.addLocation(location);
        for (LayoutData.Connection connection : layout.getConnections()) {
            graph.addConnection(connection.getFrom(), connection.getTo(), connection.getWeight());
        }
    }

    private void saveAssignments() throws SQLException, persistence.PersistenceException {
        try (Connection connection = database.openConnection();
             PreparedStatement clear = connection.prepareStatement("DELETE FROM gui_assignments")) {
            connection.setAutoCommit(false);
            clear.executeUpdate();
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO gui_assignments (patient_id, staff_id) VALUES (?, ?)")) {
                for (Map.Entry<String, String> assignment : activeAssignments.entrySet()) {
                    insert.setString(1, assignment.getKey());
                    insert.setString(2, assignment.getValue());
                    insert.addBatch();
                }
                insert.executeBatch();
            }
            connection.commit();
        }
    }

    private void loadAssignments() throws SQLException, persistence.PersistenceException {
        Map<String, String> loaded = new LinkedHashMap<>();
        try (Connection connection = database.openConnection();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT patient_id, staff_id FROM gui_assignments ORDER BY patient_id");
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                String patientId = rows.getString("patient_id");
                String staffId = rows.getString("staff_id");
                if (requireSnapshot().getPatients().getPatientByID(patientId) != null
                        && hasStaff(requireSnapshot().getRoster(), staffId)) {
                    loaded.put(patientId, staffId);
                }
            }
        }
        activeAssignments.clear();
        activeAssignments.putAll(loaded);
    }

    private boolean hasStaff(StaffRoster roster, String staffId) {
        for (StaffMember member : roster.getAllStaff()) {
            if (member.getStaffId().equals(staffId)) return true;
        }
        return false;
    }

    private HospitalSnapshot requireSnapshot() {
        HospitalSnapshot snapshot = persistence.getSnapshot();
        if (snapshot == null) throw new IllegalStateException("Hospital data has not been loaded.");
        return snapshot;
    }

    private static int parseInteger(Map<String, String> fields, String key, String error) {
        try {
            return Integer.parseInt(value(fields, key));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(error);
        }
    }

    private static String value(Map<String, String> fields, String key) {
        return fields.getOrDefault(key, "");
    }

    private static String quote(String text) {
        if (text == null) return "null";
        StringBuilder escaped = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            switch (character) {
                case '"': escaped.append("\\\""); break;
                case '\\': escaped.append("\\\\"); break;
                case '\b': escaped.append("\\b"); break;
                case '\f': escaped.append("\\f"); break;
                case '\n': escaped.append("\\n"); break;
                case '\r': escaped.append("\\r"); break;
                case '\t': escaped.append("\\t"); break;
                default:
                    if (character < 0x20) escaped.append(String.format("\\u%04x", (int) character));
                    else escaped.append(character);
            }
        }
        return escaped.append('"').toString();
    }
}
