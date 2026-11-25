package service;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

import medical_action_tracking.EmergencyWaitingRoom;
import medical_action_tracking.TreatmentHistory;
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
                    snapshot.getRoster(), snapshot.getHistory(), layout);
            inTransaction(connection -> {
                writeAll(connection, toSave);
                return Boolean.TRUE;
            });
            layoutRepository.save(layout, resolve(LIVE_LAYOUT));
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
        patientRepository.saveAll(connection, data.getPatients());
        staffRepository.saveAll(connection, data.getRoster());
        visitRepository.saveAll(connection, data.getHistory());
        waitingRoomRepository.saveAll(connection, data.getWaitingRoom());
    }

    private HospitalSnapshot readAll(Connection connection, LayoutData usedLayout) throws PersistenceException {
        PatientRegistry patients = patientRepository.loadAll(connection);
        StaffRoster roster = staffRepository.loadAll(connection);
        Set<String> staffIds = new HashSet<String>();
        for (StaffMember member : roster.getAllStaff()) {
            staffIds.add(member.getStaffId());
        }
        TreatmentHistory history = visitRepository.loadAll(connection, patients, staffIds);
        EmergencyWaitingRoom waitingRoom = waitingRoomRepository.loadAll(connection, patients);
        return new HospitalSnapshot(patients, waitingRoom, roster, history, usedLayout);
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
        int locations = data.getLayout().getLocationCount();
        int connections = data.getLayout().getConnectionCount();
        String message = prefix + patients + " patients, " + staff + " staff, " + waiting + " waiting, " + care
                + " care records, " + locations + " locations, " + connections + " connections.";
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
