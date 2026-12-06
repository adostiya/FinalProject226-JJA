# Integrated Hospital System: Current Audit

**Updated:** December 6, 2026  
**Requirements:** [Final project specification](./CSC226_Final_Project_Integrated_Hospital_System_December_14.md)

## Summary

The supported browser workflow uses `Gui.App` → `WebApp` → `BrowserHospitalService` → `HospitalSnapshot` and `PersistenceService`. SQLite stores patients, staff, Visits, waiting-room order, assignments, and Visit-linked treatment records. The weighted `HospitalGraph` is rebuilt from the saved hospital-layout CSV. A full persistence reload creates a new service instance and validates relationships and workload consistency.

The project builds against the Java 17 API and requires JDK 17+ and Maven 3.9+. On December 6, `mvn clean test` passed **119 tests: 119 passed, 0 failed, 0 skipped**. This verifies compilation on the available JDK 25 with `--release 17`; a JDK 17 runtime and live GUI launch were not tested.

## Implemented and tested

- Four priority/FIFO waiting lanes, linked history, patient/staff repositories, and legacy patient-ID migration.
- Visit creation, assignment, completion, patient/staff relationships, Visit-linked care history, and persisted workload reconstruction.
- SQLite persistence in a transaction. The layout CSV is written to a same-directory temporary file, forced to disk, and atomically replaced while the database transaction is open. If a database write or layout replacement fails, the transaction rolls back and the prior layout file is restored.
- Failed or invalid reloads do not replace the current in-memory snapshot. Legacy databases without Visits are migrated only when patient, queue, workload, and care relationships can be reconciled.
- A single `serialization.Json` helper escapes strings used by both the browser API and service state JSON.
- Arrival hours are validated in the inclusive range 0–23. Waiting-lane capacity must be positive.
- Dijkstra uses `long` distances to avoid `int` overflow and a lexical location tie-break for repeatable equal-cost routes.
- Regression tests cover state round-trip, empty storage, corrupt records, database rollback, failed layout writes, route edge cases, JSON escaping, and capacity/hour boundaries.

## Known scope and limitations

- Swing `StaffCarePanel`, `HistoryPersistencePanel`, and parts of `SearchPanel`/`NavigationPanel` still contain hard-coded demonstration data or success messages. They are prototypes and are not the supported end-to-end workflow. The browser UI remains the service-backed demonstration path.
- The browser server binds to all interfaces and has no authentication. It is for a private local academic demonstration only; do not expose its port to an untrusted network. Network hardening is outside this persistence/build task.
- Database and filesystem updates cannot be made truly atomic by a single transaction manager. The implementation stages and atomically replaces the layout inside the SQLite transaction, then restores the previous file if commit fails. If the filesystem also prevents restoration after a failed commit, the save reports that recovery failure explicitly; retain backups for important data.
- The application has not been smoke-tested in a real browser or desktop session, and no fresh-clone run was performed.

## Build and verification

From `HospitalSimulatorHandout/`:

```bash
mvn clean compile
mvn clean test
mvn package
mvn exec:java -Dexec.mainClass=Gui.App
```

See the project [README](../HospitalSimulatorHandout/README.md), [setup guide](../HospitalSimulatorHandout/SETUP.md), and [development environment guide](../HospitalSimulatorHandout/DevelopmentEnvironment.md) for runtime and data-location details.
