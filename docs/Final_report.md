# Final Project Report: Integrated Hospital Operations and Navigation System

## 0. Overview

Waukesha Whales team - Abkadyr Dostiyar, Justin Cusimano, and Jackson Woodbury 

Built a Java hospital operations application for fictional patient intake, triage, staff assignment, care history, shortest-route navigation, and SQLite persistence. It uses Java 17, Maven, SQLite JDBC, Apache Commons CSV, JUnit 5, Swing, and the JDK HTTP server. 

The GitHub repository is [adostiya/FinalProject226-JJA](https://github.com/adostiya/FinalProject226-JJA).

## 1. What You Are Submitting

### PDF report contents

| # | Report Item | What It Contains |
|---:|---|---|
| 1 | Project Overview and Repository | Project purpose, main features, team, and GitHub link. |
| 2 | Application Functionality | Required hospital workflow and its implementation. |
| 3 | Dijkstra and Data Structures | Routing algorithm, required structures, application use, and complexity. |
| 4 | Testing and Persistence | Test coverage, verified results, SQLite, and state reconstruction. |
| 5 | Team Contributions | Individual responsibilities, implementation evidence, and code reviews. |
| 6 | Screenshots and Final Status | Visual evidence, known limitations, and submission readiness. |

## 2. What the Application Must Do

| Step | Required action and implementation | Verification | Screenshot evidence |
|---:|---|---|---|
| 1 | Register three fictional patients, create one `WAITING` Visit per patient, and place each in one of four triage lanes. `EmergencyWaitingRoom` serves lanes 1–4 by priority and preserves FIFO within a lane. | `EmergencyWaitingRoomTest.servesHighestUrgencyLaneFirstAndPreservesFifoWithinLane`; `BrowserHospitalServiceTest.intakeAppearsInWaitingRoomViewInTriageAndFifoOrder`. | Screenshot 1 |
| 2 | Search by patient ID and display the patient and current Visit. Assign the next qualified staff member by lowest workload, then lower qualifying seniority, then staff ID. | `StaffRosterTest.assignPicksLeastLoadedQualified`; `StaffMemberTest.equalLoadBrokenByStaffId`; `BrowserHospitalServiceTest.staffAndHistorySummariesReflectWorkflowAndSqliteReload`. The test verifies assignment workload increases by one. | Screenshot 2 |
| 3 | Record one fictional care action on an assigned Visit. The entry includes patient, Visit, staff, description, and timestamp and appears first in global newest-first history. Recording care must not remove patients from the waiting queues. | `BrowserHospitalServiceTest.staffAndHistorySummariesReflectWorkflowAndSqliteReload`; `TreatmentHistoryTest.displayReturnsWholeLogNewestFirstWithoutChangingStack`; `BrowserHospitalServiceTest.recordingCareDoesNotRemovePatientsFromWaitingQueues`. | Screenshot 3 |
| 4 | Select a start and destination with alternate paths. Show the ordered minimum route and total weight. | `Phase1RouteTest.predictedShortestRouteMatchesPhase1` checks the sample route and weight. | Screenshot 4 |
| 5 | Complete an assigned Visit, release its staff workload once, and try completion again. The second request is rejected without another workload change. | `BrowserHospitalServiceTest.workflowAndAssignmentsSurviveSavingAndReloadingFromSqlite`; `StaffRosterTest.releaseNeverDropsBelowZero`. The workflow test retries completion and confirms the workload remains zero. | Screenshot 5 |
| 6 | Save, reload or restart, and demonstrate a controlled failure without losing valid state. | `PersistenceServiceTest.visitsAssignmentsWorkloadsAndHistoryReconstructAcrossServiceInstances`; `BrowserHospitalServiceTest.routingNamesTheInvalidLocation`; `PersistenceServiceTest.corruptedPatientDataFailsReloadWithoutReplacingCurrentSnapshot`. | Screenshot 6 |

**[SCREENSHOT REQUIRED: Screenshot 1 – Patient Registration and Triage Queues]**

Capture the Waiting Room after three fictional patients are registered. Show all three exactly once, their triage lanes, and two patients at the same triage level in FIFO order. The lane order must also show that a more urgent lane is served before a less urgent lane.

**[SCREENSHOT REQUIRED: Screenshot 2 – Patient Search and Staff Assignment]**

Show a patient search result with patient ID and current Visit ID/status, then the Staff & Care roster after assignment. For a clean application start, register `P00009`, search it, and assign it at minimum seniority `NURSE`: Visit `V00001` should be assigned to staff `00002` (Nina Park), and her workload should change from 0 to 1.

**[SCREENSHOT REQUIRED: Screenshot 3 – Care Action and Recent History]**

Show the active Visit, its patient and assigned staff, the fictional care description, and that same entry at the top of the newest-first hospital care history. Keep the Waiting Room visible or capture it before and after the care action to show its queues remain populated.

**[SCREENSHOT REQUIRED: Screenshot 4 – Shortest Hospital Route]**

Capture the route from `Entrance` to `Radiology`. Show the ordered path `Entrance → Waiting Room → Triage → Elevator Lobby → Radiology` and total weight `18`.

**[SCREENSHOT REQUIRED: Screenshot 5 – Visit Completion and Repeated Completion]**

Show the Visit as completed and the assigned staff workload released once. Then show the controlled error from a repeated completion request and confirm that the workload did not decrease again. If the interface no longer offers the completed Visit, use the test output or a repeated API request as supporting evidence.

**[SCREENSHOT REQUIRED: Screenshot 6 – Reloaded State and Controlled Failure]**

After saving and reloading, show the restored Visit status, assignment/workload or care history. Demonstrate a named invalid route location (for example, `Unknown Wing`) and show the error while the prior valid state remains visible. Do not use real patient information.

## 3. Dijkstra and Data-Structure Requirements

### Dijkstra implementation

`structures.HospitalGraph` stores locations and weighted neighbors in an adjacency list backed by `LinkedHashMap`. Its `shortestRoute()` method implements Dijkstra’s algorithm using Java’s `PriorityQueue`, ordered by distance and then location name for deterministic ties. It starts the source at distance zero, repeatedly takes the nearest candidate, skips outdated candidates, and relaxes each neighbor when it finds a shorter path. It records each location’s predecessor, then reconstructs the route from the destination back to the source and reverses it. The route’s total weight is the destination’s shortest distance.

The GUI sends route requests through `BrowserHospitalService`; the service validates the locations and calls `shortestRoute()`. The GUI does not calculate routes or traverse the graph. `shortestRouteResult()` is also available to return a structured success/failure result, but the GUI route flow does not use it.

### Routing cases

| Routing Case | Expected Result | Implementation / Test Evidence |
|---|---|---|
| Valid reachable route | Minimum-weight ordered route and total weight. | `Phase1RouteTest.predictedShortestRouteMatchesPhase1`: `Entrance → Waiting Room → Triage → Elevator Lobby → Radiology`, weight 18. |
| Start equals destination | One location with weight 0. | `HospitalGraphEdgeCaseTest.returnsSameLocationAndHasNoRouteForUnknownOrDisconnectedLocations`. |
| Unreachable destination | Clear no-route result, not a partial route. | `Phase1RouteTest.disconnectedStorageAnnexHasNoRoute`; structured no-route result in `HospitalGraphEdgeCaseTest.shortestRouteResultReturnsStructuredSuccessAndFailures`. |
| Invalid location | Controlled error naming the invalid input. | `BrowserHospitalServiceTest.routingNamesTheInvalidLocation`; `shortestRouteResultReturnsStructuredSuccessAndFailures`. |
| Zero or negative weight | Reject the connection before routing. | `HospitalGraph.addConnection()` rejects non-positive weights; `HospitalGraphEdgeCaseTest.equalCostPathsUseStableLexicographicTieBreakAndRejectInvalidWeights`. |
| Equal-cost routes | Any minimum route is acceptable if repeated runs are deterministic. | `HospitalGraphEdgeCaseTest.equalCostPathsUseStableLexicographicTieBreakAndRejectInvalidWeights` checks the same minimum route five times. |
| Second valid graph | Route correctly using a separate graph. | `HospitalGraphEdgeCaseTest.routesIndependentlyOnSecondGraph`. |

### Data structures

| Required Structure | Implementation Class | Application Use | Main Operation | Time Complexity |
|---|---|---|---|---|
| Custom linked queues | `medical_action_tracking.LinkedQueue<T>`, `structures.LinkedQueue<T>`, `medical_action_tracking.EmergencyWaitingRoom` | Four FIFO lanes; the waiting room checks the highest-priority non-empty lane first. | Enqueue/dequeue/peek; list waiting patients. | Enqueue, dequeue, and peek O(1); selecting a lane O(1) because there are four; listing n patients O(n). |
| Hospital-wide linked stack | `medical_action_tracking.LinkedStack<T>`, `structures.LinkedStack<T>`, `medical_action_tracking.TreatmentHistory` | Stores care actions newest-first and supports undo of the newest action. | Push/pop/peek; list history. | Push/pop/peek O(1); listing n entries O(n). |
| Adjacency-list graph | `structures.HospitalGraph` | Stores locations and weighted connections for navigation. | Add a connection; find shortest route. | Average O(1) map insertion/lookup per edge; Dijkstra O((V + E) log V) with a priority queue. |
| Routing frontier | `java.util.PriorityQueue` in `HospitalGraph` | Chooses the next location with the smallest known distance. | Add/remove candidate. | O(log V) per operation for the frontier in this graph. |
| Staff roster strategy | `staff_assignment.StaffRoster`, `TreeMap<Seniority, TreeSet<StaffMember>>`, `StaffMember.compareTo()` | Considers qualified seniority tiers and orders staff by workload, then staff ID. Equal-workload ties across tiers retain the lower qualifying seniority. | Assign/release staff. | At most four tiers; O(T log S) for tier selection and O(log S) to remove/reinsert a staff member, where T ≤ 4 and S is roster size. |
| Patient lookup strategy | `patient_intake.PatientRegistry` (dynamic array); browser search uses `Array.find`. | Finds patients by ID for intake and current-Visit display. | Find/add patient. | Lookup O(n); append O(1) amortized, where n is registered patients. |

### Business-rule boundary

Swing panels and the browser UI call `BrowserHospitalService`. Queue selection is in `EmergencyWaitingRoom`, staff selection is in `StaffRoster`, routing is in `HospitalGraph`, and persistence is in `PersistenceService`. The GUI does not traverse queue nodes or graph adjacency maps and does not recalculate staff selection. `BrowserHospitalServiceTest.swingStaffCarePanelRunsLiveWorkflowActions`, `swingHistoryPanelUsesLiveUndoSaveAndReloadActions`, and `swingNavigationUsesLiveVisitsAndMovesTheSelectedVisit` verify that Swing actions use current service state. Navigation now moves an active Visit only to a location in the loaded layout; movement is saved with the Visit.

## 4. Required Tests and Persistence

### Required test coverage

| Requirement | How It Is Tested | Test Class / Evidence | Result |
|---|---|---|---|
| Known minimum routing path | Compare route sequence and total weight. | `Phase1RouteTest.predictedShortestRouteMatchesPhase1`. | Pass: expected sample route, weight 18. |
| Start equals destination | Assert one-location route and zero weight. | `HospitalGraphEdgeCaseTest.returnsSameLocationAndHasNoRouteForUnknownOrDisconnectedLocations`. | Pass. |
| Unreachable destination | Assert no partial route is returned. | `Phase1RouteTest.disconnectedStorageAnnexHasNoRoute`; `HospitalGraphEdgeCaseTest.returnsSameLocationAndHasNoRouteForUnknownOrDisconnectedLocations`. | Pass. |
| Invalid location | Assert controlled failure and input name. | `BrowserHospitalServiceTest.routingNamesTheInvalidLocation`; `HospitalGraphEdgeCaseTest.shortestRouteResultReturnsStructuredSuccessAndFailures`. | Pass. |
| Invalid edge weight | Try zero and negative weights. | `HospitalGraphEdgeCaseTest.equalCostPathsUseStableLexicographicTieBreakAndRejectInvalidWeights`. | Pass. |
| Second valid graph | Route a graph independent of the sample graph. | `HospitalGraphEdgeCaseTest.routesIndependentlyOnSecondGraph`. | Pass. |
| Triage priority and FIFO | Enqueue patients across lanes and within a lane. | `EmergencyWaitingRoomTest.servesHighestUrgencyLaneFirstAndPreservesFifoWithinLane`; `BrowserHospitalServiceTest.intakeAppearsInWaitingRoomViewInTriageAndFifoOrder`. | Pass. |
| Care does not clear waiting queues | Record care while patients remain queued and compare the queue before and after. | `BrowserHospitalServiceTest.recordingCareDoesNotRemovePatientsFromWaitingQueues`. | Pass. |
| Duplicate patient rejection | Register the ID once, try it again, and compare the complete valid state before/after rejection. | `BrowserHospitalServiceTest.registrationRejectsDuplicatePatientIdsWithoutChangingState`. | Pass. |
| Swing Navigation Visit controls | Populate from current assigned Visits, use the Visit's actual location, and move it to a valid location. | `BrowserHospitalServiceTest.swingNavigationUsesLiveVisitsAndMovesTheSelectedVisit`; `BrowserHospitalServiceTest.activeVisitCanMoveToValidLocationAndMovementPersists`. | Pass. |
| Clean application startup | Start with no seeded patients, Visits, waiting patients, or care records; verify staff workload is zero and state remains empty after reload. | `BrowserHospitalServiceTest.applicationStartupStartsWithoutPatientsOrAssignedVisits`. | Pass. |
| Staff selection and tie-breakers | Check qualified staff, workload, seniority, and ID order. | `StaffRosterTest.assignPicksLeastLoadedQualified`; `StaffMemberTest.equalLoadBrokenByStaffId`. | Pass. |
| Unavailable staff | Assign when no qualified staff exists. | `StaffRosterTest.assignWithNoQualifiedStaffThrows`; `StaffRosterTest.assignWithEmptyRosterThrows`. | Pass. |
| Exactly-once workload release | Complete, repeat completion, and verify workload remains zero. | `BrowserHospitalServiceTest.workflowAndAssignmentsSurviveSavingAndReloadingFromSqlite`; `StaffRosterTest.releaseNeverDropsBelowZero`. | Pass. |

### Persistence and reconstruction

Persistence means rebuilding the state in a **new service instance**, not merely writing files. `service.PersistenceService` coordinates `persistence.DatabaseManager`, `PatientRepository`, `StaffRepository`, `WaitingRoomRepository`, `VisitRepository`, and `LayoutRepository`. The graphical application creates an empty patient/Visit snapshot with five zero-workload staff when the database has no records; `SampleDataLoader` remains available for fictional test fixtures. SQLite stores patient, staff, Visit, queue, assignment, and care data; `data/live/hospital-layout.csv` stores the saved layout.

| State | What Must Be Restored | How It Is Verified |
|---|---|---|
| Graph/layout | Same locations and weighted connections. | `PersistenceServiceTest.visitsAssignmentsWorkloadsAndHistoryReconstructAcrossServiceInstances`; `LayoutLoadTest.sampleLayoutHasTwelveLocationsAndSixteenConnections`. |
| Patients and Visits | Patient IDs, Visit IDs, Visit statuses, and correct object relationships. | `PersistenceServiceTest.fullStateRoundTripsAndEmptyDatabaseIsReportedWithoutChangingSnapshot`; `visitsAssignmentsWorkloadsAndHistoryReconstructAcrossServiceInstances`. |
| Waiting queues | Exact triage lane and FIFO order. | `WaitingRoomPersistenceTest.triagePriorityAndFifoOrderSurviveReload`; full-state reconstruction test. |
| Assignments/workloads | Active staff assignments and workloads matching active Visits. | `PersistenceServiceTest.visitsAssignmentsWorkloadsAndHistoryReconstructAcrossServiceInstances`. |
| Care history | Visit/patient/staff relationships and global newest-first order. | `TreatmentHistoryPersistenceTest.undoReturnsNewestRecordAfterReload`; full-state reconstruction test. |

Additional verified persistence behavior:

- Legacy patient IDs are migrated with all stored references by `PatientIdMigrationTest.migratesLegacyPatientIdsAndEveryStoredReference`.
- `PersistenceServiceTest.migratesLegacyDatabaseWithoutVisitsAndAssociatesExistingCare` verifies safe reconstruction of legacy Visits.
- Failed or corrupted reloads preserve the prior in-memory snapshot: `PersistenceServiceTest.corruptedPatientDataFailsReloadWithoutReplacingCurrentSnapshot`.
- SQLite writes use a transaction. Layout writes use atomic replacement; tests verify rollback on database or layout failure with `failedLayoutWriteRollsBackDatabaseAndPreservesPreviousState` and `databaseConstraintFailureRollsBackAllEarlierRepositoryWrites`.
- Missing or inconsistent Visit, patient, staff, waiting-queue, or care references cause reload to fail rather than being silently dropped.

### Build and test results

The Maven project is in `HospitalSimulatorHandout/`. From the repository root, run the documented test command:

```bash
cd HospitalSimulatorHandout && mvn clean test
```

The command was run from the repository root on December 13, 2026: **133 tests passed, 0 failed, 0 errors, 0 skipped**.

Build and package commands, launched from the repository root:

```bash
(cd HospitalSimulatorHandout && mvn clean compile)
(cd HospitalSimulatorHandout && mvn package)
```

Both completed successfully in the current project checkout. The package command created `HospitalSimulatorHandout/target/HospitalSimulator-1.0-SNAPSHOT.jar`. The application launch command, run from `HospitalSimulatorHandout/`, is:

```bash
mvn exec:java -Dexec.mainClass=Gui.App
```

On a desktop it starts Swing; in a headless environment it starts the browser UI on port 8080. The browser port should remain private.

## 5. Evidence and Final Check

### Demonstration video plan

The planned video is **4 minutes 30 seconds** total.

| # | What the Video Shows | Actions | Visible Result | Requirement | Approx. Time |
|---:|---|---|---|---|---:|
| 1 | Application startup and overview. | From the repository root, run `cd HospitalSimulatorHandout && mvn exec:java -Dexec.mainClass=Gui.App`; open the application and identify Waiting Room, Patient Intake, Staff & Care, Navigation, and History. | Connected application and layout summary: 12 locations and 16 connections. | Launch and project overview. | 0:30 |
| 2 | Registration, triage, search, and assignment. | From the empty start, register fictional `P00009` and `P00010` at triage 2 and `P00011` at triage 3. Show queues, search `P00009`, then assign next with minimum seniority `NURSE`. | Patients appear once; `P00009` remains before `P00010` in their lane. Search shows Visit `V00001`. Assignment selects `00002` Nina Park; workload changes from 0 to 1. | Intake, triage priority/FIFO, lookup, deterministic assignment. | 1:20 |
| 3 | Care action and recent history. | Select the active `P00009` Visit and record fictional care, for example “Initial assessment.” | Visit-linked entry shows `P00009`, `V00001`, staff `00002`, and appears first in newest-first history. | Care record and global history. | 0:40 |
| 4 | Shortest route. | Select `Entrance` and `Radiology`; calculate the route. | `Entrance → Waiting Room → Triage → Elevator Lobby → Radiology`, total weight 18. | Dijkstra and weighted route display. | 0:45 |
| 5 | Completion, repeated completion, reload, and controlled failure. | Complete `P00009`; repeat the same request with `curl -i -X POST --data-urlencode "patient=P00009" http://localhost:8080/api/complete`. Save to SQLite, reload, then request an invalid route using `curl -i -X POST --data-urlencode "start=Unknown Wing" --data-urlencode "destination=Radiology" http://localhost:8080/api/route`. | First completion releases workload once; repeat and invalid-location requests return controlled errors. After reload, completed Visit and care history remain. | Exactly-once release, reconstruction, controlled failure. | 1:15 |

### Team contributions and review evidence

| Team Member | Main Responsibilities | Verified Contribution Evidence |
|---|---|---|
| Abkadyr Dostiyar | Persistence/reconstruction, SQLite repositories, ID migration, build, testing, and project documentation. | Authored merged PR #11 (December 7). Approved Justin’s merged PR #14 (December 13). |
| Justin Cusimano | GUI and workflow integration, navigation/graph, and GUI-to-service work. | Authored merged PR #14 (December 13). Approved Abkadyr’s merged PR #11 (December 7). |
| Jackson Woodbury | Models, patient/Visit structures and workflow, setup and project configuration. | Authored merged PR #9 (December 4) and PR #6 (November 28). Approved Abkadyr’s merged PR #10 (December 4). |

GitHub review records confirm at least one merged implementation PR and one code review by each member.

### Known limitations, missing evidence, and external work

| Issue | Severity | Reproduction Steps | Owner | Workaround / Status |
|---|---|---|---|---|
| Private GitHub repository | High for submission | Open the repository without authenticated team access. GitHub reports its visibility as private. | Team | Grant evaluator access or change visibility if authorized; verify access before submission. |
| Final `main` verification | High for submission | Compare the local `fix/persistence-build-docs` checkout and its changes with the current remote `main`. | Team | Run build/tests and launch from the exact submitted `main` commit. The current successful test run was on the local checkout. |
| Screenshots, PDF, and video | High for submission | Inspect `docs/`; no screenshot, PDF, or video files were found. | Team | Capture the six specified screenshots, export this Markdown source to PDF, and record a 3–5 minute video. |
| December 7 checkpoint | Unverified | Check class or instructor records. | Team | Confirm attendance and checkpoint status; no separate upload was required. |
| Fresh-clone verification | Medium | Clone into a clean folder and follow only the root README. | Team | Verify build, tests, launch, fictional workflow, route, and reload on the submitted branch. |

No known test failures were found in the latest run. This does not establish that the application is free of defects.

### Final submission checklist

| Requirement | Status |
|---|---|
| Fresh clone builds, runs all tests, and launches from written instructions. | **Requires additional verification** on a clean clone. |
| Required workflow works from the submitted `main`. | **Requires additional verification** on the exact submitted commit. |
| All routing cases work from the submitted `main`. | **Tests pass in this checkout; requires main-branch verification.** |
| Save/reload reconstruction has been tested in a new service instance. | **Verified** by `PersistenceServiceTest` reconstruction tests. |
| Concise PDF includes repository link, screenshots, test summary, structures, contributions, and limitations. | **Pending** PDF export and screenshot capture. |
| Repository access works for the evaluator. | **Requires human action** because the repository is private. |
| Video is 3–5 minutes and shows the submitted version. | **Pending** recording and review. |
| Only fictional data appears. | **Verified for project fixtures; the graphical application starts empty. Keep all demo entries fictional.** |
| Each member has a merged implementation contribution and code review. | **Verified** in PR #11, #14, #9, and #10 records. |
