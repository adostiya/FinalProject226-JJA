# Waukesha Whales: Hospital Emergency Tracker (CSC226)

A Java/Maven project that tracks patient intake, the emergency waiting room, staff assignment, treatment history and the hospital layout.

## Feature status

| Feature | Status | Notes |
|---|---|---|
| Persistence (SQLite) | Working | `data/hospital.db`; patients, staff, treatment history and waiting room |
| Layout load (CSV) | Working | `data/sample/hospital-layout.csv`; 12 locations, 16 connections |
| Hospital graph / routing | Not included | Implemented separately as part of the routing milestone |
| GUI | Not included | Persistence operations are exposed through `service.PersistenceService` |

## Quick start

Run these commands from `HospitalSimulatorHandout/`:

```bash
mvn clean compile
mvn clean test
```

See [SETUP.md](SETUP.md) for prerequisites, data locations and troubleshooting.

## Layout

- `patient_intake`, `medical_action_tracking`, `staff_assignment`, `triage_efficiency`: core classes
- `persistence`: SQLite repositories and CSV layout loader
- `service`: `PersistenceService`, the entry point for application/UI persistence

`patient_intake.Main` continues to read its original 9-column `patients.csv`; the new SQLite layer is independent of that program.

An application or UI can initialize the sample data and display the result like this:

```java
PersistenceService persistence = new PersistenceService();
OperationResult startup = persistence.loadSampleData();
statusLabel.setText(startup.getMessage());
statusLabel.setForeground(startup.isSuccess() ? new Color(0, 100, 0) : new Color(139, 0, 0));
```

The UI snippet uses `java.awt.Color` and the `service.PersistenceService` and `service.OperationResult` classes.
