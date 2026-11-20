# Hospital Operations and Navigation System — Project Specification

This document specifies a Swing desktop application, the Hospital Operations and Navigation System. It integrates the Week 1–4 patient, queue, stack, roster, and search code with a new student-built weighted graph, a Dijkstra router, five-file CSV persistence, and a GUI that talks only to a service layer. It does not specify any optional extension, database, authentication, cloud feature, or visual map, and it contains no implementation code. Success is judged by §21, which maps every line of the 100-point CSC 226 rubric to a file or an automated test.

## 1. Purpose and Scope

### 1.1 What the system is

A single-user Java desktop application that lets a user register fictional patients, hold them in four FIFO triage lanes, search by patient ID, assign staff by qualification and workload, record simulated care, compute shortest routes through a fictional hospital graph, complete visits, and save and restore everything.

### 1.2 Who it is for

Two audiences. The primary one is the CSC 226 instructor and grader, who will follow one patient end to end. The secondary one is the three student developers, who will implement from this document.

### 1.3 Scope statement

This is an educational simulation and not clinical software. It uses only fictional or synthetic data, makes no clinical decision, gives no medical advice, and does not claim to meet any healthcare regulation.

### 1.4 What it explicitly is not

| Not included | Where this is handled |
|---|---|
| Any optional extension from the handout | §20.3 only |
| Database, authentication, cloud, billing, real integrations | §20 |
| Visual floor plan, animations, third-party UI libraries | §20 |
| Concurrency, multi-user access, audit trail | §20 |

### 1.5 Assumptions

- The team has no automated tests yet. §14 defines them all.
- Handout dates are unconfirmed. §18 plans against them and flags the conflicts.

## 2. Guiding Principles

| # | Principle | Concrete rule | How it is enforced |
|---|---|---|---|
| P1 | GUI calls service only | `gui` imports only `service`, `service.dto`, `model.Seniority`, and `model.VisitStatus`. | `ArchitectureTest` scans GUI source imports. |
| P2 | Validate, then mutate | Every service method completes all checks before changing any state. A failed call leaves state and counters unchanged. | Failure-path tests assert unchanged state. |
| P3 | Determinism over cleverness | No clock, randomness, or hash-order dependence in core code. Ordered collections drive output. Timestamps arrive as parameters. | No `Thread.sleep`, seeded `Random` only in one test, byte-identical saves. |
| P4 | One source of truth per fact | `Visit.status` is the only status. Workload is derived from ASSIGNED visits. The lane holds the order, and `laneSequence` is its persisted form. | The invariant checker (§5.8) runs after every service call in tests. |
| P5 | Every state change is testable in isolation | Each service method is callable without Swing. There is no static mutable state. | Every service test constructs its own `HospitalService`. |
| P6 | Minimal, broadest-scope | Build only what earns rubric points. Reuse Week 1–4 code before writing new code. | §3 contract; §20 anti-goals. |
| P7 | Every change to Week 1–4 code is justified and migrated | Each structural change has a one-sentence reason (§6) and a migration path with a test. | §6.2, §6.3, §4.3. |

## 3. Rubric-to-Deliverable Map

This table is the contract of the whole document. Rubric IDs R1–R7 are used throughout.

| ID | Rubric item | Points | Concrete deliverable | Where it lives in the repo | How it is demonstrated |
|---|---|---|---|---|---|
| R1 | Graph representation and shortest-path implementation | 25 | `HospitalGraph` (adjacency list), `Edge`, `DijkstraRouter`, `RouteResult`, layout loading from `layout.csv`, Navigation tab | `src/main/java/hospital/graph/*`, layout part of `persistence/CsvStore`, `gui/NavigationPanel`, `data/sample/layout.csv` | Demo steps 8 and 13; tests `HospitalGraphTest`, `DijkstraRouterTest`, `LayoutLoaderTest` |
| R2 | Integrated patient workflow and state transitions | 20 | `Visit`, `VisitStatus`, `HospitalService` command methods, Intake, Waiting Room, Search, Staff & Care, and Navigation tabs | `model/Visit*`, `service/HospitalService`, `gui/*Panel` | Demo steps 2–10 and 12; tests `VisitLifecycleTest`, `HospitalService*Test`, `EndToEndJourneyTest` |
| R3 | Use and explanation of other data structures | 15 | Lanes as `LinkedQueue<Visit>`, history as `LinkedStack`, `StaffRoster` tree, `PatientRegistry` with `HashMap`, `EfficiencyTester`, complexity tables | `structures/*`, `search/*`, `docs/REPORT.md` §7 and §9 | Demo steps 4, 6, 10; tests for each structure; report |
| R4 | Persistence and restoration | 10 | Five CSV files, `CsvStore`, `HospitalSnapshot`, integrity checks, atomic load | `persistence/*`, `data/sample/*.csv` | Demo step 11; tests `CsvStoreRoundTripTest`, `LoaderIntegrityTest`, `EndToEndJourneyTest` |
| R5 | Automated testing and edge cases | 15 | The 20 test classes in §14 plus the invariant checker | `src/test/java/hospital/**` | `mvn -q clean test` passes; report §12 |
| R6 | GUI usability | 5 | Six tabs, shared status bar, visible state and errors | `gui/*` | Demo steps 1–13; screenshots in `docs/screenshots/` |
| R7 | Report, demonstration, and team contributions | 10 | `docs/REPORT.md`, `README.md`, 3–5 minute video, contribution log | `docs/*`, `README.md` | Video script §16; report skeleton §17 |

## 4. Target Package Layout

### 4.1 Repository tree

```
hospital-system/
  pom.xml
  README.md
  .gitignore                  (target/, data/live/)
  data/
    sample/                   (five committed CSV files, read-only by convention)
    live/                     (created by Save; git-ignored)
  docs/
    REPORT.md
    screenshots/
  src/main/java/hospital/
    app/          HospitalApp
    gui/          MainFrame, IntakePanel, WaitingRoomPanel, SearchPanel,
                  StaffCarePanel, NavigationPanel, HistoryPersistencePanel, StatusBar
    service/      HospitalService, ServiceException, Messages, HospitalState
    service/dto/  PatientForm, VisitView, LaneView, PatientDetailView, StaffView,
                  AssignmentView, CompletionView, CareView, RouteView
    model/        Person, Patient, Visit, VisitStatus, Seniority, StaffMember, TreatmentRecord
    structures/   LinkedQueue, LinkedStack, PatientRegistry, EmergencyWaitingRoom,
                  StaffRoster, TreatmentHistory
    search/       EfficiencyTester
    graph/        HospitalGraph, Edge, DijkstraRouter, RouteResult, GraphMessages
    persistence/  CsvStore, HospitalSnapshot, PersistenceException, LoaderMessages
  src/test/java/hospital/    (mirrors main; one test class per row of §14)
```

### 4.2 Package rules

| Package | Responsibility | May import |
|---|---|---|
| `app` | Starts the application and wires paths | `gui`, `service` |
| `gui` | Swing widgets and layout only | `service`, `service.dto`, `model.Seniority`, `model.VisitStatus`. **Never `structures`, `graph`, or `persistence`.** |
| `service` | Orchestrates all state changes and validation | `model`, `structures`, `graph`, `persistence`, `search` |
| `service.dto` | Immutable view objects returned to the GUI | `model` enums only |
| `model` | Entities and enums | none |
| `structures` | Course data structures | `model` |
| `search` | Week 2 search algorithms | `model` |
| `graph` | Graph and routing | none |
| `persistence` | CSV read, validate, write | `model`, `graph` |

**Rule:** the GUI never imports `structures`, `graph`, or `persistence` directly. It only talks to `service`.

### 4.3 Migration map from Week 1–4

| Old location | New location | Change |
|---|---|---|
| `patient_intake.Person` | `model.Person` | Moved, unchanged |
| `patient_intake.Patient` | `model.Patient` | Trimmed to demographics (§5.2) |
| `patient_intake.PatientRegistry` | `structures.PatientRegistry` | Adapted (§6.3) |
| `patient_intake.Main` | Deleted | CSV parsing replaced by `CsvStore`; its scenario becomes `PatientRegistryTest` |
| `patient_intake/patients.csv` | `data/sample/patients.csv` | New header (§10) |
| `medical_action_tracking.LinkedQueue`, `LinkedStack` | `structures.*` | Add `Iterable` |
| `medical_action_tracking.EmergencyWaitingRoom` | `structures.EmergencyWaitingRoom` | Holds `Visit` (§6.2) |
| `medical_action_tracking.TreatmentRecord`, `TreatmentHistory` | `model.TreatmentRecord`, `structures.TreatmentHistory` | Visit link added (§5.7) |
| `medical_action_tracking.Main` | Deleted | Toy simulation retired; scenarios become tests |
| `staff_assignment.Seniority`, `StaffMember` | `model.*` | Unchanged |
| `staff_assignment.StaffRoster` | `structures.StaffRoster` | Adapted (§6.1) |
| `staff_assignment.Main` | Deleted | Scenario becomes `StaffRosterTest` |
| `triage_efficiency.EfficiencyTester`, `Main` | `search.EfficiencyTester` | `generatePatients` and `sortByPatientId` move into the tester so it no longer depends on a `Main` |

Do the moves with the IDE's Move refactoring so imports update automatically. Commit after each package move, with tests green.

## 5. Domain Model

### 5.1 Person

| Item | Specification |
|---|---|
| Purpose | Shared name and age holder. Reused unchanged. |
| Fields | `firstName` String, `lastName` String, `age` int (all protected, as in Week 1) |
| Invariants | Names are non-blank and contain no commas. Age is 0–120. The service enforces both before construction. |
| Transitions | None. |
| Week 1–4 link | Identical to Week 1 `Person`. |

### 5.2 Patient

| Item | Specification |
|---|---|
| Purpose | Stable demographics of one person. |
| Fields | `patientId` String, plus inherited `firstName`, `lastName`, `age` |
| Invariants | `patientId` matches `P` followed by exactly 5 digits and is unique in the registry. It is stored uppercase. |
| Transitions | None after registration. The setters stay for Week 1 tests but `HospitalService` never calls them. |
| Week 1–4 link | Week 1 `Patient` minus the per-visit fields, mapped as follows. |

| Old Patient field | New home | Reason |
|---|---|---|
| `chiefComplaint` | `Visit.chiefComplaint` | A complaint belongs to one visit. |
| `triageLevel` | `Visit.triageLevel` | Triage is assessed per visit. |
| `arrivalHour` (int) | `Visit.arrivalTime` (String) | The handout requires an arrival time. |
| `currentStage` | `Visit.status` | One source of truth. |
| `assignedRoom` | `Visit.currentLocation` | Maps to a graph location. |
| `insuranceID` | Dropped | Billing is out of scope. |
| `serviceMinutes` | Dropped | Only the retired Week 3 simulation used it. |

### 5.3 VisitStatus

Enum with values `WAITING`, `ASSIGNED`, `COMPLETED`. It is new.

### 5.4 Visit

| Field | Type | Rule |
|---|---|---|
| `visitId` | String | `V` + 5 digits. Generated by the service from a counter, never typed by a user. |
| `patientId` | String | Must exist in the registry. |
| `chiefComplaint` | String | Non-blank, no commas or line breaks. |
| `triageLevel` | int | 1–4, immutable. |
| `arrivalTime` | String | `yyyy-MM-dd HH:mm`, strictly valid. |
| `status` | VisitStatus | Initial value WAITING. |
| `laneSequence` | int | ≥ 1, unique across all visits, assigned at registration. Defines FIFO order. |
| `assignedStaffId` | String | Empty string until assigned. Retained after completion. Never null. |
| `currentLocation` | String | A graph location. New visits start at `Entrance`. |
| `completedAt` | String | Empty until completed, then `yyyy-MM-dd HH:mm`. |
| `careRecords` | List of TreatmentRecord | Oldest first. Exposed read-only. |

Mutators are `markAssigned(String staffId)`, `markCompleted(String timestamp)`, `moveTo(String location)`, `addCare(TreatmentRecord)`, and `removeNewestCare()`. An illegal transition throws `IllegalStateException`. This is a programming-error guard, because the service pre-checks and produces the user-facing messages.

### 5.5 State-transition diagram for Visit

```
 (register)            assignNext              completeVisit
 ----------> WAITING ----------------> ASSIGNED ----------------> COMPLETED
               |                         |   ^                        |
               | forbidden: complete     |   | recordCare, moveVisit  | forbidden: everything
               +-----------X             +---+  (state unchanged)     | except moveVisit-rejected
```

Only two transitions exist: WAITING → ASSIGNED and ASSIGNED → COMPLETED. There is no backward transition.

### 5.6 Transition and prohibition tables

| From | To | Trigger | Effects | Test (`VisitLifecycleTest`) |
|---|---|---|---|---|
| (none) | WAITING | `registerPatient` | Visit enqueued in lane by triage level; counters advance | `registrationCreatesWaitingVisitInCorrectLane` |
| WAITING | ASSIGNED | `assignNext` | Dequeued from lane; staff recorded; workload +1 once | `assignmentMovesWaitingToAssignedAndRaisesLoadOnce` |
| ASSIGNED | COMPLETED | `completeVisit` | `completedAt` set; workload −1 once | `completionMovesAssignedToCompletedAndReleasesOnce` |
| WAITING | COMPLETED | `completeVisit` | Rejected with E26, no change | `waitingVisitCannotBeCompleted` |
| COMPLETED | COMPLETED | `completeVisit` | Rejected with E27, no change | `secondCompletionIsRejectedAndLoadUnchanged` |
| ASSIGNED | ASSIGNED | second assignment | `Visit.markAssigned` throws `IllegalStateException` | `assignedVisitRejectsSecondAssignmentGuard` |
| COMPLETED | ASSIGNED | reassignment | `Visit.markAssigned` throws `IllegalStateException` | `completedVisitRejectsAssignmentGuard` |
| ASSIGNED | WAITING | none exists | No API offers it | `visitHasNoBackwardTransitionApi` (checks the public method list) |

| State | Forbidden operation | Result |
|---|---|---|
| WAITING | `recordCare` | E22, no change |
| WAITING | `completeVisit` | E26, no change |
| WAITING | being served out of lane order | `assignNext` always takes the lane front |
| ASSIGNED | being assigned again | Not reachable (the visit is not in any lane); guard throws |
| ASSIGNED | registration of the same patient ID | E10 |
| COMPLETED | `recordCare` | E23, no change |
| COMPLETED | `completeVisit` | E27, no change |
| COMPLETED | `moveVisit` | E31, no change |
| COMPLETED | removal of its newest care entry | E25, no change |

### 5.7 StaffMember, Seniority, TreatmentRecord

| Entity | Purpose | Fields | Invariants | Transitions and tests | Week 1–4 link |
|---|---|---|---|---|---|
| `Seniority` | Qualification tiers | `TECH`, `NURSE`, `RESIDENT`, `ATTENDING` (this declaration order) | Ordinal order is relied on by `tailMap` | None | Week 4 unchanged |
| `StaffMember` | One staff person | `staffId` String (exactly 5 digits), `name` String, `seniority` Seniority, `caseLoad` int | `caseLoad` ≥ 0. Only `StaffRoster` changes it. | n → n+1 via `assign` (`StaffRosterTest.assignRaisesLoadByOne`); n → n−1 via `release` when n > 0 (`releaseLowersLoadAndNeverGoesNegative`) | Week 4 unchanged, including `compareTo` (load, then staffId) |
| `TreatmentRecord` | One fictional care log entry | `careSeq` int, `visitId` String, `patientId` String, `treatmentName` String, `timestamp` String, `performedBy` String (staffId) | Immutable. `careSeq` is unique and ≥ 1. `performedBy` equals the visit's assigned staff. | Created by `recordCare`, destroyed only by `undoNewestCare` (tests in `HospitalServiceCareTest`) | Week 3 record plus `careSeq` and `visitId`; the 3-arg and 4-arg constructors are replaced by one 6-arg constructor. `toString` stays `timestamp \| patientID \| treatmentName`. |

`treatmentName` keeps its Java name. The GUI label and CSV header say `description`.

### 5.8 Global invariants

`TestSupport.assertConsistent(service)` verifies these after every service call in the integrated tests.

| # | Invariant |
|---|---|
| I1 | Exactly the WAITING visits appear in lanes, each exactly once, in the lane matching `triageLevel`. |
| I2 | Within a lane, `laneSequence` is strictly ascending from front to rear. |
| I3 | Each staff member's workload equals the number of ASSIGNED visits carrying that staff ID. |
| I4 | ASSIGNED and COMPLETED visits have an `assignedStaffId` that exists in the roster. WAITING visits have none. |
| I5 | Every record on the stack appears exactly once in its visit's `careRecords`, and vice versa. Stack order is descending `careSeq` from top. |
| I6 | Every visit's `patientId` exists in the registry. The registry array and the map hold the same patients. |
| I7 | Care records exist only on ASSIGNED or COMPLETED visits, and `performedBy` equals `assignedStaffId`. |
| I8 | Each counter is greater than every ID or sequence it has issued. |
| I9 | Every `currentLocation` exists in the graph. |

## 6. Data Structures — What We Keep, Change, or Add

### 6.1 Existing structures

| Structure | Decision | Why | Behavior to preserve | New public API | Complexity (assumption stated in cell) |
|---|---|---|---|---|---|
| `LinkedQueue<T>` | Keep; implement `Iterable<T>` | The handout requires the Week 3 queue for lanes. Read-only traversal is needed for the GUI and for save. | `enqueue(null)` throws `IllegalArgumentException`; `dequeue` on empty returns null; removing the last node nulls front and rear; recursive `toString` and `recursiveSize` unchanged | `iterator()`, `toList()` | enqueue, dequeue, `peekFront`, `size`: O(1), singly linked with front, rear, and a size counter. Iteration O(n). `recursiveSize` O(n) time and O(n) call-stack depth. |
| `LinkedStack<T>` | Keep; implement `Iterable<T>` (top to bottom) | The handout requires the linked stack for hospital-wide history. | `push(null)` throws `IllegalArgumentException`; `pop` and `peek` on empty return null; iterative top-first `toString` | `iterator()`, `toList()` | push, pop, peek, size: O(1), singly linked with a top reference and a size counter. `toList` O(n). |
| `PatientRegistry` | Adapt (§6.3) | Needs O(1) lookup and duplicate protection, and its array growth is wasteful. | Flat array stays the storage; `getPatientRegistry` returns a defensive copy; `removePatient` and `updatePatient` keep working | `contains(String)`, `size()`, `findLinear(String)` (the old scan, kept as a test oracle) | `addPatient` amortized O(1): array grows by doubling and the HashMap insert is expected O(1). `getPatientByID` and `contains` expected O(1), assuming `String.hashCode` spreads IDs. `findLinear` O(n). `removePatient` O(n) from shifting. `getPatientRegistry` O(n). |
| `EmergencyWaitingRoom` | Adapt (§6.2) | It must hold `Visit`, not `Patient`, and must support non-destructive reads. | Lanes 1 to 4 served in order; FIFO inside a lane; `capacity` stays per lane; `addVisit` returns false for a full lane or invalid level without changing any lane | `peekNext()`, `hasRoomFor(int)`, `laneSize(int)`, `laneSnapshot(int)`, constant `DEFAULT_LANE_CAPACITY` = 50 | `addVisit`, `nextVisit`, `peekNext`, `laneSize`, `isEmpty`, `size`: O(1), four singly linked queues and at most 4 emptiness checks. `laneSnapshot` O(k) for k visits in the lane. |
| `StaffRoster` | Adapt | The final workload model is one point per visit, not per treatment. The roster must not own a history. | `TreeMap<Seniority, TreeSet<StaffMember>>`; the load-change pattern (remove, mutate, re-add); `assign` picks the lowest load and on a tie the lower seniority then the lower staffId; `release` floors at 0 | `findById(String)` (public), `assignTo(String staffId)` (used only by state assembly), `allStaff()`, `rosterLines()` | `assign`: O(log S), with at most 4 `TreeSet.first()` calls and one load change, where S is staff count and each tier is a red-black tree. `release`: O(log S). `addStaff`: O(log S). `findById`: O(1) expected, via a new HashMap index. `allStaff`: O(S). |
| `TreatmentHistory` | Adapt | It must accept visit-linked records and expose reads. | One `LinkedStack<TreatmentRecord>`; top is the globally newest record; `undoLastAction` pops | `add(TreatmentRecord)`, `peekNewest()`, `size()`, `isEmpty()`, `newestFirst()` | `add`, `undoLastAction`, `peekNewest`, `size`: O(1), backed by the linked stack. `newestFirst` O(n). |
| `EfficiencyTester` | Keep, move to `search` | Week 2 search stays for the report and as test oracles. The GUI does not call it. | `linearSearch`, `binarySearch`, `logNSearch` (exponential) unchanged; binary and exponential require an array sorted by patient ID | `generatePatients(int)` and `sortByPatientId(Patient[])` become public static helpers on the tester | Linear O(n) on an unsorted array. Binary O(log n) on an array sorted by ID. Exponential O(log i) for a target at index i. Sorting before binary search O(n log n). |

Remove these from `StaffRoster`: the embedded `TreatmentHistory`, `assignTreatment`, and `undoLastAssignment`. Reason: Week 4 charged workload per treatment and undo released it, which contradicts the final rule that a visit holds one assignment and undo never touches workload. Port the Week 4 `Main` scenario into `StaffRosterTest` using `assign` and `release`.

### 6.2 Structural change 1: EmergencyWaitingRoom payload becomes Visit

**Reason:** the handout says lanes contain active waiting visits, not duplicate patient records, and a patient may have several visits over time.

**Migration path:**

1. Add `Visit` and `VisitStatus` to `model`.
2. Change the four lane fields to `LinkedQueue<Visit>`. Rename `addPatient` to `addVisit` and `nextPatient` to `nextVisit`.
3. Replace the if/else lane chain with one private lane-lookup helper used by every method.
4. Add `peekNext`, `hasRoomFor`, `laneSize`, `laneSnapshot`.
5. Rewrite the Week 3 `Main` scenario (P001 level 3, P002 and P003 level 1) as `EmergencyWaitingRoomTest` using visits.

### 6.3 Structural change 2: PatientRegistry gains a HashMap

**Reason:** O(1) lookup for the Search tab and for the duplicate check, with the flat array retained for the Week 1 requirement and for ordered persistence.

**Migration path:**

1. Add a `HashMap<String, Patient>` keyed by uppercase patient ID.
2. Update `addPatient` to insert in both structures and throw `IllegalArgumentException("Duplicate patient ID")` on a duplicate. The service checks first, so this is defense in depth.
3. Update `removePatient` (both overloads) and `updatePatient` to keep the two structures identical.
4. Change array growth from capacity + 1 to capacity × 2.
5. Rename the old scan to `findLinear`.
6. Route `getPatientByID` through the map.
7. Add a test proving the map result equals `findLinear` for every ID in a 50-patient registry.

### 6.4 Structures added

| Structure | Holds | Why | Complexity (assumption stated in cell) |
|---|---|---|---|
| `TreeMap<String, Visit>` in `HospitalState` | All visits by `visitId` | Ordered iteration gives deterministic lists and saves | get and put O(log V), red-black tree with V visits; iteration O(V) |
| `HashMap<String, Patient>` in `PatientRegistry` | Patients by ID | O(1) lookup | Expected O(1), good `String.hashCode` |
| `LinkedHashMap<String, ArrayList<Edge>>` in `HospitalGraph` | Adjacency list | Insertion order keeps routing deterministic | Storage O(V + E); neighbor access expected O(1) |
| `PriorityQueue` in `DijkstraRouter` | Frontier | Permitted by the handout | offer and poll O(log n) for a binary heap |
| `HospitalState` | `PatientRegistry`, visits map, `EmergencyWaitingRoom`, `StaffRoster`, `TreatmentHistory`, `HospitalGraph`, and three counters (`nextVisitNumber`, `nextLaneSequence`, `nextCareSequence`) | The service owns one replaceable aggregate so a load can swap everything atomically | Swap is O(1), a single reference assignment |

## 7. Hospital Graph and Routing

### 7.1 Graph model

| Aspect | Decision |
|---|---|
| Vertices | Locations identified by a unique, case-sensitive, non-blank name without commas |
| Edges | Undirected. `addEdge(a, b, w)` stores one entry in each endpoint's adjacency list. |
| Weights | Whole numbers from 1 to 10000 |
| Duplicates | At most one edge per unordered pair. Self-loops are rejected. |
| Isolated vertices | Allowed. This is how the disconnected case is represented. |
| Required location | `Entrance` must exist. New visits start there. |
| Storage | Adjacency list in a `LinkedHashMap`. Each undirected edge is also kept once in an edge list, in insertion order. |
| Vertex index | Insertion order (0, 1, 2) is the tie-break key for the router. |

### 7.2 layout.csv format

Header, exactly: `recordType,locationA,locationB,weight`

| recordType | locationA | locationB | weight |
|---|---|---|---|
| `LOCATION` | Name of the location | Must be empty | Must be empty |
| `EDGE` | First endpoint | Second endpoint | Whole number 1–10000 |

Rules:

- Four columns per row.
- UTF-8 encoding. A trailing carriage return is ignored.
- No quoting and no commas inside names.
- `LOCATION` and `EDGE` rows may appear in any order, but the loader applies all `LOCATION` rows first, then `EDGE` rows in file order.

### 7.3 Minimum sample layout

The exact sample is in §15.5. It has 12 locations, 16 edges, one disconnected location (`Storage Annex`), and several multi-route pairs, for example `Entrance` to `Radiology` (three routes, with weights 18, 20, and 22).

### 7.4 HospitalGraph API

| Signature | Behavior | Failure |
|---|---|---|
| `public void addLocation(String name)` | Appends a vertex with the next index | G02 blank, G03 duplicate |
| `public void addEdge(String locationA, String locationB, int weight)` | Adds the undirected edge to both lists and to the edge list | G01 unknown endpoint (A checked first), G04 bad weight, G05 self-loop, G06 duplicate pair |
| `public boolean hasLocation(String name)` | Existence test | none |
| `public int indexOf(String name)` | Insertion index | G01 |
| `public List<String> getLocations()` | Names in insertion order, unmodifiable | none |
| `public List<Edge> getNeighbors(String name)` | Adjacency entries in insertion order, unmodifiable | G01 |
| `public List<Edge> getEdges()` | Each undirected edge once, in insertion order | none |
| `public int locationCount()` / `public int edgeCount()` | Sizes | none |

`Edge` is immutable with `getFrom()`, `getTo()`, and `getWeight()`. In an adjacency entry, `from` is the owning vertex.

### 7.5 DijkstraRouter contract

| Item | Specification |
|---|---|
| Signature | `public RouteResult shortestPath(HospitalGraph graph, String start, String end)` |
| Inputs | A graph and two location names |
| Output | `RouteResult`: `reachable` boolean, `path` list of names from start to end (empty if unreachable), `totalWeight` int (0 when start equals end, −1 when unreachable) |
| Errors | `IllegalArgumentException` with G01 text. The start is checked first, then the end. |
| Generality | Works on any valid loaded graph |
| Tie-breaking | The frontier orders entries by distance, then by vertex index. Relaxation replaces a predecessor only on a strictly smaller distance. Neighbors are scanned in adjacency insertion order. |

Algorithm steps:

1. Verify both endpoints exist, else throw.
2. If start equals end, return reachable, path `[start]`, weight 0.
3. Set every distance to infinity except the start at 0. Create an empty predecessor map and an empty settled set.
4. Push `(start, 0)` onto the frontier.
5. Poll the smallest entry. If its vertex is already settled, discard it and poll again (lazy deletion). Otherwise mark it settled.
6. If the settled vertex is the end, stop. Early exit is valid because weights are positive.
7. For each neighbor not yet settled, compute the candidate distance. If it is strictly smaller than the neighbor's current distance, record it, set the predecessor, and push the new entry.
8. Repeat from step 5 until the frontier is empty.
9. If the end was never settled, return unreachable.
10. Rebuild the path from the end by following predecessors back to the start, reverse it, and return it with the end's distance.

### 7.6 Edge-case matrix

| Case | Detected by | Behavior | Result or message | Test |
|---|---|---|---|---|
| Start equals end | `DijkstraRouter` | Early return | reachable, path `[name]`, weight 0 | `startEqualsEndReturnsSingleLocationRoute` |
| Unreachable destination | `DijkstraRouter` | Frontier exhausts | reachable false, empty path, weight −1; service shows S09 | `unreachableDestinationReturnsNoRoute` |
| Unknown start | `DijkstraRouter` | Throws | "Unknown location: {name}." | `unknownStartThrows` |
| Unknown end | `DijkstraRouter` | Throws | "Unknown location: {name}." | `unknownEndThrows` |
| Weight 0 or negative | `HospitalGraph.addEdge` | Throws | "Edge weight must be a whole number from 1 to 10000." | `nonPositiveWeightRejected` |
| Weight above 10000 | `HospitalGraph.addEdge` | Throws | same G04 message | `oversizeWeightRejected` |
| Non-integer weight in file | Layout loader | Rejects the load | L06 | `LayoutLoaderTest` row L06 |
| Duplicate location | `HospitalGraph` | Throws | "Duplicate location: {name}." | `duplicateLocationRejected` |
| Duplicate edge | `HospitalGraph` | Throws | "Duplicate connection between {a} and {b}." | `duplicateEdgeRejected` |
| Self-loop | `HospitalGraph` | Throws | "A location cannot connect to itself." | `selfLoopRejected` |
| Edge to unknown location | `HospitalGraph` | Throws | "Unknown location: {name}." | `edgeToUnknownLocationRejected` |
| Equal-cost routes | `DijkstraRouter` | Tie-break rule | Deterministic path (see below) | `equalCostTieBreakIsDeterministic` |
| Single-vertex graph | `DijkstraRouter` | Start equals end | path `[name]`, weight 0 | `singleVertexGraphRoute` |

Known results on the sample layout (all must appear in `DijkstraRouterTest`):

| Start | End | Path | Weight |
|---|---|---|---|
| Entrance | Radiology | Entrance → Waiting Room → Triage → Elevator Lobby → Radiology | 18 |
| Waiting Room | Radiology | Waiting Room → Triage → Elevator Lobby → Radiology | 12 |
| Entrance | Laboratory | Entrance → Cafeteria → Pharmacy → Laboratory (equal-cost alternative via Treatment Room 2 also costs 22; Pharmacy settles before Treatment Room 2, so the Pharmacy route wins) | 22 |
| Entrance | Storage Annex | none (unreachable) | −1 |

### 7.7 Complexity analysis

| Operation | Complexity | Assumption stated in cell |
|---|---|---|
| Graph storage | O(V + E) | Adjacency list; each undirected edge stored twice plus once in the edge list |
| `hasLocation`, `indexOf` | O(1) expected | HashMap with well-distributed `String.hashCode` |
| `addEdge` | O(deg(a)) | Linear duplicate scan of one adjacency list |
| `shortestPath` | O((V + E) log V) | Adjacency list; binary-heap `PriorityQueue` with O(log n) offer and poll; lazy deletion keeps at most 2E entries, so log(2E) = O(log V) because E ≤ V²; distance and predecessor maps are HashMaps with expected O(1) access; positive integer weights |

## 8. Integrated Workflow — End-to-End

Each subsection is one required handout step.

### 8.1 Register a patient

| Field | Content |
|---|---|
| Precondition | A layout containing `Entrance` is loaded. |
| Caller | Intake tab, Register button |
| Service method | `registerPatient(PatientForm form)` |
| State before | Patient ID not in the registry. Counters at N. |
| State after | One Patient in the registry and map. One WAITING visit at `Entrance` in the correct lane rear. `nextVisitNumber` and `nextLaneSequence` advanced by 1. |
| Failure modes | Blank ID: "Patient ID is required." Bad ID: "Patient ID must be the letter P followed by 5 digits (example: P00001)." Blank first name: "First name is required." Blank last name: "Last name is required." Bad age: "Age must be a whole number from 0 to 120." Blank complaint: "Chief complaint is required." Bad triage: "Triage level must be a whole number from 1 to 4." Bad arrival: "Arrival time must use the format yyyy-MM-dd HH:mm." Comma or line break: "Text fields must not contain commas or line breaks." Duplicate: "Patient ID {patientId} is already registered." Full lane: "Triage lane {level} is full." No layout: "The hospital layout must contain a location named Entrance." All failures leave state and counters unchanged. |
| Proving test | `HospitalServiceRegistrationTest` (one scenario per message, plus unchanged-state checks) |

### 8.2 Manage the waiting room

| Field | Content |
|---|---|
| Precondition | None. |
| Caller | Waiting Room tab (Refresh); also refreshed after every mutation |
| Service methods | `getLane(1)` to `getLane(4)`, `peekNext()` |
| State before and after | Unchanged. Read-only. |
| Failure modes | An empty room makes `peekNext` throw "The waiting room is empty.", and the tab shows that text in the "next" label. An invalid level throws "Triage level must be a whole number from 1 to 4." and the GUI never sends one. |
| Proving test | `EmergencyWaitingRoomTest.priorityThenFifoWithinLane`, `HospitalServiceAssignmentTest.peekNextMatchesAssignmentOrder` |

### 8.3 Search for a patient

| Field | Content |
|---|---|
| Precondition | None. |
| Caller | Search tab, Search button |
| Service method | `findPatient(String patientId)` |
| State before and after | Unchanged. |
| Failure modes | Blank: "Enter a patient ID to search." Not found: "No patient found with ID {patientId}." The service trims and uppercases the input before lookup. |
| Proving test | `HospitalServiceSearchTest.foundShowsPatientVisitAndCare`, `notFoundMessage`, `lookupIsCaseInsensitive` |

### 8.4 Assign staff

| Field | Content |
|---|---|
| Precondition | At least one visit is waiting. |
| Caller | Staff & Care tab, Assign Next Patient button |
| Service method | `assignNext(Seniority minimum)` |
| State before | Visit V at the front of the highest-priority non-empty lane. Staff loads L. |
| State after | V is ASSIGNED, has `assignedStaffId`, and is out of the lane. The chosen staff member's load is +1. Nothing else changes. |
| Selection rule | Among staff at or above `minimum`, pick the lowest load. On a tie, pick the lower seniority, then the lower staff ID. |
| Failure modes | No minimum: "A minimum seniority is required." Empty room: "The waiting room is empty." No qualifying staff: "No staff member with seniority {minimum} or higher is available. The patient remains in the waiting room." On failure the visit stays at the lane front and no load changes. |
| Proving test | `HospitalServiceAssignmentTest` (tie-break cases, unavailable staff, visit still waiting), `StaffRosterTest` |

### 8.5 Record care

| Field | Content |
|---|---|
| Precondition | The visit is ASSIGNED. |
| Caller | Staff & Care tab, Record Care button |
| Service method | `recordCare(String visitId, String description, String timestamp)` |
| State before | Visit with k care records. Stack depth D. |
| State after | k+1 records on the visit and D+1 on the stack, carrying the next `careSeq`, the visit's patient ID, and the assigned staff ID. Workload unchanged. |
| Failure modes | No visit: "Select a visit first." Unknown: "Visit {visitId} was not found." Waiting: "Care cannot be recorded for visit {visitId} because no staff member is assigned." Completed: "Care cannot be recorded for visit {visitId} because it is already completed." Blank text: "Care description is required." Comma: "Text fields must not contain commas or line breaks." Bad time: "Care timestamp must use the format yyyy-MM-dd HH:mm." |
| Proving test | `HospitalServiceCareTest.twoRecordsLeaveWorkloadAtOne` and one test per failure |

### 8.6 Find a route

| Field | Content |
|---|---|
| Precondition | A layout is loaded. |
| Caller | Navigation tab: Use Visit Location, Find Route, Move Visit Here |
| Service methods | `listLocations()`, `getVisit(String)`, `findRoute(String start, String destination)`, `moveVisit(String visitId, String destination)` |
| State before and after | `findRoute` is read-only. `moveVisit` changes only `currentLocation`. |
| Failure modes | Missing selection: "Select a start location and a destination." Unknown: "Unknown location: {name}." Unreachable is a result, not an error: "No route exists from {start} to {end}." Move with no visit: "Select a visit first." Move with no destination: "Select a destination." Move for a completed visit: "Visit {visitId} cannot be moved because it is already completed." |
| Proving test | `HospitalServiceRoutingTest`, `DijkstraRouterTest` |

### 8.7 Complete the visit

| Field | Content |
|---|---|
| Precondition | The visit is ASSIGNED. |
| Caller | Staff & Care tab, Complete Visit button |
| Service method | `completeVisit(String visitId, String timestamp)` |
| State before | ASSIGNED visit. Staff load L. |
| State after | COMPLETED, `completedAt` set, staff load L−1 (exactly once). Care records retained. |
| Failure modes | No visit: "Select a visit first." Unknown: "Visit {visitId} was not found." Waiting: "Visit {visitId} cannot be completed because it has not been assigned to staff." Already done: "Visit {visitId} is already completed." Bad time: "Completion timestamp must use the format yyyy-MM-dd HH:mm." |
| Proving test | `HospitalServiceCompletionTest.releaseHappensExactlyOnce`, `secondCompleteThrowsAndLoadUnchanged` |

### 8.8 Restart the application

| Field | Content |
|---|---|
| Precondition | None for save. Five files in `data/live/` for a saved load. |
| Caller | History & Persistence tab: Save, Load Saved, Load Sample Data. `HospitalApp` at startup. |
| Service methods | `saveAll()`, `loadSaved()`, `loadSample()`, `hasSavedData()` |
| State before | In-memory state S. |
| State after | Save: five files hold S. Load: a new state S′ replaces S by a single swap, with S′ logically equal to S. |
| Failure modes | "Save failed: {detail}" "No saved data found in {dir}." Every corruption case in §10.4 shows its own message and leaves current data unchanged. |
| Proving test | `CsvStoreRoundTripTest`, `LoaderIntegrityTest`, `EndToEndJourneyTest` |

## 9. Service Layer Contract

### 9.1 Method table

`HospitalService` is constructed with `HospitalService(Path savedDir, Path sampleDir, int laneCapacity)`. A two-argument constructor uses `EmergencyWaitingRoom.DEFAULT_LANE_CAPACITY`. A new service holds empty state, and `HospitalApp` and tests call `loadSample()` or `loadSaved()` first. Message IDs refer to §13.

| Signature | Preconditions | Postconditions | Failure modes (message IDs, or degraded result) | Invariant preserved |
|---|---|---|---|---|
| `public VisitView registerPatient(PatientForm form) throws ServiceException` | Layout with `Entrance` loaded | One Patient and one WAITING visit added; counters advanced | E01–E12, checked in that order | I1, I2, I6, I8 |
| `public PatientDetailView findPatient(String patientId) throws ServiceException` | None | Read-only | E13, E14 | all (read-only) |
| `public LaneView getLane(int triageLevel) throws ServiceException` | Level 1–4 | Read-only, front to rear | E07 | all (read-only) |
| `public VisitView peekNext() throws ServiceException` | A waiting visit exists | Read-only | E15 | all (read-only) |
| `public List<VisitView> listVisits(VisitStatus status) throws ServiceException` | Non-null status | Visits with that status, ascending `visitId` | E34 | all (read-only) |
| `public VisitView getVisit(String visitId) throws ServiceException` | Known visit ID | Read-only | E18, E19 | all (read-only) |
| `public AssignmentView assignNext(Seniority minimum) throws ServiceException` | Non-null minimum; waiting visit; qualified staff | Lane front becomes ASSIGNED; one staff load +1 | E16, E15, E17 (in that order) | I1, I3, I4 |
| `public List<StaffView> listStaff()` | None | Most senior tier first, then load, then staffId | Before any load, returns an empty list | all (read-only) |
| `public CareView recordCare(String visitId, String description, String timestamp) throws ServiceException` | ASSIGNED visit | Record pushed on stack and appended to visit; roster untouched | E18, E19, E22, E23, E20, E09, E21 (in that order) | I5, I7, I3 |
| `public List<CareView> getCareLog(int limit) throws ServiceException` | limit ≥ 1 | Newest first, at most `limit` entries | E35 | all (read-only) |
| `public CareView undoNewestCare() throws ServiceException` | Stack non-empty; newest record's visit is ASSIGNED | Newest record removed from stack and from its visit; nothing else changes | E24, E25 | I3, I4, I5 |
| `public CompletionView completeVisit(String visitId, String timestamp) throws ServiceException` | ASSIGNED visit | COMPLETED; staff load −1 once | E18, E19, E26, E27, E28 (in that order) | I3, I4 |
| `public List<String> listLocations()` | None | Locations in layout order | Before any load, returns an empty list | all (read-only) |
| `public RouteView findRoute(String start, String destination) throws ServiceException` | Both names non-blank and known | Read-only; unreachable is a result | E29, E30 | all (read-only) |
| `public VisitView moveVisit(String visitId, String destination) throws ServiceException` | Non-completed visit; known destination | `currentLocation` changed | E18, E19, E36, E30, E31 (in that order) | I9 |
| `public void saveAll() throws ServiceException` | None | Five files written (§10.2) | E32 | all (state unchanged) |
| `public void loadSaved() throws ServiceException` | Five files in `savedDir` | State replaced by one swap, or unchanged on failure | E33, plus L01–L40 | all |
| `public void loadSample() throws ServiceException` | Five files in `sampleDir` | Same as `loadSaved` | L01–L40 | all |
| `public boolean hasSavedData()` | None | True only if all five files exist in `savedDir` | An unreadable directory returns false | all (read-only) |

### 9.2 Explicit guarantees

| Topic | Guarantee | How |
|---|---|---|
| Atomicity of `registerPatient` | A failed registration changes nothing, including counters. | Run checks E01 to E12 in order. Compute the next IDs without committing. Build the Patient and Visit. Only then add to registry, visits map, and lane, and advance the counters. The commit steps cannot fail after the checks. |
| Assign once | Assigning raises workload exactly once per visit. | Only `assignNext` increments load. It runs once per WAITING → ASSIGNED transition, and `recordCare` never touches the roster. |
| Peek before dequeue | An unavailable-staff failure cannot lose a patient. | `assignNext` peeks the front, calls `StaffRoster.assign`, and only after it succeeds dequeues that same visit and marks it ASSIGNED. |
| Release exactly once | Completion lowers workload exactly once. | Only `completeVisit` releases. The ASSIGNED status check runs first, so a repeat call fails before any roster call. |
| Idempotency of `completeVisit` | The second call throws E27 and changes nothing. | The status check precedes every mutation. The test asserts workload, `completedAt`, and status are unchanged. |
| Undo never touches workload | `undoNewestCare` leaves assignment, status, and workload alone. | It touches only the stack and the visit's care list (§11). |

### 9.3 View objects (all immutable)

| DTO | Fields |
|---|---|
| `PatientForm` | `patientId`, `firstName`, `lastName`, `age`, `chiefComplaint`, `triageLevel`, `arrivalTime`, all raw Strings as typed |
| `VisitView` | `visitId`, `patientId`, `patientName`, `chiefComplaint`, `triageLevel`, `arrivalTime`, `status`, `assignedStaffId`, `assignedStaffName`, `currentLocation`, `completedAt`, `careCount` |
| `LaneView` | `level`, list of `VisitView` front to rear |
| `PatientDetailView` | `patientId`, `firstName`, `lastName`, `age`, list of `VisitView`, list of `CareView` oldest first |
| `StaffView` | `staffId`, `name`, `seniority`, `workload` |
| `AssignmentView` | `visitId`, `patientId`, `staffId`, `staffName`, `workload` |
| `CompletionView` | `visitId`, `staffId`, `staffName`, `workload` |
| `CareView` | `careSeq`, `visitId`, `patientId`, `description`, `timestamp`, `staffId`, `staffName` |
| `RouteView` | `start`, `destination`, `reachable`, list `path`, `totalWeight` |

`ServiceException` is a checked exception whose message is exactly the user-facing text. Message and success strings are constants and helpers in `service.Messages`, reused by the GUI and the tests.

## 10. Persistence Design

### 10.1 The five files

All files are UTF-8, comma-separated, one header row, no quoting, and no commas or line breaks inside any field. A header-only file is valid and means zero rows. Files live in `data/live/` (saves) and `data/sample/` (committed sample).

| File | Exact header row | Semantics |
|---|---|---|
| `layout.csv` | `recordType,locationA,locationB,weight` | The hospital graph (§7.2) |
| `patients.csv` | `patientId,firstName,lastName,age` | One row per patient, in registration order |
| `staff.csv` | `staffId,name,seniority,caseLoad` | One row per staff member. `caseLoad` is written for human readers and verified on load, never trusted. |
| `visits.csv` | `visitId,patientId,chiefComplaint,triageLevel,arrivalTime,status,laneSequence,assignedStaffId,currentLocation,completedAt` | One row per visit. Empty `assignedStaffId` and `completedAt` mean "none". |
| `care_records.csv` | `careSeq,visitId,patientId,description,timestamp,performedBy` | One row per care record; `careSeq` is the global stack position |

### 10.2 Save rules

1. Build a snapshot from the current state.
2. Write each file to `<name>.tmp` in the target directory, then move it onto the final name.
3. Row order is canonical:
   - patients in registry order;
   - staff ascending by `staffId`;
   - visits ascending by `visitId`;
   - care ascending by `careSeq`;
   - layout locations first, then edges, each in insertion order.
4. If any temp write fails, delete the temp files and throw E32. Existing files stay untouched. A failure during the final moves can leave a mix of old and new files, which is accepted and listed in §20.

### 10.3 Restoration rules

| Mechanism | Rule |
|---|---|
| `laneSequence` (FIFO) | At assignment of a registration, a visit receives the next global integer. On load, take all WAITING visits, sort ascending by `laneSequence`, and enqueue each into the lane for its triage level in that order. FIFO is by registration order, not by the typed arrival time. |
| `careSeq` (stack order) | On load, sort care records ascending by `careSeq` and push each onto the stack, so the highest `careSeq` ends on top. Each record is also appended to its visit in that order. |
| Workload | Staff are added with load 0. Then for each ASSIGNED visit, call `StaffRoster.assignTo(assignedStaffId)`. The stored `caseLoad` column is compared with the recomputed value and a mismatch is rejected (row L35). |
| Counters | `nextVisitNumber` = highest visit number + 1; `nextLaneSequence` = highest `laneSequence` + 1; `nextCareSequence` = highest `careSeq` + 1. Each is 1 for an empty file. |
| Atomic load | Parse, validate, then swap (below). |

Atomic load strategy:

1. Check that all five files exist.
2. Parse in this order: `layout.csv`, `patients.csv`, `staff.csv`, `visits.csv`, `care_records.csv`. Stop at the first failure.
3. Run the cross-file checks. Cross-file rows are marked in §10.4.
4. Produce a `HospitalSnapshot` of fully validated objects.
5. In the service, build a complete new `HospitalState` from the snapshot (§10.3 rules).
6. Replace the service's state reference with the new state in one assignment. Steps 1 to 5 never touch the live state.

### 10.4 Loader integrity table

Every message is displayed as `Load failed: ` + the text below + ` Current data was not changed.` On any failure the live state stays as it was. `LoaderIntegrityTest` has one fixture per row, built by copying the sample directory and changing one line.

| ID | Corruption case | Detected | Exact message text |
|---|---|---|---|
| L01 | A required file is missing | parse | "{file} was not found in {dir}." |
| L02 | A file cannot be read | parse | "Could not read {file}: {detail}." |
| L03 | Header differs from §10.1 | parse | "{file} line 1: header must be exactly {header}." |
| L04 | Wrong column count (including an unexpected comma) | parse | "{file} line {n}: expected {k} columns but found {m}." |
| L05 | Required field empty | parse | "{file} line {n}: {column} must not be empty." |
| L06 | Numeric field not a whole number | parse | "{file} line {n}: {column} must be a whole number." |
| L07 | `careSeq` or `laneSequence` below 1 | parse | "{file} line {n}: {column} must be greater than 0." |
| L08 | Timestamp invalid (`arrivalTime`, `completedAt`, `timestamp`) | parse | "{file} line {n}: {column} must use the format yyyy-MM-dd HH:mm." |
| L09 | Unknown `recordType` | parse | "layout.csv line {n}: recordType must be LOCATION or EDGE." |
| L10 | LOCATION row with `locationB` or `weight` filled | parse | "layout.csv line {n}: a LOCATION row must leave locationB and weight empty." |
| L11 | Duplicate location | parse | "layout.csv line {n}: Duplicate location: {name}." |
| L12 | Edge names an unknown location | parse | "layout.csv line {n}: Unknown location: {name}." |
| L13 | Weight outside 1–10000 | parse | "layout.csv line {n}: Edge weight must be a whole number from 1 to 10000." |
| L14 | Self-loop | parse | "layout.csv line {n}: A location cannot connect to itself." |
| L15 | Duplicate connection | parse | "layout.csv line {n}: Duplicate connection between {a} and {b}." |
| L16 | No `Entrance` location | cross-check | "layout.csv: the layout must contain a location named Entrance." |
| L17 | `patientId` not `P` + 5 digits | parse | "patients.csv line {n}: patientId {id} is not in the format P00000." |
| L18 | Duplicate `patientId` | parse | "patients.csv line {n}: duplicate patientId {id}." |
| L19 | Age outside 0–120 | parse | "patients.csv line {n}: age must be from 0 to 120." |
| L20 | Duplicate `staffId` | parse | "staff.csv line {n}: duplicate staffId {id}." |
| L21 | `staffId` not exactly 5 digits | parse | "staff.csv line {n}: staffId {id} must be exactly 5 digits." |
| L22 | Unknown seniority | parse | "staff.csv line {n}: seniority must be TECH, NURSE, RESIDENT, or ATTENDING." |
| L23 | Duplicate `visitId` | parse | "visits.csv line {n}: duplicate visitId {id}." |
| L24 | `visitId` not `V` + 5 digits | parse | "visits.csv line {n}: visitId {id} is not in the format V00000." |
| L25 | Visit names an unknown patient | cross-check | "visits.csv line {n}: patientId {id} does not exist in patients.csv." |
| L26 | `triageLevel` outside 1–4 | parse | "visits.csv line {n}: triageLevel must be from 1 to 4." |
| L27 | Unknown status | parse | "visits.csv line {n}: status must be WAITING, ASSIGNED, or COMPLETED." |
| L28 | Duplicate `laneSequence` | cross-check | "visits.csv line {n}: duplicate laneSequence {x}." |
| L29 | WAITING visit with staff or `completedAt` | cross-check | "visits.csv line {n}: a WAITING visit must not have an assignedStaffId or a completedAt." |
| L30 | ASSIGNED visit without staff, or with `completedAt` | cross-check | "visits.csv line {n}: an ASSIGNED visit must have an assignedStaffId and no completedAt." |
| L31 | COMPLETED visit without staff or `completedAt` | cross-check | "visits.csv line {n}: a COMPLETED visit must have an assignedStaffId and a completedAt." |
| L32 | Visit names an unknown staff member | cross-check | "visits.csv line {n}: assignedStaffId {id} does not exist in staff.csv." |
| L33 | Visit location not in layout | cross-check | "visits.csv line {n}: currentLocation {name} does not exist in layout.csv." |
| L34 | A lane holds more waiting visits than capacity | cross-check | "visits.csv: triage lane {level} has more than {capacity} waiting visits." |
| L35 | Stored `caseLoad` differs from recomputed workload | cross-check | "staff.csv line {n}: stored caseLoad {x} for staff {id} does not match the {y} assigned visits." |
| L36 | Duplicate `careSeq` | parse | "care_records.csv line {n}: duplicate careSeq {x}." |
| L37 | Care record names an unknown visit | cross-check | "care_records.csv line {n}: visitId {id} does not exist in visits.csv." |
| L38 | Care record patient differs from the visit's patient | cross-check | "care_records.csv line {n}: patientId {id} does not match visit {visitId}." |
| L39 | Care record on a WAITING visit | cross-check | "care_records.csv line {n}: visit {visitId} is WAITING and cannot have care records." |
| L40 | `performedBy` differs from the visit's staff | cross-check | "care_records.csv line {n}: performedBy {id} does not match the staff assigned to visit {visitId}." |

## 11. Undo and History Boundary

### 11.1 The rule

`undoNewestCare` removes exactly one thing: the globally newest care entry, and only when that entry's visit is ASSIGNED.

| Aspect | Behavior |
|---|---|
| Does | Pops the top of the hospital-wide stack. Removes the same record from the end of its visit's care list. |
| Does not | Change visit status, assignment, workload, location, lane order, or any other record. |
| Blocked when | The stack is empty (E24), or the newest entry belongs to a COMPLETED visit (E25). |
| Redo | Does not exist. A removed entry is gone. |

### 11.2 Why assignment and completion are not undone

- A correction must never leave status, assignment, and workload contradictory. Undoing an assignment would require moving a visit back into its lane at its old position and restoring a workload.
- Undoing completion would reopen a closed visit. The handout asks only for the newest history entry to be correctable.
- Blocking undo at a completed visit is the documented boundary. It keeps completed visits' history frozen and keeps the rule to one test per case.

### 11.3 Relationship to per-visit care lists

The hospital-wide stack is the master order. Each visit's `careRecords` holds the same record objects in the same relative order. Because the popped record is the globally newest, it is also the last element of its visit's list, so removal is O(1) with an `ArrayList`. Invariant I5 states this and the test helper checks it.

### 11.4 What the GUI must display

- The History & Persistence tab lists the log newest first, with the top row marked "TOP".
- A permanent label beside the Remove Newest Care Entry button: "Removes only the newest entry. It does not change staff assignment, visit status, or workload."
- After success, the status bar shows S05, whose text states the report wording.
- Errors E24 and E25 appear in the status bar.

### 11.5 Language for the report

Use this sentence verbatim in the report and the status bar: "This removes a fictional log entry; it does not reverse real care."

## 12. GUI Specification

### 12.1 Shared frame

- `MainFrame` (title: "Hospital Operations and Navigation System (Educational Simulation)") holds a `JTabbedPane` with six tabs and a `StatusBar` (`JLabel`) at the bottom.
- Success text is dark green. Error text is dark red. One message at a time.
- Every GUI-triggered service call runs on the Swing event thread. Calls are in-memory and fast, so no `SwingWorker`.
- After any successful command, `MainFrame.refreshAll()` re-queries every panel through the service.
- **Invariant for every tab:** no business logic lives in the GUI. The GUI never parses numbers, compares IDs, sorts, filters, counts, or decides the next patient. It only passes typed text to the service and formats the returned DTOs. The sole exception is prefilling timestamp fields with the current time in `yyyy-MM-dd HH:mm`.

### 12.2 Intake tab

| Item | Specification |
|---|---|
| Purpose | Register a patient and a visit |
| Layout | Form grid at the top (label left, field right), button row below |
| Widgets | `JTextField` for Patient ID, First name, Last name, Age, Chief complaint, Arrival time (prefilled); `JComboBox` for Triage level with items 1–4; `JButton` Register; `JButton` Clear |

| Action | Service call | Success | Errors |
|---|---|---|---|
| Register | `registerPatient(new PatientForm(...))` | S01; clear all fields except Arrival time, which is re-prefilled | E01–E12 (fields stay as typed) |
| Clear | none | fields reset | none |

### 12.3 Waiting Room tab

| Item | Specification |
|---|---|
| Purpose | Show the four lanes and who is next |
| Layout | A 2×2 grid of titled panels ("Lane 1 (most urgent)" to "Lane 4 (least urgent)"), each holding a `JTable`; a "next" label above the grid; Refresh button below |
| Table columns | Position, Visit ID, Patient ID, Name, Chief Complaint, Arrival |

| Action | Service call | Success | Errors |
|---|---|---|---|
| Refresh (also automatic) | `getLane(1..4)`, `peekNext()` | The label shows S15 | E15 shown in the label when empty |

### 12.4 Search tab

| Item | Specification |
|---|---|
| Purpose | Look up a patient by ID |
| Layout | Search field and button on a top row; large read-only `JTextArea` below |
| Widgets | `JTextField`, `JButton` Search, `JTextArea` |

| Action | Service call | Success | Errors |
|---|---|---|---|
| Search | `findPatient(text)` | S02; text area shows demographics, the visit (status, triage, staff, location), and care records oldest first | E13, E14 (text area cleared) |

### 12.5 Staff & Care tab

| Item | Specification |
|---|---|
| Purpose | Assign staff, record care, complete visits |
| Layout | Top: roster `JTable` (Staff ID, Name, Seniority, Workload) on the left, assignment panel on the right. Bottom: care form row. |
| Widgets | `JComboBox` of `Seniority` values; `JButton` Assign Next Patient; `JComboBox` of ASSIGNED visits; `JTextField` Description; `JTextField` Timestamp (prefilled); `JButton` Record Care; `JButton` Complete Visit |

| Action | Service call | Success | Errors |
|---|---|---|---|
| Assign Next Patient | `assignNext(selectedSeniority)` | S03 | E16, E15, E17 |
| Record Care | `recordCare(visitId, description, timestamp)` | S04; clear Description | E18, E19, E22, E23, E20, E09, E21 |
| Complete Visit | `completeVisit(visitId, timestamp)` | S06 | E18, E19, E26, E27, E28 |

### 12.6 Navigation tab

| Item | Specification |
|---|---|
| Purpose | Display a route and move a visit |
| Layout | Left column of selectors, right side a read-only `JTextArea` for the route |
| Widgets | `JComboBox` Visit (WAITING and ASSIGNED visits); `JComboBox` Start; `JComboBox` Destination; `JButton` Use Visit Location; `JButton` Find Route; `JButton` Move Visit Here; `JTextArea` |

| Action | Service call | Success | Errors |
|---|---|---|---|
| Use Visit Location | `getVisit(visitId)`, then set Start to `currentLocation` | none | E18, E19 |
| Find Route | `findRoute(start, destination)` | S07, S08, or S09 shown in the text area and the status bar | E29, E30 |
| Move Visit Here | `moveVisit(visitId, destination)` | S10 | E18, E19, E36, E30, E31 |

### 12.7 History & Persistence tab

| Item | Specification |
|---|---|
| Purpose | Show and correct the hospital-wide log; save and load |
| Layout | Log `JTable` (Care Seq, Visit ID, Patient ID, Description, Timestamp, Staff, with the top row labelled TOP) above a button row; boundary label beneath |
| Widgets | `JTable`; `JButton` Remove Newest Care Entry; `JButton` Save; `JButton` Load Saved; `JButton` Load Sample Data; boundary `JLabel` (text per §11.4) |

| Action | Service call | Success | Errors |
|---|---|---|---|
| Remove Newest Care Entry | `undoNewestCare()` | S05 | E24, E25 |
| Save | `saveAll()` | S11 | E32 |
| Load Saved | `loadSaved()` | S12 | E33, L01–L40 |
| Load Sample Data | `loadSample()` | S13 | L01–L40 |

Log refresh uses `getCareLog(100)`.

### 12.8 Startup behavior

`HospitalApp` constructs the service with `data/live` and `data/sample`, then runs `hasSavedData()`. If true, call `loadSaved()`. Otherwise call `loadSample()`. If a load throws, show the message in a `JOptionPane` error dialog, then call `loadSample()` so the application is usable. No other dialogs appear anywhere.

## 13. Validation and Error Matrix

### 13.1 Errors

| ID | Trigger | Where detected | Exact message shown to user | State effect |
|---|---|---|---|---|
| E01 | Blank patient ID | service | "Patient ID is required." | none |
| E02 | ID not `P` + 5 digits (after trim and uppercase) | service | "Patient ID must be the letter P followed by 5 digits (example: P00001)." | none |
| E03 | Blank first name | service | "First name is required." | none |
| E04 | Blank last name | service | "Last name is required." | none |
| E05 | Age not a whole number or outside 0–120 | service | "Age must be a whole number from 0 to 120." | none |
| E06 | Blank chief complaint | service | "Chief complaint is required." | none |
| E07 | Triage level not a whole number 1–4 (also `getLane`) | service | "Triage level must be a whole number from 1 to 4." | none |
| E08 | Arrival time not a strictly valid `yyyy-MM-dd HH:mm` (rejects dates such as 2026-02-30) | service | "Arrival time must use the format yyyy-MM-dd HH:mm." | none |
| E09 | Comma or line break in a name, complaint, or description | service | "Text fields must not contain commas or line breaks." | none |
| E10 | Patient ID already registered | service | "Patient ID {patientId} is already registered." | none |
| E11 | Target lane at capacity | service | "Triage lane {level} is full." | none |
| E12 | Layout lacks `Entrance` (no layout loaded) | service | "The hospital layout must contain a location named Entrance." | none |
| E13 | Blank search text | service | "Enter a patient ID to search." | none |
| E14 | No patient with that ID | service | "No patient found with ID {patientId}." | none |
| E15 | Waiting room empty (`peekNext`, `assignNext`) | service | "The waiting room is empty." | none |
| E16 | `assignNext` called with no seniority | service | "A minimum seniority is required." | none |
| E17 | No staff member at or above the minimum | service | "No staff member with seniority {minimum} or higher is available. The patient remains in the waiting room." | none; visit stays at the lane front and loads are unchanged |
| E18 | No visit selected (blank ID) | service | "Select a visit first." | none |
| E19 | Unknown visit ID | service | "Visit {visitId} was not found." | none |
| E20 | Blank care description | service | "Care description is required." | none |
| E21 | Care timestamp invalid | service | "Care timestamp must use the format yyyy-MM-dd HH:mm." | none |
| E22 | Care on a WAITING visit | service | "Care cannot be recorded for visit {visitId} because no staff member is assigned." | none |
| E23 | Care on a COMPLETED visit | service | "Care cannot be recorded for visit {visitId} because it is already completed." | none |
| E24 | Undo with an empty stack | service | "There are no care entries to remove." | none |
| E25 | Undo when the newest entry's visit is COMPLETED | service | "The newest care entry belongs to completed visit {visitId} and cannot be removed." | none |
| E26 | Complete a WAITING visit | service | "Visit {visitId} cannot be completed because it has not been assigned to staff." | none |
| E27 | Complete a COMPLETED visit | service | "Visit {visitId} is already completed." | none; load, status, `completedAt` unchanged |
| E28 | Completion timestamp invalid | service | "Completion timestamp must use the format yyyy-MM-dd HH:mm." | none |
| E29 | Route start or destination not selected | service | "Select a start location and a destination." | none |
| E30 | Unknown location name (route, move, graph, layout rows) | service, graph | "Unknown location: {name}." | none |
| E31 | Move a COMPLETED visit | service | "Visit {visitId} cannot be moved because it is already completed." | none |
| E32 | Save I/O failure | service, persistence | "Save failed: {detail}" | memory unchanged; temp files removed |
| E33 | `loadSaved` with no saved files | service | "No saved data found in {dir}." | none |
| E34 | `listVisits` with a null status | service | "A visit status is required." | none |
| E35 | `getCareLog` limit below 1 | service | "Limit must be at least 1." | none |
| E36 | Move with no destination | service | "Select a destination." | none |
| G02 | Blank location name | graph | "Location name is required." | none |
| G03 | Duplicate location | graph | "Duplicate location: {name}." | none |
| G04 | Edge weight outside 1–10000 | graph | "Edge weight must be a whole number from 1 to 10000." | none |
| G05 | Self-loop | graph | "A location cannot connect to itself." | none |
| G06 | Duplicate edge | graph | "Duplicate connection between {a} and {b}." | none |
| R-S09 | Route unreachable (result, not an error) | graph | "No route exists from {start} to {end}." | none |
| R-S08 | Route start equals destination (result) | graph | "You are already at {name}. Total weight: 0." | none |
| L01–L40 | Any file corruption case | loader | See §10.4 | none; current state is kept |
| IS | Illegal `Visit` transition (programming error) | model | `IllegalStateException`, not user-visible | none |

### 13.2 Success messages

| ID | Event | Exact message |
|---|---|---|
| S01 | Register | "Registered patient {patientId} as visit {visitId} in triage lane {level}." |
| S02 | Search | "Found patient {patientId}." |
| S03 | Assign | "Assigned {staffName} ({staffId}) to visit {visitId} for patient {patientId}. Workload is now {load}." |
| S04 | Record care | "Recorded care entry {careSeq} for visit {visitId}." |
| S05 | Undo | "Removed log entry {careSeq} for visit {visitId}. This removes a fictional log entry; it does not reverse real care. Assignment, status, and workload are unchanged." |
| S06 | Complete | "Completed visit {visitId}. {staffName} workload is now {load}." |
| S07 | Route found | "Route found: {location → location → location}. Total weight: {weight}." |
| S08 | Route same place | "You are already at {name}. Total weight: 0." |
| S09 | Route none | "No route exists from {start} to {end}." |
| S10 | Move | "Moved visit {visitId} to {destination}." |
| S11 | Save | "Saved 5 files to {dir}." |
| S12 | Load saved | "Loaded saved data from {dir}." |
| S13 | Load sample | "Loaded sample data from {dir}." |
| S15 | Next label | "Next to be served: visit {visitId} (patient {patientId}, lane {level})." |

## 14. Testing Plan

### 14.1 Rules

Tests use JUnit 5. Every test is deterministic: no `Thread.sleep`, no real clock, no timing assertions, no network. Timestamps are string literals passed as parameters. The only random source is one `Random` with a fixed seed (226) in `DijkstraRouterTest`. File tests use `@TempDir`. The helper `TestSupport` (not a test class) builds services from the sample directory and implements `assertConsistent` for invariants I1–I9 (§5.8). Call it after every service command in the integrated tests.

### 14.2 Test classes

| Class | What it proves | Key scenarios | Rubric line |
|---|---|---|---|
| `LinkedQueueTest` | FIFO behavior and Week 3 contracts | Enqueue and dequeue order; empty dequeue returns null; null enqueue throws; last removal resets front and rear; iterator order; `recursiveSize` equals `size` | R3 |
| `LinkedStackTest` | LIFO behavior | Push, pop, peek; empty pop returns null; null push throws; iterator is top first; `toString` | R3 |
| `PatientRegistryTest` | Array plus map stay identical | Growth beyond 10 by doubling; duplicate rejected; map result equals `findLinear` for 50 IDs; remove and update keep both in sync; defensive copy | R3 |
| `PatientSearchTest` | Week 2 search agreement | Linear, binary, and exponential agree with the map on a sorted 50-patient array; not-found; binary requires sorted input | R3 |
| `EmergencyWaitingRoomTest` | Priority and FIFO | Lane 1 before lane 4; two lane-1 visits in arrival order; `peekNext` does not mutate; full lane returns false and changes nothing; invalid level returns false | R2, R3 |
| `StaffRosterTest` | Deterministic selection | Qualification; lowest load; tie across tiers goes to the lower seniority; tie within a tier goes to the lower staff ID; no qualifying staff throws; `assignTo`; release floor at 0 | R2, R3 |
| `TreatmentHistoryTest` | Stack contract | Add, peek, undo, newest-first list, empty undo returns null | R3 |
| `HospitalGraphTest` | Graph model | Undirected symmetry; counts; insertion order; every G01–G06 case | R1 |
| `DijkstraRouterTest` | Routing | Entrance→Radiology = 18 with the exact path; Waiting Room→Radiology = 12; unreachable; start equals end; unknown start and end; equal-cost tie (Entrance→Laboratory = 22 via Pharmacy); single-vertex graph; seeded random 7-vertex graphs checked against an exhaustive-search oracle inside the test | R1 |
| `LayoutLoaderTest` | Data-driven layout | Sample loads with 12 locations and 16 edges; L09–L16 rejected; a changed layout file changes routes with no recompilation; save-and-load graph equality | R1, R4 |
| `VisitLifecycleTest` | Every transition in §5.6 | One test per row of the transition table | R2 |
| `HospitalServiceRegistrationTest` | Atomic registration | One scenario per E01–E12; after each failure the registry, lanes, and counters are unchanged and the next success gets the expected visit ID | R2, R5 |
| `HospitalServiceSearchTest` | Search behavior | Found; not found; blank; case-insensitive | R2 |
| `HospitalServiceAssignmentTest` | Assign rules | Priority order; peek-then-dequeue; unavailable staff leaves the visit at the front and loads unchanged; empty room; missing minimum | R2 |
| `HospitalServiceCareTest` | Care and undo | Two records leave workload at 1; failures E18–E23; undo success; undo on empty; undo blocked after completion; undo leaves status, assignment, and workload unchanged | R2 |
| `HospitalServiceCompletionTest` | Exactly-once release | Load drops by one; second call throws E27; waiting visit E26; unknown E19 | R2 |
| `HospitalServiceRoutingTest` | Route and move | Route result; unreachable result; unknown location; move updates location; completed visit move rejected | R1, R2 |
| `CsvStoreRoundTripTest` | Persistence fidelity | Save, load, save again gives byte-identical files; FIFO order restored; stack order restored; workload recomputed; counters recomputed; empty-file load | R4 |
| `LoaderIntegrityTest` | Loader rejection | Parameterized over L01–L40; each fixture throws the exact §10.4 message; live state unchanged after a failed load | R4, R5 |
| `ArchitectureTest` | GUI separation | No file under `gui` imports `structures`, `graph`, or `persistence`, or any `model` class other than `Seniority` and `VisitStatus` | R5, R6 |
| `EndToEndJourneyTest` | The integrated journey | See §14.3 | R2, R4, R5 |

### 14.3 Mandatory end-to-end scenario

Build the seed directory first. Copy `layout.csv` from the sample. Write header-only `patients.csv`, `visits.csv`, and `care_records.csv`. Write a `staff.csv` with 00001 TECH, 00002 NURSE, 00003 RESIDENT, all with `caseLoad` 0.

1. Create a service on the seed directory and call `loadSample()`.
2. Register three patients: P00001 at triage 3, then P00002 at triage 1, then P00003 at triage 1. Call `assertConsistent` after each.
3. Prove FIFO: assert lane 1 lists V00002 then V00003, lane 3 lists V00001, and `peekNext` is V00002.
4. Call `assignNext(NURSE)`. Assert staff 00002 is chosen (tie at load 0 with 00003 goes to the lower seniority), V00002 is ASSIGNED, and lane 1 now lists only V00003.
5. Record two care entries for V00002 with fixed timestamps. Assert `careSeq` 1 and 2.
6. Assert workload of 00002 is 1, not 2 (incremented once).
7. Call `findRoute("Entrance", "Radiology")`. Assert path Entrance → Waiting Room → Triage → Elevator Lobby → Radiology and weight 18.
8. Call `completeVisit("V00002", ...)`. Assert workload of 00002 is 0 (decremented once) and the status is COMPLETED.
9. Call `completeVisit("V00002", ...)` again. Assert it throws "Visit V00002 is already completed." and that workload, `completedAt`, and status are unchanged.
10. Call `saveAll()` to a temp directory.
11. Create a second service on that directory and call `loadSaved()`.
12. Assert state equality: both services return identical results for `getLane` on all four lanes, `listVisits` for all three statuses, `listStaff`, `getCareLog(100)`, `listLocations`, and the Entrance→Radiology route, and a third save from the second service is byte-identical to the first save.

## 15. Sample Data

Header rows and values are exact. Ship these as `data/sample/*.csv`.

### 15.1 patients.csv (8 data rows)

Header: `patientId,firstName,lastName,age`

| patientId | firstName | lastName | age |
|---|---|---|---|
| P00001 | Maya | Lindgren | 34 |
| P00002 | Jonas | Okafor | 61 |
| P00003 | Elena | Petrova | 7 |
| P00004 | Carlos | Mendes | 45 |
| P00005 | Aisha | Rahman | 29 |
| P00006 | Henry | Walsh | 78 |
| P00007 | Sofia | Marino | 52 |
| P00008 | Liam | Chen | 19 |

### 15.2 staff.csv (5 data rows)

Header: `staffId,name,seniority,caseLoad`

| staffId | name | seniority | caseLoad |
|---|---|---|---|
| 00001 | Tom Reyes | TECH | 0 |
| 00002 | Nina Park | NURSE | 0 |
| 00003 | Omar Diaz | NURSE | 1 |
| 00004 | Rita Shah | RESIDENT | 1 |
| 00005 | Alan Cho | RESIDENT | 0 |

There is deliberately no ATTENDING, so the unavailable-staff case can be shown with a minimum of ATTENDING.

### 15.3 visits.csv (8 data rows)

Header: `visitId,patientId,chiefComplaint,triageLevel,arrivalTime,status,laneSequence,assignedStaffId,currentLocation,completedAt`

| visitId | patientId | chiefComplaint | triageLevel | arrivalTime | status | laneSequence | assignedStaffId | currentLocation | completedAt |
|---|---|---|---|---|---|---|---|---|---|
| V00001 | P00001 | Sprained ankle | 4 | 2026-11-18 08:05 | COMPLETED | 1 | 00002 | Pharmacy | 2026-11-18 08:50 |
| V00002 | P00002 | Chest tightness | 2 | 2026-11-18 08:20 | ASSIGNED | 2 | 00004 | Triage | (empty) |
| V00003 | P00003 | High fever | 2 | 2026-11-18 08:35 | WAITING | 3 | (empty) | Waiting Room | (empty) |
| V00004 | P00004 | Deep laceration | 1 | 2026-11-18 08:40 | WAITING | 4 | (empty) | Waiting Room | (empty) |
| V00005 | P00005 | Migraine | 3 | 2026-11-18 08:45 | WAITING | 5 | (empty) | Waiting Room | (empty) |
| V00006 | P00006 | Dizziness | 3 | 2026-11-18 08:50 | WAITING | 6 | (empty) | Waiting Room | (empty) |
| V00007 | P00007 | Mild rash | 4 | 2026-11-18 08:55 | WAITING | 7 | (empty) | Entrance | (empty) |
| V00008 | P00008 | Wrist pain | 3 | 2026-11-18 09:00 | ASSIGNED | 8 | 00003 | Radiology | (empty) |

In the file, "(empty)" is a truly empty field (two adjacent commas), not the text.

### 15.4 care_records.csv (4 data rows)

Header: `careSeq,visitId,patientId,description,timestamp,performedBy`

| careSeq | visitId | patientId | description | timestamp | performedBy |
|---|---|---|---|---|---|
| 1 | V00001 | P00001 | Ankle splint applied | 2026-11-18 08:10 | 00002 |
| 2 | V00002 | P00002 | Vital signs check | 2026-11-18 08:25 | 00004 |
| 3 | V00002 | P00002 | ECG recorded | 2026-11-18 08:40 | 00004 |
| 4 | V00008 | P00008 | Wrist splint applied | 2026-11-18 09:05 | 00003 |

### 15.5 layout.csv (28 data rows: 12 LOCATION, 16 EDGE)

Header: `recordType,locationA,locationB,weight`

| recordType | locationA | locationB | weight |
|---|---|---|---|
| LOCATION | Entrance | (empty) | (empty) |
| LOCATION | Registration | (empty) | (empty) |
| LOCATION | Waiting Room | (empty) | (empty) |
| LOCATION | Triage | (empty) | (empty) |
| LOCATION | Treatment Room 1 | (empty) | (empty) |
| LOCATION | Treatment Room 2 | (empty) | (empty) |
| LOCATION | Radiology | (empty) | (empty) |
| LOCATION | Laboratory | (empty) | (empty) |
| LOCATION | Pharmacy | (empty) | (empty) |
| LOCATION | Elevator Lobby | (empty) | (empty) |
| LOCATION | Cafeteria | (empty) | (empty) |
| LOCATION | Storage Annex | (empty) | (empty) |
| EDGE | Entrance | Registration | 4 |
| EDGE | Entrance | Waiting Room | 6 |
| EDGE | Registration | Waiting Room | 3 |
| EDGE | Registration | Triage | 10 |
| EDGE | Waiting Room | Triage | 5 |
| EDGE | Triage | Treatment Room 1 | 4 |
| EDGE | Triage | Treatment Room 2 | 6 |
| EDGE | Treatment Room 1 | Radiology | 7 |
| EDGE | Treatment Room 2 | Radiology | 3 |
| EDGE | Treatment Room 2 | Laboratory | 5 |
| EDGE | Triage | Elevator Lobby | 3 |
| EDGE | Elevator Lobby | Radiology | 4 |
| EDGE | Elevator Lobby | Pharmacy | 8 |
| EDGE | Laboratory | Pharmacy | 6 |
| EDGE | Entrance | Cafeteria | 9 |
| EDGE | Cafeteria | Pharmacy | 7 |

### 15.6 Scenario coverage

| Scenario | Rows that exercise it |
|---|---|
| Two same-level waiting visits | V00005 and V00006 (lane 3); with the demo's new lane-1 registrations |
| Priority across lanes | V00004 (lane 1) before V00003 (lane 2) before V00005 (lane 3) |
| Seniority tie-break (NURSE minimum) | Nina (NURSE, 0) beats Alan (RESIDENT, 0) |
| Staff ID tie-break | Omar vs. Nina would tie at equal load, so Nina (00002) wins on the lower ID |
| Workload from ASSIGNED visits | Omar 1 (V00008), Rita 1 (V00002) |
| Completed visit with care | V00001 and care 1 |
| Unavailable staff | Minimum ATTENDING; no such staff in `staff.csv` |
| Multi-route pair | Entrance to Radiology (18, 20, 22) |
| Equal-cost routes | Entrance to Laboratory (22 either way) |
| Disconnected location | Storage Annex |
| Care stack order | `careSeq` 1 to 4; top is 4 (V00008, ASSIGNED, so undo is allowed) |

## 16. Build, Run, and Demo

### 16.1 Tooling

| Item | Decision |
|---|---|
| Build tool | Maven 3.9 or newer |
| Java | 17 (set `maven.compiler.release` to 17) |
| Group, artifact, version | `edu.csc226`, `hospital-system`, `1.0.0` |
| Dependencies | JUnit Jupiter 5.10.2 (test scope only); nothing else |
| Plugins | `maven-surefire-plugin` 3.2.5; `maven-jar-plugin` 3.3.0 with main class `hospital.app.HospitalApp` |
| Encoding | `project.build.sourceEncoding` UTF-8; all file I/O uses UTF-8 explicitly |

### 16.2 Commands

Run all commands from the repository root. The application resolves `data/live` and `data/sample` relative to that folder.

| Purpose | Command |
|---|---|
| Check tools | `java -version` and `mvn -version` |
| Run tests | `mvn -q clean test` |
| Build jar | `mvn -q clean package` |
| Run application | `java -jar target/hospital-system-1.0.0.jar` |
| Reset saved state | Delete the `data/live` folder |

### 16.3 Demo script (target 4 minutes 30 seconds, then a 20-second closing)

Start from a fresh clone with no `data/live`. The demo matches the handout's Required Demonstration Scenario.

| Step | What to click | Expected on-screen message | Rubric line |
|---|---|---|---|
| 1 | Launch the jar; open Staff & Care | "Loaded sample data from data/sample." Roster shows Omar 1, Rita 1, others 0. | R4, R6 |
| 2 | Intake: register P00009 Priya Nair, 38, "Minor burn", triage 1, `2026-11-18 10:00`; P00010 Marcus Bell, 55, "Chest pain", triage 1, `2026-11-18 10:05`; P00011 Ivy Stone, 23, "Sore throat", triage 3, `2026-11-18 10:10` | "Registered patient P00009 as visit V00009 in triage lane 1." Then the same for P00010 as V00010 in lane 1 and P00011 as V00011 in lane 3. | R2 |
| 3 | Register P00009 again | "Patient ID P00009 is already registered." | R2, R5 |
| 4 | Waiting Room tab | Lane 1 shows V00004, V00009, V00010 (FIFO); lane 2 V00003; lane 3 V00005, V00006, V00011; lane 4 V00007. Label: "Next to be served: visit V00004 (patient P00004, lane 1)." | R2, R3 |
| 5 | Search: P00010, then P99999 | "Found patient P00010." then "No patient found with ID P99999." | R2, R3 |
| 6 | Staff & Care: minimum NURSE, Assign Next Patient | "Assigned Nina Park (00002) to visit V00004 for patient P00004. Workload is now 1." | R2, R3 |
| 7 | Record Care twice for V00004 ("Pressure dressing applied", then "Wound cleaned") | "Recorded care entry 5 for visit V00004." and "Recorded care entry 6 for visit V00004." Nina's workload stays 1. | R2 |
| 8 | Navigation: choose V00004, Use Visit Location, destination Radiology, Find Route, then Move Visit Here | "Route found: Waiting Room → Triage → Elevator Lobby → Radiology. Total weight: 12." then "Moved visit V00004 to Radiology." | R1, R2 |
| 9 | Staff & Care: Complete Visit for V00004 | "Completed visit V00004. Nina Park workload is now 0." | R2 |
| 10 | History & Persistence: Remove Newest Care Entry | "The newest care entry belongs to completed visit V00004 and cannot be removed." (the undo boundary) | R2, R3 |
| 11 | Click Save; close the window; relaunch the jar | "Saved 5 files to data/live." After relaunch: "Loaded saved data from data/live." Waiting Room order, Nina's workload 0, and the history log match the pre-close state. | R4 |
| 12 | Staff & Care: minimum ATTENDING, Assign Next Patient | "No staff member with seniority ATTENDING or higher is available. The patient remains in the waiting room." | R2 |
| 13 | Navigation: Entrance to Storage Annex, Find Route | "No route exists from Entrance to Storage Annex." | R1 |
| 14 | Narrate (no click): one significant technical challenge and its solution | none | R7 |

## 17. Report Skeleton

`docs/REPORT.md` uses these headings in this order.

| Heading | One-line guidance |
|---|---|
| Title and Team Roster | Every member's full name and contribution summary. |
| Application Description, Intended User, Scope | Reuse the §1.3 scope statement verbatim. |
| Setup and Run Instructions | Java 17, Maven 3.9, and the exact commands from §16.2. |
| User Guide | One screenshot per tab, following the §16.3 order. |
| Architecture Overview | Package diagram from §4 and the entity relationships from §5. |
| Domain Model and Data Relationships | Patient, Visit, lanes, roster, care records, and persistence links. |
| Data-Structure Analysis | One row per structure: operations, why it fits, alternative considered, Big-O with assumptions. |
| Hospital Graph and Dijkstra | Model decisions, tie-break rule, edge-case matrix, complexity derivation. |
| Patient Lookup and Week 2 | Why `HashMap`; preconditions for binary search; update cost; memory trade-off; link to `PatientSearchTest`. |
| Persistence Design | Five files, load strategy, `laneSequence`, `careSeq`, recomputed workload. |
| Undo and History Boundary | The §11 rule and the exact report sentence. |
| Testing Evidence | The §14 table plus the final `mvn -q clean test` summary. |
| Complexity Summary | Cover lookup, enqueue and dequeue, staff selection, graph storage, and Dijkstra. |
| Challenges and Solutions | Include the one challenge used in the video. |
| Known Limitations | Condense §20. |
| Team Contributions | One paragraph per member, written as shared ownership. |
| Future Improvements | Copy §20.3. |
| Rubric Cross-Reference | One row per R1–R7 with file and test links. |

Every Big-O claim must state its assumptions in the same sentence or table cell (for example, "expected O(1), assuming `String.hashCode` spreads patient IDs"). Every rubric line must be cross-referenced in the final section by name and ID.

## 18. Milestones and Work Split

### 18.1 Plan

Dates are the handout's proposed dates, which the instructor has not confirmed. The first milestone is dated before today (Nov 18). Nov 26 is Thanksgiving Day in the US, so plan to finish the prototype by Nov 25 and ask the instructor to confirm.

| Window | Handout milestone | Deliverable | Tasks | Owner |
|---|---|---|---|---|
| Today (Nov 18) | Research and mockup (proposed Nov 17, already past) | Scope, mockups, code organization, persistence plan, sample graph, roster, risks, and sources | Submit now using §4, §7, §12, §15.5 as the mockup content. Do your own research on public patient-flow dashboards and cite only sources you actually used; this document is not a substitute for that research. | All |
| Week 1 (Nov 18–25) | GUI and graph prototype (Nov 26) | Working GUI shell, Intake and Waiting Room tabs, graph loading from `layout.csv`, evidence the sample loads | Package moves (§4.3); `Visit` and `VisitStatus`; waiting room adapted; `HospitalGraph`; layout loader; `MainFrame`, Intake, and Waiting Room panels; first tests | A: graph and layout; B: model, structures, Intake and Waiting Room; C: Maven setup, `ArchitectureTest`, test scaffolding, screenshots |
| Week 2 (Nov 27–Dec 5) | Functional prototype (Dec 5) | Dijkstra routing and most of the workflow | `DijkstraRouter` with tests; `HospitalService` commands; Search, Staff & Care, Navigation panels; `CsvStore` save and load | A: router and Navigation; B: service commands and Staff & Care; C: persistence and Search tab |
| Week 3 (Dec 6–11) | Final application and report (Dec 11, 11:59 p.m.) | All §21 boxes ticked | `LoaderIntegrityTest` (L01–L40), `EndToEndJourneyTest`, History & Persistence tab, report, README, contribution log | A: report sections for R1, R3; B: R2; C: R4, R5, R7, final run-through |
| Dec 12 | Final video (11:59 p.m.) | 3–5 minute recording | Rehearse §16.3 once, record in one take, include a 20-second challenge story | All |

With two members, B absorbs C's persistence and Search tab tasks and A absorbs the testing scaffolding and report assembly.

### 18.2 Shared ownership

Each member owns a primary area but reviews the other areas through pull requests, and every member must be able to explain the workflow, the data structures, the persistence design, and the testing strategy. Rotate the "integration owner" each week so each person runs the whole §16.3 demo on a clean clone at least once. If a feature works only in one person's branch, it is not done.

## 19. Decisions Log

| # | Decision | Alternatives considered | Rationale | Reversibility |
|---|---|---|---|---|
| D1 | Swing GUI | JavaFX | Ships with the JDK, so there is no extra dependency or module setup. | Hard; the GUI would be rewritten, but the service layer is unaffected |
| D2 | Maven | Gradle | The existing `src/main/java` layout already matches Maven, and the team needs one build file only. | Easy |
| D3 | Java 17 | Java 21 | The oldest widely installed LTS that supports everything used. | Easy |
| D4 | Service facade with DTOs and a checked `ServiceException` | GUI calling structures directly; unchecked exceptions | Enforces P1 and P5; a checked exception makes the GUI handle every failure. | Medium |
| D5 | `HashMap` for patient lookup | Linear scan; binary search on a sorted array | O(1) expected, no sort precondition, no update cost; the Week 2 algorithms stay as oracles and report material. | Easy |
| D6 | `Visit` as its own entity; lanes hold `Visit` | Keep `Patient` in lanes | The handout requires visits with status, staff, and care. | Hard |
| D7 | Complaint, triage, and arrival live on `Visit` | Keep them on `Patient` | They differ per visit and would duplicate state. | Medium |
| D8 | Undirected graph, integer weights 1–10000, no parallel edges | Directed; double weights | The handout allows undirected; integers avoid floating-point ties and overflow. | Easy |
| D9 | Router tie-break: settle by (distance, vertex index), update only on strict improvement | Last-found wins; sorted-name order | Fully deterministic and testable. | Easy |
| D10 | Lazy deletion in the `PriorityQueue` | Decrease-key via custom heap | The built-in queue is permitted, and the complexity stays O((V + E) log V). | Easy |
| D11 | CSV without quoting; commas banned in text | RFC 4180 quoting | Keeps the parser to a column-count split, and the service rejects commas up front. | Medium |
| D12 | One `layout.csv` with `recordType` | Two files (locations and edges) | Keeps the five-file total and still represents isolated locations. | Easy |
| D13 | FIFO by `laneSequence` (registration order), not by arrival timestamp | Sort by arrival time | The typed arrival time can be out of order; registration order is the true queue order. | Medium |
| D14 | `careSeq` global integer for stack order | File row order | Explicit, validated, and independent of row order. | Easy |
| D15 | `caseLoad` stored but recomputed and verified on load | Trust the stored value; omit the column | Satisfies "not trusted" and catches corruption. | Easy |
| D16 | Parse, validate, swap | Mutate live state while loading | A failed load can never half-replace state. | Hard |
| D17 | Undo only for the newest entry and only on ASSIGNED visits | Undo any entry; undo assignment | Keeps state consistent; matches the handout. | Medium |
| D18 | Remove `StaffRoster`'s own history, `assignTreatment`, and `undoLastAssignment` | Keep them alongside the new history | They charge workload per treatment and release on undo, which contradicts the final rules. | Medium |
| D19 | Peek, assign staff, then dequeue | Dequeue first, then assign | An unavailable-staff failure would lose the patient. | Hard |
| D20 | Timestamps are string parameters; no clock in core code | `Clock` injection | Simplest way to get determinism. | Easy |
| D21 | Sample roster has no ATTENDING | Add one and cap workload | Demonstrates the unavailable-staff case with no new rules. | Easy |
| D22 | Startup loads saved data if present, otherwise the sample | Always load the sample | The restart demo works with no extra clicks. | Easy |
| D23 | One status bar, no modal dialogs except startup load failure | Dialogs per error | Messages stay visible and screenshot-friendly. | Easy |
| D24 | One package tree under `hospital.*` | Keep the four Week packages | The GUI-isolation rule is enforceable only with clear layers. | Medium |
| D25 | Patient IDs are `P` + 5 digits, staff IDs 5 digits, visit IDs `V` + 5 digits | Free-form IDs | Matches the Week 2 and Week 4 formats and makes validation testable. | Easy |

## 20. Known Limitations and Anti-Goals

### 20.1 Deliberate exclusions

| Exclusion | Why it exists | Why it is safe for grading |
|---|---|---|
| No optional extensions | Handout marks them optional and the plan must be minimal | Rubric points are earned by required features |
| No concurrency or multi-user access | Single user, single thread | Not required; avoids synchronization bugs |
| No audit trail; undone entries are gone | A non-destructive audit is an optional extension | The handout asks only for a documented undo boundary |
| No persistence of undone entries; no redo | Only current state is saved | The restore requirement concerns current state |
| One visit per patient through the GUI | Registration rejects duplicate patient IDs per the handout | The model still allows many visits for later extension |
| No editing or deleting patients | Not in the required workflow | Fewer inconsistent states to test |
| No triage-level change after registration | Reclassification would move visits between lanes | Not required |
| No chronology checks across timestamps | Format is validated, ordering is not | Not required, and keeps the error matrix finite |
| Save is not fully atomic across five files | A failure during the final file moves can leave a mix | Stated here; the loader's integrity checks catch the resulting inconsistency |
| No authentication, accounts, or billing | The handout excludes them | Explicitly out of scope |

### 20.2 Anti-goals

Do not add a database, a web or JavaFX front end, a visual map, animations, third-party UI libraries, Lombok, or any code that decides clinical care.

### 20.3 Future improvements (out of scope for this submission)

The handout's optional extensions are the only candidates: visual map, closed hallways, accessible routes, treatment-room capacity, operations dashboard, previous visits, non-destructive audit trail, and search comparison.

## 21. Acceptance Checklist

Tick each box only when the named file or test exists and passes.

**R1 — Graph representation and shortest-path implementation (25 points)**
- [ ] Weighted adjacency-list graph: `graph/HospitalGraph.java`, `HospitalGraphTest`
- [ ] Layout loaded from file with 12 locations and 16 edges: `data/sample/layout.csv`, `LayoutLoaderTest`
- [ ] Student-written Dijkstra with route and total weight: `graph/DijkstraRouter.java`, `DijkstraRouterTest`
- [ ] Known shortest route with multiple paths (Entrance to Radiology = 18): `DijkstraRouterTest`
- [ ] Unreachable, start equals end, unknown location, invalid weight: `DijkstraRouterTest`, `HospitalGraphTest`
- [ ] Route available in the GUI: `gui/NavigationPanel.java`, demo steps 8 and 13

**R2 — Integrated patient workflow and state transitions (20 points)**
- [ ] Register with validation and no partial adds: `HospitalServiceRegistrationTest`
- [ ] Priority then FIFO from lanes: `EmergencyWaitingRoomTest`
- [ ] Search with a not-found message: `HospitalServiceSearchTest`
- [ ] Deterministic assignment and unavailable staff: `HospitalServiceAssignmentTest`, `StaffRosterTest`
- [ ] Care linked to the correct visit: `HospitalServiceCareTest`
- [ ] Complete once and release once: `HospitalServiceCompletionTest`
- [ ] Every Visit transition tested: `VisitLifecycleTest`
- [ ] Undo boundary documented and tested: `HospitalServiceCareTest`, §11

**R3 — Use and explanation of other data structures (15 points)**
- [ ] Custom linked queues in four lanes: `structures/EmergencyWaitingRoom.java`, `LinkedQueueTest`
- [ ] Hospital-wide linked stack: `structures/TreatmentHistory.java`, `LinkedStackTest`, `TreatmentHistoryTest`
- [ ] Tree-based roster: `structures/StaffRoster.java`, `StaffRosterTest`
- [ ] Patient lookup strategy and Week 2 link: `PatientRegistryTest`, `PatientSearchTest`
- [ ] Complexity table with assumptions: `docs/REPORT.md`

**R4 — Persistence and restoration (10 points)**
- [ ] Five CSV files with documented headers: `data/sample/*.csv`, §10.1
- [ ] Save and reload restores patients, visits, lane order, assignments, workloads, care history, layout: `CsvStoreRoundTripTest`
- [ ] Atomic load and every corruption case rejected: `LoaderIntegrityTest`
- [ ] Restart shown in the demo: step 11

**R5 — Automated testing and edge cases (15 points)**
- [ ] All 20 test classes in §14.2 exist and `mvn -q clean test` passes
- [ ] `TestSupport.assertConsistent` checks I1–I9 after service commands
- [ ] End-to-end journey with save and reload: `EndToEndJourneyTest`
- [ ] No `Thread.sleep`, no real clock in tests: code review

**R6 — GUI usability (5 points)**
- [ ] Six tabs and a shared status bar: `gui/MainFrame.java`
- [ ] GUI imports only `service` types: `ArchitectureTest`
- [ ] Errors and state visible without dialogs: demo steps 3, 10, 12, 13
- [ ] Screenshots for each tab: `docs/screenshots/`

**R7 — Report, demonstration, and team contributions (10 points)**
- [ ] `docs/REPORT.md` with every §17 heading
- [ ] README with setup and run instructions
- [ ] 3–5 minute video following §16.3
- [ ] Contribution log in the report, roster in every submission
- [ ] Scope statement (§1.3) present in the report and no clinical claims

*Footer: §21 Acceptance Checklist is the single source of truth for "done".*
