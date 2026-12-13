package Gui;

import medical_action_tracking.EmergencyWaitingRoom;
import medical_action_tracking.TreatmentHistory;
import medical_action_tracking.TreatmentRecord;
import patient_intake.Patient;
import patient_intake.PatientRegistry;
import persistence.HospitalSnapshot;
import persistence.LayoutData;
import service.OperationResult;
import service.PersistenceService;
import model.Visit;
import model.VisitStatus;
import staff_assignment.Seniority;
import staff_assignment.StaffMember;
import staff_assignment.StaffRoster;
import structures.HospitalGraph;
import serialization.Json;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

/** Bridges browser requests to the existing hospital services and SQLite persistence. */
public final class BrowserHospitalService {
    private static final DateTimeFormatter CARE_TIME = DateTimeFormatter.ofPattern("HH:mm");

    public record WaitingPatient(String id, String name, String complaint, int triageLevel, int arrivalHour) {
    }

    public record StaffSummary(String id, String name, String seniority, int workload) {
    }

    public record ActiveVisitSummary(
            String visitId, String patientId, String patientName, String staffId, String staffName,
            String location) {
        @Override
        public String toString() {
            return visitId + " \u00B7 " + patientId + " " + patientName + " \u2014 "
                    + staffName + " @ " + location;
        }
    }

    public record CareEntrySummary(
            String visitId, String patientId, String description, String timestamp, String performedBy) {
    }

    public record PatientSearchSummary(
            String patientId, String patientName, int age, String currentStage, String visitId,
            String visitStatus, int triageLevel, String complaint, String staffName, String location,
            List<CareEntrySummary> careEntries) {
        public PatientSearchSummary {
            careEntries = List.copyOf(careEntries);
        }
    }

    private final Path dataRoot = Paths.get(System.getProperty("hospital.root", "."))
            .toAbsolutePath().normalize();
    private final PersistenceService persistence = new PersistenceService(
            dataRoot, dataRoot.resolve("data").resolve("hospital.db"));
    private HospitalGraph graph;

    public BrowserHospitalService() throws java.io.IOException {
        this(true);
    }

    public static BrowserHospitalService withEmptyStart() throws java.io.IOException {
        return new BrowserHospitalService(false);
    }

    private BrowserHospitalService(boolean loadSampleData) throws java.io.IOException {
        Path savedLayout = dataRoot.resolve(PersistenceService.LIVE_LAYOUT);
        OperationResult result = loadSampleData && !Files.isRegularFile(savedLayout)
                ? persistence.loadSampleData()
                : persistence.loadInitialData();
        if (!result.isSuccess()) {
            throw new java.io.IOException(result.getMessage());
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

        json.append("],\"visits\":[");
        List<Visit> visits = snapshot.getVisits();
        for (int i = 0; i < visits.size(); i++) {
            if (i > 0) json.append(',');
            Visit visit = visits.get(i);
            json.append("{\"visitId\":").append(quote(visit.getVisitId()))
                    .append(",\"patientId\":").append(quote(visit.getPatientID()))
                    .append(",\"complaint\":").append(quote(visit.getComplaint()))
                    .append(",\"arrivalTime\":").append(quote(visit.getArrivalTime().toString()))
                    .append(",\"triage\":").append(visit.getTriageLevel())
                    .append(",\"status\":").append(quote(visit.getStatus().name()))
                    .append(",\"laneOrder\":").append(visit.getLaneOrder())
                    .append(",\"staffId\":").append(quote(visit.getAssignedStaffId()))
                    .append(",\"location\":").append(quote(visit.getLocation()))
                    .append(",\"care\":[");
            List<structures.TreatmentRecord> careEntries = visit.getCareEntries();
            for (int careIndex = 0; careIndex < careEntries.size(); careIndex++) {
                if (careIndex > 0) json.append(',');
                structures.TreatmentRecord care = careEntries.get(careIndex);
                json.append("{\"treatment\":").append(quote(care.getTreatmentName()))
                        .append(",\"timestamp\":").append(quote(care.getTimestamp()))
                        .append(",\"staffId\":").append(quote(care.getPerformedBy())).append('}');
            }
            json.append("]}");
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
                    .append(",\"by\":").append(quote(record.getPerformedBy()))
                    .append(",\"visitId\":").append(quote(record.getVisitId())).append('}');
        }

        json.append("],\"active\":[");
        int index = 0;
        for (Visit visit : visits) {
            if (visit.getStatus() != VisitStatus.ASSIGNED) continue;
            if (index++ > 0) json.append(',');
            json.append("{\"patientId\":").append(quote(visit.getPatientID()))
                    .append(",\"staffId\":").append(quote(visit.getAssignedStaffId()))
                    .append(",\"visitId\":").append(quote(visit.getVisitId())).append('}');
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

    public synchronized List<StaffSummary> getStaffSummary() {
        List<StaffSummary> staff = new ArrayList<>();
        for (StaffMember member : requireSnapshot().getRoster().getAllStaff()) {
            staff.add(new StaffSummary(member.getStaffId(), member.getName(),
                    member.getSeniority().name(), member.getCaseLoad()));
        }
        return List.copyOf(staff);
    }

    public synchronized List<ActiveVisitSummary> getActiveVisits() {
        HospitalSnapshot snapshot = requireSnapshot();
        Map<String, String> staffNames = new HashMap<>();
        for (StaffMember member : snapshot.getRoster().getAllStaff()) {
            staffNames.put(member.getStaffId(), member.getName());
        }

        List<ActiveVisitSummary> activeVisits = new ArrayList<>();
        for (Visit visit : snapshot.getVisits()) {
            if (visit.getStatus() != VisitStatus.ASSIGNED) {
                continue;
            }
            Patient patient = visit.getPatient();
            activeVisits.add(new ActiveVisitSummary(visit.getVisitId(), visit.getPatientID(),
                    patient.getFirstName() + " " + patient.getLastName(), visit.getAssignedStaffId(),
                    staffNames.getOrDefault(visit.getAssignedStaffId(), "Unknown staff"), visit.getLocation()));
        }
        return List.copyOf(activeVisits);
    }

    public synchronized List<String> getLocations() {
        return List.copyOf(requireSnapshot().getLayout().getLocations());
    }

    public synchronized List<CareEntrySummary> getCareHistory() {
        List<CareEntrySummary> entries = new ArrayList<>();
        for (TreatmentRecord record : requireSnapshot().getHistory().getRecordsNewestFirst()) {
            entries.add(new CareEntrySummary(record.getVisitId(), record.getPatientID(),
                    record.getTreatmentName(), record.getTimestamp(), record.getPerformedBy()));
        }
        return List.copyOf(entries);
    }

    public synchronized Optional<PatientSearchSummary> searchPatient(String patientId) {
        String normalizedId = patientId == null ? "" : patientId.trim().toUpperCase(Locale.ROOT);
        Patient patient = requireSnapshot().getPatients().getPatientByID(normalizedId);
        if (patient == null) {
            return Optional.empty();
        }

        Visit visit = findVisitByPatientId(normalizedId);
        if (visit == null) {
            throw new IllegalStateException("Patient " + normalizedId + " has no Visit.");
        }
        String staffName = "Not assigned";
        for (StaffMember member : requireSnapshot().getRoster().getAllStaff()) {
            if (member.getStaffId().equals(visit.getAssignedStaffId())) {
                staffName = member.getName() + " (" + member.getStaffId() + ")";
                break;
            }
        }
        List<CareEntrySummary> careEntries = new ArrayList<>();
        for (structures.TreatmentRecord record : visit.getCareEntries()) {
            careEntries.add(new CareEntrySummary(visit.getVisitId(), normalizedId,
                    record.getTreatmentName(), record.getTimestamp(), record.getPerformedBy()));
        }
        return Optional.of(new PatientSearchSummary(normalizedId,
                patient.getFirstName() + " " + patient.getLastName(), patient.getAge(),
                patient.getCurrentStage(), visit.getVisitId(), visit.getStatus().name(),
                visit.getTriageLevel(), visit.getComplaint(), staffName, visit.getLocation(), careEntries));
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
            case "move":
                return move(fields);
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
        Visit visit = new Visit(nextVisitId(), patient, complaint);
        requireSnapshot().getVisits().add(visit);
        synchronizeWaitingOrders();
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

        Patient patient = waitingRoom.getWaitingPatients().get(0);
        Visit visit = findVisit(patient.getPatientID(), VisitStatus.WAITING);
        if (visit == null) {
            throw new IllegalStateException("The next waiting patient has no waiting Visit.");
        }
        StaffMember member = snapshot.getRoster().assign(required);
        Patient dequeued = waitingRoom.nextPatient();
        if (dequeued == null || !dequeued.getPatientID().equals(patient.getPatientID())) {
            snapshot.getRoster().release(member);
            throw new IllegalStateException("The waiting room changed while assigning the next patient.");
        }
        patient.setCurrentStage("In Treatment");
        patient.setAssignedRoom("Treatment Room 1");
        visit.assignTo(member.getStaffId(), patient.getAssignedRoom());
        synchronizeWaitingOrders();
        return "Assigned " + member.getName() + " (" + member.getStaffId() + ") to "
                + patient.getPatientID() + ".";
    }

    private String recordCare(Map<String, String> fields) {
        String patientId = value(fields, "patient").trim();
        String description = value(fields, "care").trim();
        Visit visit = findVisit(patientId, VisitStatus.ASSIGNED);
        if (visit == null) throw new IllegalArgumentException("Select an active assigned patient.");
        if (description.isEmpty()) throw new IllegalArgumentException("Care description is required.");
        medical_action_tracking.TreatmentRecord record = requireSnapshot().getHistory().addTreatment(patientId,
                description, LocalDateTime.now().format(CARE_TIME), visit.getAssignedStaffId(), visit.getVisitId());
        visit.addCareEntry(record);
        return "Recorded care for " + patientId + ".";
    }

    private String complete(Map<String, String> fields) {
        String patientId = value(fields, "patient").trim();
        Visit visit = findVisit(patientId, VisitStatus.ASSIGNED);
        if (visit == null) throw new IllegalArgumentException("Select an active assigned patient.");
        StaffRoster roster = requireSnapshot().getRoster();
        StaffMember assignedStaff = null;
        for (StaffMember member : roster.getAllStaff()) {
            if (member.getStaffId().equals(visit.getAssignedStaffId())) {
                assignedStaff = member;
                break;
            }
        }
        if (assignedStaff == null || assignedStaff.getCaseLoad() == 0) {
            throw new IllegalStateException("The assigned staff member has no releasable active workload.");
        }
        roster.release(assignedStaff);
        visit.complete();
        Patient patient = requireSnapshot().getPatients().getPatientByID(patientId);
        patient.setCurrentStage("Completed");
        return "Completed visit for " + patientId + ".";
    }

    private String move(Map<String, String> fields) {
        String visitId = value(fields, "visitId").trim();
        String destination = value(fields, "destination").trim();
        Visit visit = findVisitById(visitId);
        if (visit == null || visit.getStatus() != VisitStatus.ASSIGNED) {
            throw new IllegalArgumentException("Active assigned Visit " + visitId + " was not found.");
        }
        if (!requireSnapshot().getLayout().hasLocation(destination)) {
            throw new IllegalArgumentException("Invalid destination location: " + destination);
        }
        visit.moveTo(destination);
        visit.getPatient().setAssignedRoom(destination);
        return "Moved visit " + visitId + " to " + destination + ".";
    }

    private String undo() {
        List<TreatmentRecord> records = requireSnapshot().getHistory().getRecordsNewestFirst();
        if (records.isEmpty()) throw new IllegalArgumentException("There is no care entry to undo.");
        TreatmentRecord newest = records.get(0);
        Visit visit = newest.getVisitId() == null ? null : findVisitById(newest.getVisitId());
        if (visit == null || !visit.getCareEntries().contains(newest)) {
            throw new IllegalStateException("The newest care entry has no matching Visit record.");
        }
        TreatmentRecord removed = requireSnapshot().getHistory().undoLastAction();
        if (removed == null || !visit.removeCareEntry(removed)) {
            throw new IllegalStateException("The newest care entry was not present in its Visit.");
        }
        return "Removed newest care entry for " + removed.getPatientID() + ".";
    }

    private String save() throws Exception {
        OperationResult result = persistence.saveData();
        if (!result.isSuccess()) throw new IllegalStateException(result.getMessage());
        return result.getMessage();
    }

    private String reload() throws Exception {
        OperationResult result = persistence.loadSavedData();
        if (!result.isSuccess()) throw new IllegalStateException(result.getMessage());
        rebuildGraph();
        return result.getMessage();
    }

    private String route(Map<String, String> fields) {
        String start = value(fields, "start");
        String destination = value(fields, "destination");
        LayoutData layout = requireSnapshot().getLayout();
        if (!layout.hasLocation(start)) {
            throw new IllegalArgumentException("Invalid start location: " + start);
        }
        if (!layout.hasLocation(destination)) {
            throw new IllegalArgumentException("Invalid destination location: " + destination);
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

    private Visit findVisit(String patientId, VisitStatus status) {
        for (Visit visit : requireSnapshot().getVisits()) {
            if (visit.getPatientID().equals(patientId) && visit.getStatus() == status) {
                return visit;
            }
        }
        return null;
    }

    private Visit findVisitById(String visitId) {
        for (Visit visit : requireSnapshot().getVisits()) {
            if (visit.getVisitId().equals(visitId)) {
                return visit;
            }
        }
        return null;
    }

    private Visit findVisitByPatientId(String patientId) {
        for (Visit visit : requireSnapshot().getVisits()) {
            if (visit.getPatientID().equals(patientId)) {
                return visit;
            }
        }
        return null;
    }

    private String nextVisitId() {
        Set<String> usedIds = new HashSet<>();
        for (Visit visit : requireSnapshot().getVisits()) {
            usedIds.add(visit.getVisitId());
        }
        int nextId = 1;
        String candidate;
        do {
            candidate = String.format(Locale.ROOT, "V%05d", nextId++);
        } while (usedIds.contains(candidate));
        return candidate;
    }

    private void synchronizeWaitingOrders() {
        Map<Integer, Integer> laneOrders = new HashMap<>();
        for (Patient patient : requireSnapshot().getWaitingRoom().getWaitingPatients()) {
            int order = laneOrders.merge(patient.getTriageLevel(), 1, Integer::sum);
            Visit visit = findVisit(patient.getPatientID(), VisitStatus.WAITING);
            if (visit == null) {
                throw new IllegalStateException("Waiting patient " + patient.getPatientID()
                        + " has no waiting Visit.");
            }
            visit.setLaneOrder(order);
        }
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
        return Json.quote(text);
    }

}
