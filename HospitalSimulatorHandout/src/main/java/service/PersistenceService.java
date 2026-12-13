package service;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import medical_action_tracking.EmergencyWaitingRoom;
import medical_action_tracking.TreatmentHistory;
import medical_action_tracking.TreatmentRecord;
import model.VisitStatus;
import model.Visit;
import patient_intake.Patient;
import patient_intake.PatientRegistry;
import persistence.DatabaseManager;
import persistence.HospitalSnapshot;
import persistence.LayoutData;
import persistence.LayoutRepository;
import persistence.PatientRepository;
import persistence.PersistenceException;
import persistence.SampleDataLoader;
import persistence.StaffRepository;
import persistence.VisitRepository;
import persistence.WaitingRoomRepository;
import staff_assignment.StaffMember;
import staff_assignment.StaffRoster;

public class PersistenceService {
    public static final String SAMPLE_LAYOUT = "data/sample/hospital-layout.csv";
    public static final String LIVE_LAYOUT = "data/live/hospital-layout.csv";
    public static final String UNCHANGED_NOTE = "Current data was not changed.";

    private interface DatabaseWork<T> {
        T run(Connection connection) throws PersistenceException;
    }

    private final Path baseDirectory;
    private final DatabaseManager database;
    private final LayoutRepository layoutRepository = new LayoutRepository();
    private final PatientRepository patientRepository = new PatientRepository();
    private final StaffRepository staffRepository = new StaffRepository();
    private final VisitRepository visitRepository = new VisitRepository();
    private final WaitingRoomRepository waitingRoomRepository = new WaitingRoomRepository();

    private HospitalSnapshot snapshot;
    private LayoutData layout;

    public PersistenceService() {
        this(Paths.get(""));
    }

    public PersistenceService(Path baseDirectory) {
        this(baseDirectory, baseDirectory.resolve(DatabaseManager.DEFAULT_DATABASE));
    }

    public PersistenceService(Path baseDirectory, Path databaseFile) {
        this.baseDirectory = baseDirectory.toAbsolutePath().normalize();
        this.database = new DatabaseManager(databaseFile);
    }

    public OperationResult loadSampleData() {
        try {
            LayoutData sampleLayout = layoutRepository.load(resolve(SAMPLE_LAYOUT));
            HospitalSnapshot loaded = inTransaction(connection -> {
                if (patientRepository.count(connection) == 0) {
                    writeAll(connection, SampleDataLoader.build(sampleLayout));
                }
                return readAll(connection, sampleLayout);
            });
            snapshot = loaded;
            layout = sampleLayout;
            return describe("Loaded sample data: ", loaded);
        } catch (PersistenceException exception) {
            return OperationResult.failure("Load failed: " + exception.getMessage() + " " + UNCHANGED_NOTE);
        } catch (RuntimeException exception) {
            return OperationResult.failure("Load failed: unexpected problem ("
                    + exception.getClass().getSimpleName() + ": " + exception.getMessage() + "). " + UNCHANGED_NOTE);
        }
    }

    public OperationResult loadInitialData() {
        try {
            Path liveLayout = resolve(LIVE_LAYOUT);
            Path layoutFile = Files.isRegularFile(liveLayout) ? liveLayout : resolve(SAMPLE_LAYOUT);
            LayoutData initialLayout = layoutRepository.load(layoutFile);
            HospitalSnapshot loaded = inTransaction(connection -> {
                if (!hasStoredRows(connection)) {
                    writeAll(connection, SampleDataLoader.buildEmpty(initialLayout));
                }
                return readAll(connection, initialLayout);
            });
            snapshot = loaded;
            layout = initialLayout;
            return describe("Loaded hospital data: ", loaded);
        } catch (PersistenceException exception) {
            return OperationResult.failure("Load failed: " + exception.getMessage() + " " + UNCHANGED_NOTE);
        } catch (RuntimeException exception) {
            return OperationResult.failure("Load failed: unexpected problem ("
                    + exception.getClass().getSimpleName() + ": " + exception.getMessage() + "). " + UNCHANGED_NOTE);
        }
    }

    public OperationResult loadSavedData() {
        try {
            Path liveLayout = resolve(LIVE_LAYOUT);
            Path layoutFile = Files.isRegularFile(liveLayout) ? liveLayout : resolve(SAMPLE_LAYOUT);
            LayoutData loadedLayout = layoutRepository.load(layoutFile);
            HospitalSnapshot loaded = inTransaction(connection -> {
                if (patientRepository.count(connection) == 0) {
                    throw new PersistenceException("the database has no saved patients. Load the sample data first.");
                }
                return readAll(connection, loadedLayout);
            });
            snapshot = loaded;
            layout = loadedLayout;
            return describe("Loaded saved data: ", loaded);
        } catch (PersistenceException exception) {
            return OperationResult.failure("Load failed: " + exception.getMessage() + " " + UNCHANGED_NOTE);
        } catch (RuntimeException exception) {
            return OperationResult.failure("Load failed: unexpected problem ("
                    + exception.getClass().getSimpleName() + ": " + exception.getMessage() + "). " + UNCHANGED_NOTE);
        }
    }

    public OperationResult loadLayout(String relativeFile) {
        try {
            LayoutData loaded = layoutRepository.load(resolve(relativeFile));
            layout = loaded;
            return OperationResult.success("Loaded layout " + relativeFile + ": " + loaded.getLocationCount()
                    + " locations, " + loaded.getConnectionCount() + " connections.",
                    0, 0, 0, 0, loaded.getLocationCount(), loaded.getConnectionCount());
        } catch (PersistenceException exception) {
            return OperationResult.failure("Layout load failed: " + exception.getMessage() + " " + UNCHANGED_NOTE);
        } catch (RuntimeException exception) {
            return OperationResult.failure("Layout load failed: unexpected problem ("
                    + exception.getClass().getSimpleName() + ": " + exception.getMessage() + "). " + UNCHANGED_NOTE);
        }
    }

    public OperationResult saveData() {
        if (snapshot == null) {
            return OperationResult.failure("Save failed: no data has been loaded yet.");
        }
        try {
            HospitalSnapshot toSave = new HospitalSnapshot(snapshot.getPatients(), snapshot.getWaitingRoom(),
                    snapshot.getRoster(), snapshot.getHistory(), layout, snapshot.getVisits());
            Path layoutFile = resolve(LIVE_LAYOUT);
            byte[] previousLayout = layoutRepository.readExisting(layoutFile);
            try {
                inTransaction(connection -> {
                    writeAll(connection, toSave);
                    layoutRepository.save(layout, layoutFile);
                    return Boolean.TRUE;
                });
            } catch (PersistenceException | RuntimeException exception) {
                try {
                    layoutRepository.restore(layoutFile, previousLayout);
                } catch (PersistenceException restoreException) {
                    exception.addSuppressed(restoreException);
                    throw new PersistenceException("Save failed and the previous layout could not be restored.",
                            exception);
                }
                throw exception;
            }
            return describe("Saved to data/hospital.db and " + LIVE_LAYOUT + ": ", toSave);
        } catch (PersistenceException exception) {
            return OperationResult.failure("Save failed: " + exception.getMessage());
        } catch (RuntimeException exception) {
            return OperationResult.failure("Save failed: unexpected problem ("
                    + exception.getClass().getSimpleName() + ": " + exception.getMessage() + ").");
        }
    }

    public boolean hasData() {
        return snapshot != null;
    }

    public HospitalSnapshot getSnapshot() {
        return snapshot;
    }

    public LayoutData getLayout() {
        return layout;
    }

    public int getLocationCount() {
        return layout == null ? 0 : layout.getLocationCount();
    }

    public int getConnectionCount() {
        return layout == null ? 0 : layout.getConnectionCount();
    }

    private void writeAll(Connection connection, HospitalSnapshot data) throws PersistenceException {
        validateVisitLocations(data.getVisits(), data.getLayout());
        patientRepository.saveAll(connection, data.getPatients());
        staffRepository.saveAll(connection, data.getRoster());
        waitingRoomRepository.saveAll(connection, data.getWaitingRoom());
        visitRepository.saveAll(connection, data.getHistory(), data.getVisits(), data.getPatients(),
                data.getRoster(), data.getWaitingRoom());
    }

    private HospitalSnapshot readAll(Connection connection, LayoutData usedLayout) throws PersistenceException {
        PatientRegistry patients = patientRepository.loadAll(connection);
        StaffRoster roster = staffRepository.loadAll(connection);
        Set<String> staffIds = new HashSet<String>();
        for (StaffMember member : roster.getAllStaff()) {
            staffIds.add(member.getStaffId());
        }
        EmergencyWaitingRoom waitingRoom = waitingRoomRepository.loadAll(connection, patients);
        List<Visit> visits = visitRepository.loadVisits(connection, patients, staffIds);
        if (visits.isEmpty()) {
            TreatmentHistory legacyHistory = visitRepository.loadAll(connection, patients, staffIds);
            visits = buildLegacyVisits(connection, patients, roster, waitingRoom, legacyHistory);
            visitRepository.saveAll(connection, legacyHistory, visits, patients, roster, waitingRoom);
            visits = visitRepository.loadVisits(connection, patients, staffIds);
        }
        validateVisitLocations(visits, usedLayout);
        visitRepository.validateStoredAssignments(connection, visits);
        TreatmentHistory history = visitRepository.loadAll(connection, patients, staffIds, visits);
        visitRepository.validateState(history, visits, patients, roster, waitingRoom);
        return new HospitalSnapshot(patients, waitingRoom, roster, history, usedLayout, visits);
    }

    private List<Visit> buildLegacyVisits(Connection connection, PatientRegistry patients, StaffRoster roster,
                                          EmergencyWaitingRoom waitingRoom, TreatmentHistory history)
            throws PersistenceException {
        Map<String, Integer> laneOrders = new HashMap<>();
        Map<String, Integer> laneOrderByPatient = new HashMap<>();
        Set<String> waitingIds = new HashSet<>();
        for (Patient patient : waitingRoom.getWaitingPatients()) {
            int laneOrder = laneOrders.merge(Integer.toString(patient.getTriageLevel()), 1, Integer::sum);
            laneOrderByPatient.put(patient.getPatientID(), laneOrder);
            waitingIds.add(patient.getPatientID());
        }

        int activeCount = 0;
        Map<String, Integer> remainingLoads = new HashMap<>();
        Map<String, StaffMember> staffById = new HashMap<>();
        for (StaffMember member : roster.getAllStaff()) {
            activeCount += member.getCaseLoad();
            remainingLoads.put(member.getStaffId(), member.getCaseLoad());
            staffById.put(member.getStaffId(), member);
        }

        List<Patient> assignedPatients = new ArrayList<>();
        List<Patient> imagingPatients = new ArrayList<>();
        for (Patient patient : patients.getPatientRegistry()) {
            if (waitingIds.contains(patient.getPatientID())) {
                continue;
            }
            String stage = patient.getCurrentStage().trim();
            if (stage.equalsIgnoreCase("In Treatment") || stage.equalsIgnoreCase("Assigned")) {
                assignedPatients.add(patient);
            } else if (stage.equalsIgnoreCase("Imaging")) {
                imagingPatients.add(patient);
            }
        }
        if (activeCount < assignedPatients.size()) {
            throw new PersistenceException("Legacy staff workloads are lower than the number of patients in treatment.");
        }
        int imagingCount = Math.min(activeCount - assignedPatients.size(), imagingPatients.size());
        assignedPatients.addAll(imagingPatients.subList(0, imagingCount));
        if (assignedPatients.size() != activeCount) {
            throw new PersistenceException("Legacy staff workloads do not match the patients with active treatment.");
        }

        Map<String, String> assignedStaff = visitRepository.loadLegacyAssignments(connection);
        Set<String> activePatientIds = new HashSet<>();
        for (Patient patient : assignedPatients) {
            activePatientIds.add(patient.getPatientID());
        }
        for (Map.Entry<String, String> assignment : assignedStaff.entrySet()) {
            if (!activePatientIds.contains(assignment.getKey())) {
                throw new PersistenceException("Legacy assignment for patient " + assignment.getKey()
                        + " does not match an active patient.");
            }
            StaffMember member = staffById.get(assignment.getValue());
            Integer remaining = remainingLoads.get(assignment.getValue());
            if (member == null || remaining == null || remaining == 0) {
                throw new PersistenceException("Legacy assignment for patient " + assignment.getKey()
                        + " exceeds the saved workload for staff " + assignment.getValue() + ".");
            }
            remainingLoads.put(assignment.getValue(), remaining - 1);
        }
        for (Patient patient : assignedPatients) {
            if (assignedStaff.containsKey(patient.getPatientID())) {
                continue;
            }
            StaffMember available = null;
            for (StaffMember member : roster.getAllStaff()) {
                if (remainingLoads.get(member.getStaffId()) > 0) {
                    available = member;
                    break;
                }
            }
            if (available == null) {
                throw new PersistenceException("Legacy staff workloads cannot be matched to active patients.");
            }
            assignedStaff.put(patient.getPatientID(), available.getStaffId());
            remainingLoads.put(available.getStaffId(), remainingLoads.get(available.getStaffId()) - 1);
        }
        for (Map.Entry<String, Integer> load : remainingLoads.entrySet()) {
            if (load.getValue() != 0) {
                throw new PersistenceException("Legacy workload for staff " + load.getKey()
                        + " cannot be matched to an active patient.");
            }
        }

        Map<String, String> lastCareStaff = new HashMap<>();
        for (TreatmentRecord record : history.getRecordsNewestFirst()) {
            if (!lastCareStaff.containsKey(record.getPatientID())
                    && record.getPerformedBy() != null && !record.getPerformedBy().isBlank()) {
                lastCareStaff.put(record.getPatientID(), record.getPerformedBy());
            }
        }

        List<Visit> visits = new ArrayList<>();
        Patient[] allPatients = patients.getPatientRegistry();
        for (int i = 0; i < allPatients.length; i++) {
            Patient patient = allPatients[i];
            if (patient.getArrivalHour() > 23) {
                throw new PersistenceException("Legacy patient " + patient.getPatientID()
                        + " has an invalid arrival hour.");
            }
            boolean waiting = waitingIds.contains(patient.getPatientID());
            boolean assigned = assignedStaff.containsKey(patient.getPatientID());
            VisitStatus status = waiting ? VisitStatus.WAITING
                    : assigned ? VisitStatus.ASSIGNED : VisitStatus.COMPLETED;
            String staffId = waiting ? null : assigned ? assignedStaff.get(patient.getPatientID())
                    : lastCareStaff.get(patient.getPatientID());
            visits.add(new Visit(String.format(Locale.ROOT, "V%05d", i + 1), patient,
                    patient.getChiefComplaint(), LocalDate.now().atTime(patient.getArrivalHour(), 0),
                    patient.getTriageLevel(), status,
                    waiting ? laneOrderByPatient.get(patient.getPatientID()) : 0, staffId,
                    patient.getAssignedRoom(), new ArrayList<>()));
        }
        return visits;
    }

    private void validateVisitLocations(List<Visit> visits, LayoutData usedLayout) throws PersistenceException {
        for (Visit visit : visits) {
            if (!usedLayout.hasLocation(visit.getLocation())) {
                throw new PersistenceException("Visit " + visit.getVisitId() + ": location "
                        + visit.getLocation() + " is not in the saved hospital layout.");
            }
        }
    }

    private <T> T inTransaction(DatabaseWork<T> work) throws PersistenceException {
        try (Connection connection = database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (PersistenceException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            } catch (SQLException exception) {
                rollback(connection, exception);
                throw DatabaseManager.wrap("Database transaction failed", exception);
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Database transaction failed", exception);
        }
    }

    private boolean hasStoredRows(Connection connection) throws PersistenceException {
        String sql = "SELECT (SELECT COUNT(*) FROM patients) + (SELECT COUNT(*) FROM staff) "
                + "+ (SELECT COUNT(*) FROM treatment_records) + (SELECT COUNT(*) FROM visits) "
                + "+ (SELECT COUNT(*) FROM gui_assignments) + (SELECT COUNT(*) FROM waiting_room)";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            return rows.next() && rows.getLong(1) > 0;
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not check whether the database contains saved data", exception);
        }
    }

    private void rollback(Connection connection, Exception failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            failure.addSuppressed(rollbackException);
        }
    }

    private OperationResult describe(String prefix, HospitalSnapshot data) {
        int patients = data.getPatients().getPatientRegistry().length;
        int staff = data.getRoster().size();
        int waiting = data.getWaitingRoom().size();
        int care = data.getHistory().getRecordsNewestFirst().size();
        int visits = data.getVisits().size();
        int locations = data.getLayout().getLocationCount();
        int connections = data.getLayout().getConnectionCount();
        String message = prefix + patients + " patients, " + visits + " Visits, " + staff + " staff, " + waiting
                + " waiting, " + care + " care records, " + locations + " locations, " + connections
                + " connections.";
        return OperationResult.success(message, patients, staff, waiting, care, locations, connections);
    }

    private Path resolve(String relativePath) throws PersistenceException {
        if (relativePath == null || relativePath.trim().isEmpty()) {
            throw new PersistenceException("A repository-relative path is required.");
        }
        Path candidate;
        try {
            candidate = Paths.get(relativePath);
        } catch (InvalidPathException exception) {
            throw new PersistenceException("The path is not valid.");
        }
        if (candidate.getRoot() != null) {
            throw new PersistenceException("Use a repository-relative path such as " + SAMPLE_LAYOUT
                    + ", not an absolute path.");
        }
        Path resolved = baseDirectory.resolve(candidate).normalize();
        if (!resolved.startsWith(baseDirectory)) {
            throw new PersistenceException("The path must stay inside the repository.");
        }
        return resolved;
    }
}
