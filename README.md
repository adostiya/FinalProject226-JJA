# Integrated Hospital Operations and Navigation System

This Java/Maven application manages fictional patients, triage queues, staff assignments, care history, hospital navigation, and SQLite persistence for a CSC226 team project.

The browser UI and Swing application use the same patient, Visit, staff, queue, graph, and persistence services. Both interfaces support staff assignment, care records, visit completion, and SQLite save/reload.

## Project Overview

The system demonstrates:

- Patient registration and patient/Visit lookup.
- Priority triage queues with FIFO order within each level.
- Deterministic staff assignment and workload tracking.
- Visit-linked care records and hospital-wide newest-first history.
- Dijkstra shortest-route calculation for a fictional hospital layout.
- SQLite save/reload reconstruction in a new service instance.

The application entry point is `Gui.App` in `HospitalSimulatorHandout/src/main/java/Gui/App.java`.

## Main Features

- Register fictional patients and create exactly one Visit.
- Search for a patient and display the patient's current Visit.
- Display waiting patients by triage priority and lane FIFO order.
- Assign qualified staff by lowest workload, lower qualifying seniority, and staff ID.
- Prevent duplicate patient IDs and invalid triage inputs.
- Record care against an active assigned Visit.
- Complete a Visit and release staff workload exactly once.
- Calculate valid, same-location, unreachable, invalid, and equal-cost routes.
- Save state to SQLite and reconstruct it after reload or restart.
- Start the graphical application with no preloaded patients or Visits; the staff roster starts with zero workload.

## Technology Stack

| Technology | Version or source |
|---|---|
| Java | JDK 17 target; code compiles against Java 17 API |
| Maven | Project verified with Maven 3.10.0 |
| Maven Compiler Plugin | 3.16.0 |
| Maven Surefire Plugin | 3.6.1 |
| JUnit Jupiter | 5.10.2 |
| SQLite JDBC | 3.54.1.0 |
| Apache Commons CSV | 1.14.1 |
| GUI | Swing and JDK HTTP server; no GUI library dependency |

## Requirements

Required:

- Git.
- JDK 17 or newer.
- Maven 3.9 or newer.
- A terminal on Linux, macOS, or Windows.

Optional:

- VS Code with Java support.
- Port forwarding if the browser UI runs in a hosted environment.

Check the environment:

```bash
java -version
mvn -version
git --version
```

## Project Structure

```text
FinalProject226-JJA/
├── README.md
├── .gitignore
├── docs/
│   └── CSC226_Final_Project_Integrated_Hospital_System_December_14.md
└── HospitalSimulatorHandout/
    ├── pom.xml
    ├── data/
    │   ├── hospital.db
    │   ├── sample/hospital-layout.csv
    │   └── live/hospital-layout.csv
    └── src/
        ├── main/java/
        │   ├── Gui/
        │   ├── patient_intake/
        │   ├── medical_action_tracking/
        │   ├── staff_assignment/
        │   ├── triage_efficiency/
        │   ├── persistence/
        │   ├── service/
        │   ├── serialization/
        │   ├── structures/
        │   └── model/
        └── test/java/
```

## Installation

```bash
git clone https://github.com/adostiya/FinalProject226-JJA
cd FinalProject226-JJA/HospitalSimulatorHandout
```

No separate dependency installation is needed. Maven downloads the dependencies declared in `pom.xml`.

## Build

Run Maven from `HospitalSimulatorHandout/`:

```bash
mvn clean compile
```

This removes old build output and compiles the main Java sources.

## Run the Application

```bash
mvn exec:java -Dexec.mainClass=Gui.App
```

On a desktop machine, the application starts a Swing window. In a headless environment, it starts a browser server on port 8080.

If port 8080 is busy:

```bash
mvn -Dhospital.port=8081 exec:java -Dexec.mainClass=Gui.App
```

Open `http://localhost:8080` or the configured port. In Codespaces, forward the selected port and keep it private. The browser UI is the recommended interface for the final demonstration.

Do not use the browser server on an untrusted network.

## Run Tests

```bash
mvn clean test
```

This runs the JUnit Jupiter suite through Maven Surefire.

Latest independently verified result:

- 133 tests run
- 0 failures
- 0 errors
- 0 skipped
- Build success

Build a JAR:

```bash
mvn package
```

The package command creates `target/HospitalSimulator-1.0-SNAPSHOT.jar`.

## How to Use the Application

1. Start the application. Patient intake, waiting queues, Visits, and care history are empty; the staff roster and hospital layout are ready.
2. Register fictional patients with valid `P` plus five-digit IDs and triage levels 1 through 4.
3. Search for a patient and confirm its Visit.
4. Open Staff & Care, select the minimum qualifying seniority, and assign the next patient.
5. Record a fictional care action and review the newest-first history.
6. Open Navigation, select an active Visit, and choose a route or destination.
7. Complete the assigned Visit and repeat completion to confirm the controlled error.
8. Use Save to SQLite, reload or restart, and confirm the state is restored.

The browser and Swing interfaces support the same staff and care workflow. Swing Navigation lists active Visits from the loaded hospital state, uses each Visit's current location for route planning, and updates the Visit and patient location when “Move visit here” is selected. The move is validated against the loaded hospital layout and persists with the Visit.

## Data Structures and Algorithms

- `structures.LinkedQueue<T>` implements custom linked triage queues. Each lane supports O(1) enqueue and dequeue.
- `medical_action_tracking.EmergencyWaitingRoom` provides one queue for each triage level.
- `structures.LinkedStack<T>` implements hospital care/undo stack behavior. Push and pop are O(1).
- `structures.HospitalGraph` uses an adjacency list as a `LinkedHashMap` of location maps.
- `HospitalGraph.shortestRoute()` implements Dijkstra's algorithm with `PriorityQueue<Candidate>`. It uses O((V + E) log V) time and O(V + E) storage.
- `StaffRoster` uses a `TreeMap` of seniority tiers and `TreeSet` staff groups. It selects the lowest workload and staff ID within qualifying tiers.
- `PatientRegistry` is a dynamic array. Patient lookup by ID is O(n).

## Database and Persistence

SQLite is stored at `data/hospital.db`. The sample layout is at `data/sample/hospital-layout.csv`; saved layouts are written to `data/live/hospital-layout.csv`.

Saving reconstructs the application state across these records:

- Patients and Visit IDs.
- Visit status and lane order.
- Assigned staff and Visit location.
- Staff workloads.
- Waiting-room membership.
- Care entries and Visit relationships.
- Hospital layout and weighted connections.

Active assignments determine workloads after a reload. Staff workloads must match the number of assigned active Visits. Completing a Visit lowers workload only once.

To reset the application to a clean start:

1. Stop the application.
2. Back up `data/hospital.db`.
3. Remove `data/hospital.db`.
4. Keep `data/live/hospital-layout.csv` to preserve the saved hospital layout.
5. Restart the application. It creates an empty patient/Visit state with five staff members at zero workload.

The test suite uses `SampleDataLoader` for its fictional sample fixtures and temporary directories; it does not normally modify the live database.

## Development Environment

Run every Maven command from `HospitalSimulatorHandout/`, the directory containing `pom.xml`.

In VS Code:

1. Install the Java Extension Pack.
2. Open `HospitalSimulatorHandout/` as the Maven project.
3. Set `JAVA_HOME` to JDK 17 or newer if Maven uses the wrong Java runtime.
4. Use the terminal for Maven build and test commands.
5. Launch through Maven so SQLite JDBC is available at runtime.

Common problems:

- `release version 17 not supported`: update `JAVA_HOME`.
- Missing layout: run Maven from `HospitalSimulatorHandout/`.
- `No suitable driver`: run `mvn clean compile` so Maven resolves SQLite JDBC.
- Database locked: close another application using the database.
- Port already used: change `hospital.port` and forward the new port.

## Known Limitations

- The Swing Navigation screen's visit selector and move action are still prototypes. Route calculation itself uses the live hospital graph.
- Screenshot placeholders remain in the final project report until real screenshots are captured.
- The repository branch and accessible `main` branch must be checked before submission.
- The PDF and demonstration video remain external deliverables.
- No known test failure was found in the current 133-test suite. This does not prove that every possible environment or action is defect-free.

## Team Members and Contributions

| Member | Responsibility and evidence |
|---|---|
| Abkadyr Dostiyar / Kadyr D | Persistence and reconstruction, SQLite repositories, patient migration, Maven testing/build documentation, and merge/release work. |
| Justin Cusimano / jcusi1738 | GUI structure, browser/desktop entry integration, navigation, and GUI workflow commits. |
| Jackson Woodbury / JWoodbur | Project setup verification, models and patient/Visit work, structures/queue/staff areas, Pom and graph/layout work. |

GitHub merge and review evidence should be checked before final submission because the repository does not provide complete review evidence for every member.

## Project Status

Verified now:

- Maven compile succeeds.
- Maven test suite has 133 passing tests and no failures or skipped tests.
- Maven package succeeds.
- Browser application responds through the `/api/state` endpoint.
- SQLite and layout persistence are implemented.
- Routing and routing edge cases are implemented.

Pending human or external work:

- Merge and verify the final implementation on accessible `main`.
- Capture PDF screenshots.
- Export the final PDF.
- Record the 3–5 minute video.
- Verify team PR reviews and merged contributions.
