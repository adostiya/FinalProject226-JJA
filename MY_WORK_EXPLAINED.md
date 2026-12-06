# My Work Explained

This guide explains the persistence, reconstruction, tests, and build setup in the Hospital Emergency Tracker. It is based on the code under `HospitalSimulatorHandout/`.

## The Big Picture

The application keeps its working hospital state in Java objects: patients, visits, the waiting room, staff, treatment history, and the hospital map. The browser-facing code changes those objects while the application is running. Persistence is the part that saves that state so it survives a restart. Reconstruction is the reverse: it reads the saved information and builds Java objects that the rest of the application can safely use.

The project stores structured records in SQLite, a small file-based database, and stores the hospital layout in a CSV file, a plain-text table format. Those two formats fit different kinds of data: patient, staff, visit, and care records have references to one another, while a list of rooms and connections is easy to review as a table. `PersistenceService` coordinates both formats and validates that their contents agree before exposing a newly loaded snapshot.

```text
Browser/UI and hospital services
              |
              | patient, visit, staff, queue, and care objects
              v
     PersistenceService
        /           \
       v             v
 SQLite repositories  LayoutRepository
       |             |
       v             v
 data/hospital.db    data/live/hospital-layout.csv
       \             /
        \           /
         v         v
  validate references and values
              |
              v
     reconstructed HospitalSnapshot
              |
              v
 BrowserHospitalService rebuilds HospitalGraph
```

## Part 1: Persistence & Reconstruction Explained

### Files in the persistence path

These are the persistence-layer files that read, validate, and write durable application state:

- `HospitalSimulatorHandout/src/main/java/service/PersistenceService.java` — the main entry point. Its `loadSampleData()`, `loadSavedData()`, `saveData()`, and `loadLayout()` methods coordinate file and database work.
- `HospitalSimulatorHandout/src/main/java/persistence/DatabaseManager.java` — creates/opens the SQLite database, creates tables, adds the `visit_id` column when needed, and migrates older patient IDs.
- `HospitalSimulatorHandout/src/main/java/persistence/HospitalSnapshot.java` — groups the patient registry, waiting room, staff roster, care history, layout, and Visits into one state bundle.
- `HospitalSimulatorHandout/src/main/java/persistence/PatientRepository.java` — saves and reconstructs `patient_intake.Patient` objects and their registry.
- `HospitalSimulatorHandout/src/main/java/persistence/StaffRepository.java` — saves and reconstructs staff members, their seniority, and their workload.
- `HospitalSimulatorHandout/src/main/java/persistence/WaitingRoomRepository.java` — saves and reconstructs the triage lanes and their order.
- `HospitalSimulatorHandout/src/main/java/persistence/VisitRepository.java` — saves and reconstructs Visits and treatment records, and checks their patient, staff, and Visit links.
- `HospitalSimulatorHandout/src/main/java/persistence/LayoutRepository.java` — reads and writes the layout CSV. It validates room names and connections and uses a temporary file plus an atomic replacement when saving.
- `HospitalSimulatorHandout/src/main/java/persistence/LayoutData.java` — holds the validated room names and weighted connections used to build the graph.
- `HospitalSimulatorHandout/src/main/java/persistence/SampleDataLoader.java` — creates the initial example patients, Visits, staff, queue, and care history.
- `HospitalSimulatorHandout/src/main/java/persistence/Validation.java` — contains shared checks for patient, staff, treatment, and database values. Its `requiredInt()` reader rejects SQL NULL instead of letting JDBC quietly convert it to zero.
- `HospitalSimulatorHandout/src/main/java/persistence/PersistenceException.java` — gives persistence failures a clear checked exception type that callers can report.
- `HospitalSimulatorHandout/src/main/java/service/OperationResult.java` — carries a success/failure flag and a message back to the UI without making the UI handle database exceptions directly.

Two storage locations are used when running from `HospitalSimulatorHandout/`:

- `data/hospital.db` — SQLite data for patients, staff, Visits, treatment records, assignments, and waiting-room entries.
- `data/sample/hospital-layout.csv` and `data/live/hospital-layout.csv` — the committed example layout and the layout written when saving.

The app's `serialization.Json` helper is adjacent but is not the durable save format. It formats JSON responses for the browser API; the actual saved state uses SQLite and CSV.

### Saving: step by step

1. The browser application changes the in-memory objects. For example, registration creates a patient in the `PatientRegistry`, assignment updates the `StaffRoster` and a `Visit`, and care updates `TreatmentHistory` and the Visit's care entries.
2. The browser's save action calls `BrowserHospitalService.save()`, which calls `PersistenceService.saveData()`.
3. `saveData()` refuses to save if there is no loaded snapshot. Otherwise, it combines the current domain objects and layout in a `HospitalSnapshot`.
4. It reads the previous live layout file so that it can restore it if the save fails.
5. `inTransaction()` opens a database connection and turns off auto-commit. In simple terms, this groups the SQL writes so they either all succeed or are rolled back together.
6. `writeAll()` calls `PatientRepository.saveAll()`, `StaffRepository.saveAll()`, `WaitingRoomRepository.saveAll()`, and `VisitRepository.saveAll()`. Before writing, `VisitRepository.validateState()` checks such things as patient references, active Visit uniqueness, queue order, staff workloads, and care-to-Visit links.
7. `LayoutRepository.save()` validates the layout, writes a temporary file in the destination folder, and atomically replaces the live CSV.
8. If all work succeeds, the SQLite transaction commits. If a database or layout operation fails, the transaction is rolled back and the previous CSV is restored. The UI receives an `OperationResult` with the outcome.

### Loading and reconstructing: step by step

1. At startup, `BrowserHospitalService` checks for the live layout. It calls `PersistenceService.loadSavedData()` if the live layout exists; otherwise it calls `loadSampleData()`.
2. The persistence service reads the selected layout through `LayoutRepository`. A missing live layout falls back to the sample layout; an empty or malformed CSV is rejected with a clear failure.
3. Inside a database transaction, `PatientRepository.loadAll()` rebuilds the patients and registry. `StaffRepository.loadAll()` rebuilds the roster. `WaitingRoomRepository.loadAll()` restores the waiting patients in triage/FIFO order.
4. `VisitRepository.loadVisits()` rebuilds each `model.Visit` and checks that its patient and assigned staff exist. It also checks saved assignment records.
5. If the database has no Visit rows, `buildLegacyVisits()` creates one Visit for each patient using legacy queue, staff workload, and treatment information. It fails instead of guessing when those legacy facts cannot be reconciled safely. The upgraded Visit and care links are then saved within the transaction.
6. `VisitRepository.loadAll()` recreates the treatment history and attaches each treatment record to its referenced Visit. `validateState()` then checks links, lane order, status, staff workload, and whether every patient has a Visit.
7. The service validates that every Visit location exists in the layout. Only after the transaction succeeds does it replace its current snapshot.
8. `BrowserHospitalService.rebuildGraph()` transfers each layout location and connection into `structures.HospitalGraph`, which the routing feature uses.

Missing patient/staff/Visit references, invalid enum values, impossible numeric values, and invalid layout connections produce a failure rather than a partially rebuilt snapshot. Patient IDs in the older `P` plus three-digit form are migrated to five digits when the database opens, including the stored patient references in related tables.

The integer fields are now read with `Validation.requiredInt()`. This matters because JDBC's `ResultSet.getInt()` returns `0` for SQL NULL unless `wasNull()` is checked. Since some real values may also be zero (for example, age or arrival hour), accepting the implicit zero would hide missing data.

### Other files related to persistence work

- `HospitalSimulatorHandout/src/main/java/Gui/BrowserHospitalService.java` is the integration bridge between UI actions, the in-memory services, persistence, and graph reconstruction.
- `HospitalSimulatorHandout/src/main/java/Gui/WebApp.java` exposes the browser actions, including save and reload, through HTTP endpoints.
- `HospitalSimulatorHandout/src/main/java/Gui/App.java` starts the shared hospital service and chooses the browser UI in a headless environment or Swing when a desktop is available.
- `HospitalSimulatorHandout/src/main/java/structures/HospitalGraph.java` is the graph object rebuilt from the stored layout.

## Part 2: Testing, Build, & Documentation Explained

### Build and run from a fresh checkout

The project uses Maven. Maven reads `HospitalSimulatorHandout/pom.xml`, downloads the declared libraries, compiles Java against the Java 17 API, runs JUnit 5 tests, and packages the application.

Required tools are JDK 17 or newer and Maven 3.9 or newer. From a terminal, move into `HospitalSimulatorHandout/` (the folder containing `pom.xml`) and run:

```bash
mvn clean compile
mvn clean test
mvn package
mvn exec:java -Dexec.mainClass=Gui.App
```

`mvn clean` removes generated build output, `compile` compiles the app, `test` runs the automated tests, and `package` creates the JAR. Use Maven to launch `Gui.App` so the SQLite JDBC driver is on the runtime classpath. `data/hospital.db`, the live layout, and Maven's `target/` output are ignored by Git; the sample layout is committed.

The Maven file pins plugin and library versions. It uses SQLite JDBC for the database, JUnit 5 for tests, and configures Java release 17. `commons-csv` is also declared, although the current layout repository parses its simple CSV format directly and does not import that library.

### How the test suite works

JUnit tests use `@Test` for individual checks. Assertions such as `assertEquals`, `assertTrue`, and `assertThrows` compare actual behavior with the expected result. Persistence tests commonly use `@TempDir`, which gives each test its own temporary directory and database so it cannot overwrite the developer's real data. The browser service test has setup and teardown methods to manage its test server.

The normal Maven run executed **122 tests with no failures or errors** after the NULL-value fix. It discovers and runs 26 test classes. The two files under `patient_intake/optional/` are intentionally not included in the default `mvn test` run; the project instructions provide a separate command for them.

Run the optional patient checks from `HospitalSimulatorHandout/` with:

```bash
mvn "-Dtest=patient_intake.optional.AdvancedPatientChecks,patient_intake.optional.AdvancedPatientRegistryChecks" test
```

During this audit, that optional command ran six tests: four passed, but both tests in `AdvancedPatientChecks` failed. They expect `Patient.setAge()` to throw `IllegalArgumentException` for an invalid age, while the current setter silently leaves the old age unchanged. This mismatch is outside the persistence fix and is flagged for the patient-module owner; the normal `mvn clean test` suite does not include those optional checks.

### What each test file checks

**Persistence and application integration**

- `src/test/java/persistence/PatientPersistenceTest.java` — patient save/load, service minutes, invalid IDs, invalid arrival hours, and rejection of NULL numeric patient values.
- `src/test/java/persistence/StaffPersistenceTest.java` — staff workload round trips and rejection of a NULL workload.
- `src/test/java/persistence/WaitingRoomPersistenceTest.java` — triage priority, FIFO order, and rejection of a NULL saved lane position.
- `src/test/java/persistence/TreatmentHistoryPersistenceTest.java` — treatment history order and undo behavior after reload.
- `src/test/java/persistence/LayoutLoadTest.java` — sample layout dimensions, invalid layout data, and preservation of the old destination when an atomic write fails.
- `src/test/java/persistence/PatientIdMigrationTest.java` — old patient ID upgrades and conflict handling where a padded ID is already in use.
- `src/test/java/service/PersistenceServiceTest.java` — whole-state round trips, empty/corrupt database behavior, rollback on database/layout failures, Visit/staff/care reconstruction, and legacy database upgrades.
- `src/test/java/service/VisitWorkflowTest.java` — prevents assigning a Visit after it is completed.
- `src/test/java/Gui/BrowserHospitalServiceTest.java` — end-to-end browser workflow, waiting-room ordering, assignments, and persistence across save/reload.

**Patient intake**

- `src/test/java/patient_intake/PatientTest.java` — patient fields, setters, and basic object behavior.
- `src/test/java/patient_intake/PatientRegistryTest.java` — adding and finding patients, registry contents, and basic data integrity.
- `src/test/java/patient_intake/StudentAdditionalTests.java` — additional registry and patient edge cases such as null additions and invalid ages.
- `src/test/java/patient_intake/optional/AdvancedPatientChecks.java` — optional age-boundary checks; not run by default, and currently fails because its expected exception behavior does not match `Patient.setAge()`.
- `src/test/java/patient_intake/optional/AdvancedPatientRegistryChecks.java` — optional resizing, updates, removal, and defensive-copy checks; not run by default.

**Waiting-room and care data structures**

- `src/test/java/medical_action_tracking/EmergencyWaitingRoomTest.java` — priority across triage lanes, FIFO within a lane, invalid patients/levels, and capacity.
- `src/test/java/medical_action_tracking/IntakeToWaitingRoomIntegrationTest.java` — confirms an intake patient can flow into the waiting room.
- `src/test/java/medical_action_tracking/LinkedQueueTest.java` — empty behavior, FIFO removal, traversal, and null rejection.
- `src/test/java/medical_action_tracking/LinkedStackTest.java` — empty behavior, LIFO operations, traversal, and null rejection.
- `src/test/java/medical_action_tracking/StudentCareTests.java` — additional queue/stack operations, traversal, and recursive count behavior.
- `src/test/java/medical_action_tracking/TreatmentRecordTest.java` — treatment record fields, including staff attribution.
- `src/test/java/medical_action_tracking/TreatmentHistoryTest.java` — newest-first history, undo, empty history, and older/newer method overloads.

**Staff assignment**

- `src/test/java/staff_assignment/StaffMemberTest.java` — staff ordering by workload and ID.
- `src/test/java/staff_assignment/StaffRosterTest.java` — qualified staff selection, workload changes, duplicate IDs, empty roster, and undoing assignments.

**Routing and browser serialization**

- `src/test/java/triage_efficiency/SearchAlgorithmTests.java` — linear, binary, and logarithmic search for found and missing patients.
- `src/test/java/triage_efficiency/StudentSearchAlgorithmTests.java` — additional search positions and missing-value behavior.
- `src/test/java/triage_efficiency/Phase1RouteTest.java` — expected shortest route and disconnected destinations.
- `src/test/java/triage_efficiency/HospitalGraphEdgeCaseTest.java` — same/unknown locations, disconnected paths, large weights, stable ties, and graph independence.
- `src/test/java/serialization/JsonTest.java` — JSON quoting and null formatting for browser responses.

### Documentation files

- `README.md` at the repository root points to the application folder and gives a short quick start.
- `HospitalSimulatorHandout/README.md` describes features, persistence behavior, and application entry points.
- `HospitalSimulatorHandout/SETUP.md` gives prerequisites, build/test/run commands, data locations, and troubleshooting.
- `HospitalSimulatorHandout/DevelopmentEnvironment.md` documents the Maven/Java setup and notes the optional checks.

## Integration Points (How My Code Talks to My Team's Code)

### Who calls persistence code?

- `Gui.App.main()` creates `BrowserHospitalService`.
- `BrowserHospitalService` constructs `PersistenceService`, chooses `loadSavedData()` or `loadSampleData()` during startup, calls `saveData()` for the browser's save action, and calls `loadSavedData()` for reload.
- `WebApp` forwards browser requests to `BrowserHospitalService`; its save and reload buttons do not write SQLite directly.

### What does persistence call or reconstruct?

- Patient data: `PatientRepository` creates `patient_intake.Patient` objects and adds them to `patient_intake.PatientRegistry`.
- Waiting room: `WaitingRoomRepository` inserts the reconstructed `Patient` objects into `medical_action_tracking.EmergencyWaitingRoom`.
- Staff: `StaffRepository` creates `staff_assignment.StaffMember` objects and adds them to `staff_assignment.StaffRoster`.
- Visits: `VisitRepository` creates `model.Visit` objects using `model.VisitStatus`, the patient registry, and saved staff IDs.
- Care history: `VisitRepository` rebuilds `medical_action_tracking.TreatmentHistory` and its `TreatmentRecord` objects, then attaches the corresponding `structures.TreatmentRecord` entries to their Visits.
- Layout and routing: `LayoutRepository` returns `LayoutData`; `BrowserHospitalService.rebuildGraph()` uses that data to populate `structures.HospitalGraph`.
- UI result: `PersistenceService` returns `service.OperationResult` messages and counts rather than returning raw SQL results to the UI.

This separation means teammates use the normal hospital model and service objects; they do not need to know SQL table names or implement file I/O themselves. The `Visit` object keeps a direct reference to the same `Patient` instance held in the reconstructed registry, so UI code sees consistent patient data.

## Professor Q&A Preparation

**Q:** Why does the project use SQLite for records and CSV for the hospital layout?  
**A:** The records have relationships such as Visit-to-patient and treatment-to-Visit, which fit database tables. The layout is a small list of rooms and weighted connections, which is easy to inspect as CSV.

**Q:** What happens if a user saves while one of the database writes fails?  
**A:** `PersistenceService.inTransaction()` rolls back the SQL changes. If the layout file had already been replaced, `saveData()` restores its previous contents.

**Q:** What happens if the saved database is missing?  
**A:** Opening SQLite creates an empty database and its tables. `loadSavedData()` reports that there are no saved patients; startup can instead use `loadSampleData()` to initialize the sample state.

**Q:** What happens if the layout CSV is empty or malformed?  
**A:** `LayoutRepository.load()` rejects a missing header, invalid columns, duplicate locations/connections, unknown rooms, and invalid weights. The service returns a failure and does not replace its current snapshot.

**Q:** How does reconstruction avoid returning objects with missing references?  
**A:** The repositories check patient, staff, Visit, and care references while loading. `VisitRepository.validateState()` also checks queue/Visit agreement and that staff workloads match active assigned Visits.

**Q:** Why did you add `Validation.requiredInt()`?  
**A:** JDBC `getInt()` maps SQL NULL to zero. Since zero can be a valid age, arrival hour, service duration, or workload, the helper checks `wasNull()` and fails clearly instead of inventing a value.

**Q:** How are older databases without Visit rows handled?  
**A:** The service builds one Visit per patient from the legacy patient, queue, and workload data, associates care where it can do so safely, and writes the upgraded Visit state. It fails if the old facts cannot be reconciled.

**Q:** How does the application rebuild the hospital routing graph after a reload?  
**A:** `BrowserHospitalService.rebuildGraph()` adds every location and connection from the loaded `LayoutData` to a new `HospitalGraph`.

**Q:** How do you know the patient and Visit use the same patient object after loading?  
**A:** `VisitRepository.loadVisits()` looks up each Visit's patient in the reconstructed `PatientRegistry` and passes that object into the `Visit` constructor.

**Q:** How did you test that data survives a restart?  
**A:** `PersistenceServiceTest` saves a snapshot, creates a separate `PersistenceService`, reloads it, and compares the reconstructed patients, Visits, queue, staff, care, and layout.

**Q:** How did you test rollback rather than just a successful save?  
**A:** The service tests force a layout write failure and a database trigger failure, then reload the saved state to confirm earlier data was preserved.

**Q:** What does `@TempDir` do in your persistence tests?  
**A:** JUnit gives the test a temporary folder. Each test can create its own SQLite database and layout files without changing the project's real `data/` files.

**Q:** How do you run the project and tests from a fresh checkout?  
**A:** Install JDK 17+ and Maven 3.9+, change into `HospitalSimulatorHandout/`, then run `mvn clean test`. Use `mvn exec:java -Dexec.mainClass=Gui.App` to launch the UI with runtime dependencies.

**Q:** What would happen if a library or build plugin version changed?  
**A:** Maven reads the versions from `pom.xml` and resolves the matching artifacts. Run `mvn clean test` after changing a dependency or plugin to catch compilation and behavior regressions.

**Q:** Can two application instances safely save at exactly the same time?  
**A:** SQLite coordinates database writes, but the database and layout file are a pair and this code has no cross-process save lock. Concurrent saves could race while backing up or restoring the layout, so the current workflow assumes one writer at a time.
