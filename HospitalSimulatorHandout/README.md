# Waukesha Whales: Hospital Emergency Tracker (CSC226)

A Java/Maven project that tracks patient intake, the emergency waiting room, staff assignment, treatment history and the hospital layout.

## Feature status

| Feature | Status | Notes |
|---|---|---|
| Persistence (SQLite) | Working | `data/hospital.db`; patients, Visits, staff, Visit-linked care history, assignments, workloads and waiting queue |
| Layout load (CSV) | Working | `data/sample/hospital-layout.csv`; 12 locations, 16 connections |
| Hospital graph / routing | Working | Weighted `HospitalGraph` loads the sample layout; route tests cover the predicted and disconnected cases |
| GUI | Prototype working | Browser UI is service-connected; desktop intake, waiting-room display and navigation use the same live state. Staff & Care and History desktop screens remain prototypes. |

## Quick start

Run these commands from `HospitalSimulatorHandout/`:

```bash
mvn clean compile
mvn clean test
java -cp target/classes model.Main
mvn exec:java -Dexec.mainClass=Gui.App
```

See [SETUP.md](SETUP.md) for prerequisites, data locations and troubleshooting.

## Layout

- `patient_intake`, `medical_action_tracking`, `staff_assignment`, `triage_efficiency`: core classes
- `persistence`: SQLite repositories and CSV layout loader
- `service`: `PersistenceService`, the entry point for application/UI persistence

`model.Main` is the console demo. It reads `src/main/java/model/patients.csv` relative to the project directory and prints the patient registry. Launch `Gui.App` with Maven so runtime dependencies, including the SQLite JDBC driver, are available. With a desktop display it opens the Swing UI; in headless environments such as Codespaces it starts the connected browser UI on port 8080. Forward that port in VS Code and open it in a browser. Intake, waiting-room state and route searches use the shared hospital service. Browser actions update services in memory; use **Save to SQLite** to persist changes and **Reload from SQLite** to restore the saved state. Keep the forwarded port private.

Visits persist their IDs, patient references, complaint and arrival time, triage level, `WAITING` / `ASSIGNED` / `COMPLETED` status, lane order, assigned staff, location, and care entries. Treatment records retain their Visit ID as well as their patient and staff references. Active assignments are represented by assigned Visits; on save and reload, each staff member's workload is checked against the number of their active Visits. Completing a Visit releases its workload once, while retaining the assigned staff on the completed Visit.

Saving and reloading reconstructs the patient registry, Visit history, treatment history, waiting queues, assignments, staff workloads, and hospital graph in a new service instance. Missing or inconsistent Visit, patient, staff, queue, and care references fail the operation rather than being silently dropped; failed reloads leave the in-memory snapshot unchanged.

When an older database has no saved Visits, startup reconstructs one Visit per patient and associates legacy care records when saved queue and staff-workload data are consistent. If the legacy state cannot be reconciled safely, loading fails without changing saved data; back up the database before continuing. To start with fresh sample data, close the application, back up as needed, and remove both `data/hospital.db` and `data/live/hospital-layout.csv`.

An application or UI can initialize the sample data and display the result like this:

```java
PersistenceService persistence = new PersistenceService();
OperationResult startup = persistence.loadSampleData();
statusLabel.setText(startup.getMessage());
statusLabel.setForeground(startup.isSuccess() ? new Color(0, 100, 0) : new Color(139, 0, 0));
```

The UI snippet uses `java.awt.Color` and the `service.PersistenceService` and `service.OperationResult` classes.
