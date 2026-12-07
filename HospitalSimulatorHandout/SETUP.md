# Setup

## Prerequisites

- JDK 17 or newer (`java -version`); Maven compiles against the Java 17 API.
- Maven 3.9 or newer (`mvn -version`)
- Git

## Build and test

Run every command from `HospitalSimulatorHandout/`, the directory containing `pom.xml`:

```bash
mvn clean compile
mvn clean test
mvn package
```

`mvn clean test` runs the full JUnit suite. Run `mvn package` to also create the application JAR.

## Run the GUI

Start the application with Maven so the SQLite JDBC driver is included at runtime:

```bash
mvn exec:java -Dexec.mainClass=Gui.App
```

On a desktop machine, the Swing window opens. In a headless environment such as Codespaces, the browser UI starts on port 8080. Forward port 8080 in VS Code's **Ports** panel, open it in your browser, and keep the forwarded port private. The GUI loads the existing database or initializes it with sample data, and **Save to SQLite** / **Reload from SQLite** persist and restore changes in `data/hospital.db`. This includes Visit IDs and patient links, Visit status and triage lane order, assigned staff and location, care entries linked to their Visit, the waiting queue, and staff workloads. Assignments are restored from assigned Visits, and each staff workload must match their count of active Visits. Completing a Visit releases its workload exactly once.

If port 8080 is already in use, select another port with `mvn -Dhospital.port=8081 exec:java -Dexec.mainClass=Gui.App`, then forward that port instead.

## Where the data lives

- `data/hospital.db` is the SQLite database. It is created automatically and is ignored by Git.
- `data/sample/hospital-layout.csv` contains the committed sample hospital layout.
- `data/live/hospital-layout.csv` is written when saving and is ignored by Git.
- SQLite stores Visits in `visits`; each `treatment_records` row carries its `visit_id`. Patient and staff references are checked during reconstruction; a missing or mismatched reference fails the reload instead of dropping the record.
- Patient, Visit, staff, treatment-history and waiting-room sample data are created by `persistence.SampleDataLoader`.
- Existing database patient IDs in the old `P` plus three-digit format are migrated to five digits on open. If a padded ID is already used by another patient, the legacy patient and all of its references receive the next unused five-digit ID.

The sample rows are inserted into SQLite the first time `PersistenceService.loadSampleData()` runs when the patients table is empty. The sample includes waiting and assigned Visits, and its staff workloads match the active assignments. Saving writes SQLite changes in one transaction and atomically replaces `data/live/hospital-layout.csv`; if either write fails, the database transaction is rolled back and the previous layout file is restored. A new service instance reloads the file and database and rebuilds the graph (12 locations, 16 connections). When an older database has no saved Visits, loading reconstructs one Visit per patient and associates legacy care records when saved queue and staff-workload data are consistent. Inconsistent data fails without changing the in-memory snapshot or committed database rather than silently dropping records or guessing relationships. Back up valuable legacy data before reopening it. To start over with sample data, close the application and remove both `data/hospital.db` and `data/live/hospital-layout.csv`. Persistence tests use temporary databases and do not touch the live database.

## Troubleshooting

1. **`release version 17 not supported` or `invalid target release`**: Maven is using an older JDK. Set `JAVA_HOME` to a JDK 17 install and retry.
2. **Tests cannot find `data/sample/hospital-layout.csv`**: run Maven from `HospitalSimulatorHandout/`.
3. **`No suitable driver` or `ClassNotFoundException: org.sqlite.JDBC`**: reload the Maven project and run `mvn clean compile` to resolve `sqlite-jdbc`. Do not add the jar manually.
4. **`database is locked`**: close other applications using `data/hospital.db`, then retry.
5. **Dependencies will not download**: check the network or proxy, then run `mvn -U clean test`.
