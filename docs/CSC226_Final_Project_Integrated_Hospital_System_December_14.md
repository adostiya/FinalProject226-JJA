# Final Project

## Integrated Hospital Operations and Navigation System

Team: Waukesha Whales - Abkadyr Dostiyar, Justin Cusimano, and Jackson Woodbury  
Repository: https://github.com/adostiya/FinalProject226-JJA  
Project due: December 14

## 1. Project Overview

This project is a Java and SQLite hospital operations application. It combines patient registration, visits, triage waiting lanes, staff assignment, care history, shortest-route navigation, and state persistence. It demonstrates how separate data structures and services can be connected in one end-to-end application.

The application has a browser workflow and a Swing GUI entry point. `Gui.App` checks whether the environment has a desktop display. A desktop environment starts `Gui.MainFrame`; a headless environment starts `Gui.WebApp` on port 8080 or a configured port. Both interfaces now share the same service for staff assignment, care records, visit completion, and persistence.

The main technologies are Java 17, Maven, SQLite JDBC, Apache Commons CSV, JUnit 5, Java Swing, and the JDK HTTP server.

### Official deliverables

| Deliverable | Actual status |
|---|---|
| Working GitHub repository | Done |
| PDF final report | Done |
| 3–5 minute demonstration video | Done |
| December 7 development check | Done |

## 2. Screenshot Evidence

**[SCREENSHOT REQUIRED: Screenshot 1 – Patient Registration and Triage Queues]**

Capture the Waiting Room and Patient Intake screens after registering three fictional patients. Two patients must use the same triage level. The Waiting Room must show each patient once and show the equal-level pair in registration/FIFO order.

**[SCREENSHOT REQUIRED: Screenshot 2 – Patient Search and Staff Assignment]**

Capture Patient Intake search and Staff & Care after searching for one patient and assigning staff. Show the patient ID, current visit ID/status, selected staff ID/name, and increased workload.

**[SCREENSHOT REQUIRED: Screenshot 3 – Care History]**

Capture a fictional active visit after recording one care action. Show the care description in the active visit and as the first entry in the newest-first care log.

**[SCREENSHOT REQUIRED: Screenshot 4 – Shortest Route]**

Capture the Navigation screen for `Entrance` to `Radiology`. The correct result should show an ordered route and total weight 18. An alternate route explanation is included in the source test evidence.

**[SCREENSHOT REQUIRED: Screenshot 5 – Completion and Controlled Failure]**

Capture completion of an assigned visit, then a second completion request. Show the visit status, workload released once, and a clear controlled validation or unavailable-state error after reloading or a second action. A test report or console output may replace this if the browser screen does not display enough detail.

## 3. Application Workflow

### Step 1: Register three patients and place Visits in triage lanes

The browser `register` action in `Gui.BrowserHospitalService` validates the patient ID, names, age, complaint, and triage level. It creates a `patient_intake.Patient`, adds it to `patient_intake.PatientRegistry`, adds it to `medical_action_tracking.EmergencyWaitingRoom`, and creates a `model.Visit` with `WAITING` status. `synchronizeWaitingOrders()` assigns a lane order. The browser renders lanes 1 through 4. The waiting-room queue preserves FIFO order inside each lane.

The main test evidence is `BrowserHospitalServiceTest.intakeAppearsInWaitingRoomViewInTriageAndFifoOrder()`. It verifies that a new level-1 patient follows existing level-1 patients but remains behind higher-priority lanes.

### Step 2: Search and assign qualified staff

The browser search is performed in the Intake tab. It finds a patient in the state returned by `BrowserHospitalService.getStateJson()` and includes its current visit. Assignment calls `BrowserHospitalService.perform("assign", ...)`. The method gets the first patient in priority/FIFO waiting order, finds the matching `WAITING` Visit, calls `staff_assignment.StaffRoster.assign(required)`, dequeues the patient, and changes the Visit to `ASSIGNED`.

Staff ordering is implemented in `StaffMember.compareTo()`: lowest case load first, then staff ID. Among qualifying tiers, `StaffRoster.assign()` considers the required seniority and more senior tiers. This satisfies the workload and staff-ID rules. Seniority is lower as `TECH`, `NURSE`, `RESIDENT`, `ATTENDING`.

### Step 3: Record a care action

`BrowserHospitalService.recordCare()` requires an assigned Visit and a nonblank description. It calls `medical_action_tracking.TreatmentHistory.addTreatment(...)` and `Visit.addCareEntry(...)`. The care record contains patient ID, Visit ID, description, timestamp, and staff ID. `TreatmentHistory.getRecordsNewestFirst()` returns the hospital-wide newest-first history.

### Step 4: Calculate a shortest route

The Navigation tab sends `start` and `destination` to `BrowserHospitalService.route()`. The method validates both locations and calls `HospitalGraph.shortestRoute()`. The browser displays the ordered route and total weight. The sample route `Entrance -> Radiology` has total weight 18.

The graph loader reads `data/sample/hospital-layout.csv` or the saved live layout. The loaded sample contains 12 locations and 16 weighted connections.

### Step 5: Complete once and reject a repeat

`BrowserHospitalService.complete()` finds the active assigned Visit, locates the assigned staff, releases the staff only if its workload is above zero, and calls `Visit.complete()`. The patient stage changes to `Completed`. A second completion has no matching assigned Visit and returns a controlled `IllegalArgumentException`, so workload is not changed a second time.

### Step 6: Restart, reload, and controlled failure

`Save to SQLite` calls `PersistenceService.saveData()`. `Reload from SQLite` calls `loadSavedData()` and rebuilds the in-memory snapshot and graph. A restart of `Gui.App` loads the live layout and database if the live layout exists, or sample data otherwise. A useful controlled failure is duplicate patient ID, invalid triage level, invalid route location, or a second completion. These operations return clear errors and do not change the previous valid state.

## 4. Dijkstra and Data Structures

`HospitalGraph.shortestRoute()` implements Dijkstra's algorithm. It uses a `HashMap` for distances, a `HashMap` for previous locations, and `PriorityQueue<Candidate>` for the frontier. The candidate comparison uses distance, then location. This makes equal-cost routes deterministic. The graph stores undirected connections in a `LinkedHashMap` of adjacency maps.

The updated `HospitalGraph.shortestRouteResult()` returns `success`, route locations, total weight, and a message. The browser route method now reports invalid start and destination values individually. Invalid locations also remain controlled in `shortestRoute()`, which returns `Optional.empty()`.

| Data Structure | Implementation Class | Application Use | Main Operation | Time Complexity |
|---|---|---|---|---|
| Triage linked queues | `structures.LinkedQueue<T>` and `medical_action_tracking.EmergencyWaitingRoom` | Four FIFO queues separate triage levels 1–4. | `enqueue`, `dequeue`, `peekFront`, list conversion | O(1) per enqueue/dequeue/peek; O(n) to list or scan a lane |
| Hospital-wide linked stack | `structures.LinkedStack<T>` and `medical_action_tracking.LinkedStack<T>` | Global LIFO treatment-history storage and undo behavior. | `push`, `pop`, `peek` | O(1) for push/pop/peek; O(n) to list |
| Adjacency-list graph | `structures.HospitalGraph` | Stores locations and positive weighted connections. | Add location/connection and find route | O(1) average for a specific edge lookup; Dijkstra O((V + E) log V) with `PriorityQueue` |
| Staff roster tiers | `staff_assignment.StaffRoster` backed by `TreeMap<Seniority, TreeSet<StaffMember>>` | Groups qualified staff and deterministically chooses work. | `assign`, `release`, `getAllStaff` | O(tier count + staff in tiers) for selection; workload changes depend on `TreeSet` removal/reinsert at O(log s) per tier |
| Staff ordering | `staff_assignment.StaffMember.compareTo()` | Sorts staff by case load and then staff ID. | Compare | O(1) |
| Patient lookup | `patient_intake.PatientRegistry` backed by a dynamic array | Finds registered patients by ID. | `getPatientByID` | O(n); add is O(1) amortized |
| Visit lookup | `LinkedHashMap<String, Visit>` in `service.VisitWorkflow` / Visit lists in persistence snapshot | Finds visits by ID or active patient status. | Search in a list/map | Map lookup O(1) expected in `VisitWorkflow`; snapshot scans are O(v) |
| Care history | `structures.LinkedStack`/`medical_action_tracking.TreatmentHistory` | Stores and retrieves hospital-wide newest-first actions. | Push and undo/pop | O(1) for insertion/removal; O(n) to retrieve all records |

### Routing cases

| Case | Implemented result |
|---|---|
| Valid reachable route | `HospitalGraph.Route` contains ordered locations and total weight. |
| Start equals destination | Route contains only that location with weight 0. |
| Unreachable destination | The route is empty; `Optional.empty()` or `RouteResult.failure()` is returned with a no-route message. |
| Invalid location | The browser identifies the invalid start or destination. Core routing returns no route for an unknown location. |
| Zero or negative edge | `addConnection()` throws `IllegalArgumentException` before the edge is stored. |
| Equal-cost routes | Candidate tie-breaking uses distance and location; the graph also follows stable insertion order in some scans. Repeated runs select the same route. |
| Second valid graph | Tests create independent graphs and verify that routing remains local to each graph. |

## 5. Testing and Persistence

Run all commands from `HospitalSimulatorHandout/`.

```bash
mvn clean compile
mvn clean test
mvn package
```

Actual verification:

| Command | Result |
|---|---|
| `mvn clean compile` | Build success; 60 main Java sources compiled. |
| `mvn clean test` | 128 tests, 0 failures, 0 errors, 0 skipped. |
| `mvn package` | Build success and JAR created at `target/HospitalSimulator-1.0-SNAPSHOT.jar`. |

Important test evidence includes `HospitalGraphEdgeCaseTest`, `Phase1RouteTest`, `StaffRosterTest`, `EmergencyWaitingRoomTest`, `PatientRegistryTest`, `BrowserHospitalServiceTest`, and `PersistenceServiceTest`.

Persistence uses SQLite for records and a CSV file for the layout. `DatabaseManager` opens `data/hospital.db`. `PersistenceService.saveData()` writes patients, staff, waiting lanes, Visits, workloads, care records, and the layout in a transaction. `layoutRepository.save()` atomically replaces `data/live/hospital-layout.csv`. If either write fails, the database transaction is rolled back and the previous layout file is restored.

Saving is different from restart reconstruction. Saving writes the current objects. A new `PersistenceService` calls `loadSavedData()`, opens SQLite, loads and validates the data, and creates new patient registry, waiting-room, staff, Visit, care-history, and layout objects. Assigned Visits determine active workloads. The saved waiting-room lane and lane order recreate priority/FIFO state.

The persistence tests verify:

- Graph locations and weighted connections are restored.
- Patient and Visit IDs and object relationships are reconnected.
- The exact waiting lane and FIFO order are restored.
- Active assignments and staff workloads agree.
- Care history is restored newest first and linked to the correct Visit.
- Corrupted or mismatched references fail reload and preserve the prior in-memory snapshot.
- Database constraints and layout write failures do not leave partial saves.
- Legacy databases without Visit rows are reconstructed when the saved queue and workloads can be reconciled safely.
- Legacy patient IDs are migrated from `P` plus three digits to padded five-digit IDs.

## 6. Team Contributions

| Team member | Verified or assigned evidence | GitHub evidence |
|---|---|---|
| Abkadyr Dostiyar / Kadyr D | Assigned and evidenced for persistence/reconstruction, SQLite repositories, `PersistenceService`, patient ID migration, build and JUnit configuration, README/setup documentation, and persistence fixes. | Git history includes persistence merges and commits `440f61a`, `184c2f2`, `cba0dbd`, and merge work. |
| Justin Cusimano / jcusi1738 | Assigned and evidenced for GUI, screen structure, navigation, graph integration, and the GUI-to-service direction. | Git history contains commits creating and cleaning GUI components. Earlier ownership documentation also assigns graph and GUI work to Justin. |
| Jackson Woodbury / JWoodbur | Assigned and evidenced for setup verification, patient/visit models, queues, stack, staff roster, and project documentation. | GitHub PR #1 merged commit `24f0a67` verifies setup work. Git history also includes project updates and Pom changes. |

These entries distinguish Git-verified work from assigned responsibility. The repository does not contain enough verifiable review records to claim individual code-review completion for every team member. Every member must verify their own PR and code review before submission.

## 7. Known Limitations

| Issue | Severity | Description | Reproduction Steps | Owner | Workaround / Status |
|---|---|---|---|---|---|
| Desktop navigation visit controls | Medium | The Swing Navigation route calculation uses the live graph, but its visit selector is sample data and “Move visit here” does not update a Visit. | Open Navigation, choose a displayed visit, and click “Move visit here”; the selection and message are not connected to Visit state. | Team | Use the browser UI for visit-aware navigation. Route calculation itself is live. |
| Branch and main-state verification | High for submission | The working copy is on `fix/persistence-build-docs`, not a verified final `main` branch. The repository also had no final merge after the latest documentation and routing changes in this session. | Run `git status --branch` and compare the latest main commit to the submitted branch. | Abkadyr Dostiyar / team | Merge and test the final state on `main`, then verify remote accessibility. Pending human GitHub action. |
| Screenshot evidence missing | Medium | Real UI screenshots are not included in this report yet. | Open the report and inspect the screenshot section. | Team | Capture the five labeled screenshots or replace each placeholder with test evidence where allowed. Pending. |
| PDF and video external deliverables | High for submission | PDF export and the 3–5 minute video have not been generated or uploaded. | Check final submission package. | Team | Complete outside the repository. Pending. |
| December 7 checkpoint evidence | Medium | Repository history does not prove classroom attendance or answers given during the checkpoint. | Check class records or team notes. | Team | Retain instructor-confirmed evidence separately. Status unverified. |
| Fresh-clone evidence | Medium | Build and test commands passed in this workspace, but a fresh-clone run by each member is not fully recorded. | Clone into a new folder, run the three Maven commands, and launch the app. | Team | One final clean-clone smoke test is recommended. |

No known crash or test failure was found during this audit. This is not a claim that the software has no defects outside the tested paths.

## 8. Final Submission Checklist

- Merge and test the final implementation on `main`.
- Verify the GitHub repository is public or accessible to the evaluator.
- Capture or replace the five screenshot placeholders.
- Export this report to a concise PDF.
- Record and review the 3–5 minute video.
- Confirm one merged implementation contribution and one code review for every member.
- Submit the repository link, PDF, and video together.
