# Waukesha Whales: Hospital Emergency Tracker (CSC226)

A Java/Maven project that tracks patient intake, the emergency waiting room, staff assignment, treatment history and the hospital layout.

## Feature status

| Feature | Status | Notes |
|---|---|---|
| Persistence (SQLite) | Working | `data/hospital.db`; patients, staff, treatment history and waiting room |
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

An application or UI can initialize the sample data and display the result like this:

```java
PersistenceService persistence = new PersistenceService();
OperationResult startup = persistence.loadSampleData();
statusLabel.setText(startup.getMessage());
statusLabel.setForeground(startup.isSuccess() ? new Color(0, 100, 0) : new Color(139, 0, 0));
```

The UI snippet uses `java.awt.Color` and the `service.PersistenceService` and `service.OperationResult` classes.
