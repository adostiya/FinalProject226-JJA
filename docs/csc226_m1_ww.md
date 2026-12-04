# The Hospital Operations and Navigation System

## Intern Project, Phase 2: Team Setup, Working Skeleton, and GUI/Graph Prototype

| Item | Details |
| :--- | :--- |
| Team | Waukesha Whales (Abkadyr Dostiyar, Justin Cusimano, Jackson Woodbury) |
| Repository | [adostiya/FinalProject226-JJA](https://github.com/adostiya/FinalProject226-JJA) |
| Part 1 due (Setup and Working Skeleton) | November 25 |
| Part 2 due (GUI and Graph Prototype) | November 26 |
| Deliverable | Part 1: one PDF status report and a link to the team GitHub repository. Part 2: a working GUI and graph prototype with screenshots, run instructions, a team roster, and a short progress report. |
| Phase goal | Part 1: get everyone on the same repository, build, and structure. Part 2: demonstrate a working prototype with fictional data. |

## Overview

In Phase 1 the team wrote up what we plan to build. Phase 2 is about getting ready to build it together. By the end, all three team members should be working out of one shared repository, running the same Java project, following the same folder structure, and able to run a small working slice of the application before we start on the larger features.

Our working definition of done: a new teammate can clone the repository on a clean machine, follow the README, build and test the project, load the sample data, and see who owns and who reviews each upcoming feature. If it only runs on one person's laptop, it is not finished.

Phase 2 has two parts. Part 1 (due November 25) is the team setup: shared repository, prep research, environment, structure, workflow, roles, and a working skeleton. Part 2 (due November 26) is the GUI and graph prototype, built on the Part 1 foundation, showing patient intake, a waiting-room display, and a working graph loaded from fictional sample data.

### Part 1 deliverables (due November 25)

| # | Item | Minimum bar |
| :--- | :--- | :--- |
| 1 | Phase 1 decision review | Each design decision is marked keep, revise, or defer, with a reason. |
| 2 | Prep research | Existing modules are researched, logged, and each marked adopt, build, or defer. |
| 3 | Shared GitHub repository | All members have access and each has at least one identifiable contribution. |
| 4 | Development environment | Java and build versions, run commands, and common fixes are documented and not tied to one IDE. |
| 5 | Project structure | Packages, resources, tests, and ownership are visible in the repository. |
| 6 | Team workflow | Branch, commit, pull request, review, merge, and issue conventions are written down and have been used. |
| 7 | Working skeleton | The project compiles, launches, loads sample data, and passes baseline tests. |
| 8 | Roles and integration plan | Owners, reviewers, interfaces, handoff dates, and checkpoints are assigned. |
| 9 | Status report package | Repo link, screenshots, command output, progress notes, and updated risks. |

### Part 2 deliverable (due November 26): GUI and Graph Prototype

Submit a working GUI with fictional sample data, patient intake, a waiting-room display, a working graph representation, and evidence that the sample layout loads. The submission also includes screenshots, run instructions, a team roster, and a short progress report identifying completed and blocked work.

| # | Item | Minimum bar |
| :--- | :--- | :--- |
| 1 | Working GUI | Launches from the documented command and lets the user move between screens. |
| 2 | Fictional sample data | All patient, staff, and location data is fictional and loads from the repository. |
| 3 | Patient intake | A user can enter a new fictional patient through the GUI. |
| 4 | Waiting-room display | Waiting patients are shown in queue order and the display reflects new intake. |
| 5 | Graph representation | HospitalGraph holds locations and weighted connections. |
| 6 | Layout load evidence | The sample layout loads, and the app or test output reports the location and connection counts. |
| 7 | Screenshots and run instructions | Screenshots of each key screen, plus steps a teammate can follow to run the project. |
| 8 | Team roster and progress report | Names and roles, plus a short report listing completed and blocked work. |

---

## Part 1: Team Setup and Working Skeleton (Due November 25)

Sections 1 through 9 below make up Part 1. Finish them before moving on to the prototype in Part 2.

### 1. Review the Phase 1 Plan

Before anyone starts writing classes, sit down together with the Phase 1 document. Keep what still makes sense, fix what does not, and write down every change so the team is not quietly building different things.

- Add the final Phase 1 PDF to `docs/milestone-1/`, or link to it from the README.
- Review the four wireframes and pick the first workflow that will connect the GUI to the core logic.
- Compare the proposed package and class tree to what we will really build, and update it.
- Confirm the storage format, file names or tables, ID scheme, queue ordering approach, and graph layout format.
- Check the sample graph: at least 10 locations, 12 weighted positive connections, alternate routes, and one disconnected case.
- Turn the predicted shortest route from Phase 1 into a named automated test.
- Move each Phase 1 risk into GitHub Issues with an owner, a mitigation task, and a review date.

| Phase 1 decision | Keep / Revise / Defer | Reason or evidence |
| :--- | :--- | :--- |
| Required feature scope | Revise | Keep all core patient, waiting-room, staff, persistence, navigation, and reporting features. Change the visual floor map to a stretch goal; no visual-floor-map implementation is required for the milestone prototype. |
| Wireframe navigation flow | Keep | The implemented GUI uses a persistent tab bar for Waiting Room, Patient Intake, Staff & Care, Navigation, and History, consistent with the five-page prototype flow. |
| Package and class organization | Revise | Use the committed package layout (`Gui`, `patient_intake`, `medical_action_tracking`, `staff_assignment`, `triage_efficiency`, `persistence`, `service`, `structures`) rather than a hypothetical package tree. The package boundaries separate UI, domain models, custom structures, services, persistence, and tests. |
| Storage approach and IDs | Revise | Use CSV only for the committed hospital layout and SQLite via `sqlite-jdbc` 3.46.1.3 for persistent application records. Patient IDs are five-digit `P` IDs (for example `P00001`) and legacy `P` plus three-digit IDs are migrated on database open. |
| Graph file format and route prediction | Keep | `data/sample/hospital-layout.csv` uses LOCATION and EDGE rows with positive whole-number weights. The named test `triage_efficiency.Phase1RouteTest.predictedShortestRouteMatchesPhase1` expects Entrance → Waiting Room → Triage → Elevator Lobby → Radiology with weight 18. |
| Team responsibilities and major risks | Keep | Responsibilities are owner/reviewer based below. Persistence, graph, and integration work are tracked through commits and GitHub branches/issues; team members must still document PR reviews and unresolved blockers in the submission evidence. |

**Checkpoint:** Commit this decision review before anyone starts a feature branch, so the team shares one baseline.

### 2. Prep Research: Reuse Before You Build

Before splitting up implementation work, spend a short, focused block checking whether existing libraries or modules can cover parts of the project. The goal is to avoid spending days rebuilding commodity pieces so the team's time goes to what is specific to this hospital system.

**Scope:** Confirm with your mentor which components must be written by the team. The custom `LinkedQueue`, `LinkedStack`, and `HospitalGraph` from the Phase 1 plan are expected to be built in-house. Research on those areas can inform your design, but do not replace them with a library unless your mentor approves.

#### Research areas

| Area | Question to answer |
| :--- | :--- |
| File parsing (CSV or similar) | Is there a maintained parser that handles quoting, encoding, and bad rows better than hand-written code? |
| Data storage | If we use a local database or serialization, is there a lightweight option that runs from a clean clone with no separate install? |
| GUI components | Are there layout, table, or theming add-ons for Swing or JavaFX that save real time? |
| Graph display | Is there a module that can draw the hospital map? (Display only. The routing logic stays ours.) |
| Testing helpers | Are there assertion, mocking, or test-data tools worth adding beyond JUnit 5? |
| Logging and error handling | Do we want a logging module, or is simple console output enough for now? |
| Build and dependency management | How will Maven or Gradle pull in each dependency, and which versions work with our agreed JDK? |

#### How to evaluate a candidate

- License allows use in our project and is recorded in the research log.
- Actively maintained: recent releases, open issues being answered.
- Documentation and examples are good enough for a new teammate to pick up quickly.
- Compatible with our JDK and build tool, and installs from a clean clone without manual steps.
- Small footprint: it should not drag in a long chain of other dependencies.
- Fits our architecture: it can sit behind a service or persistence class so we can swap it later.
- Does not require real patient data, accounts, or network access to run.

#### Research log

| Component | Candidate module | Version and source | License | Pros and cons | Decision (adopt / build / defer) | Researcher |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| File parsing | Apache Commons CSV | Candidate 1.14.1; Apache Commons CSV not present in `pom.xml` | Apache License 2.0 | A maintained parser would handle CSV quoting and bad rows better, but a 12-location/16-edge layout has a small fixed format. | Defer; build `persistence.LayoutRepository` | Jackson Woodbury |
| Data storage | SQLite JDBC (Xerial) | 3.46.1.3; `pom.xml` dependency `org.xerial:sqlite-jdbc` | Apache License 2.0 | Embedded, no separate server, works with repository-relative `data/hospital.db`; native driver setup is managed by Maven. | Adopt | Kadyr D |
| Testing helpers | JUnit 5 Jupiter | 5.10.2; `pom.xml` property `junit.version` and Jupiter API/engine dependencies | Eclipse Public License 2.0 | Standard assertions and test discovery integrate with Maven Surefire; no mocking library is needed by the current baseline. | Adopt | Jackson Woodbury |
| Build and dependency management | Apache Maven | 3.10.0 verified locally; `pom.xml` and Maven exec/compiler/Surefire plugins | Apache License 2.0 | Pulls dependencies reproducibly and runs the project without IDE settings; no Maven wrapper is committed, so Maven must be installed. | Adopt | Jackson Woodbury |
| GUI components | Swing | JDK 17 standard library; no add-on dependency | Oracle JDK licenses and open JDK implementation terms apply to the runtime | No external package or network setup; adequate for the prototype, but the browser fallback requires only Java standard-library HTTP support. | Adopt | Justin Cusimano |
| Graph display | Visual floor-map library | No candidate was added to `pom.xml` | No external license incurred | A library may draw a map, but routing and graph data remain custom code and no display library is needed for the prototype. | Defer | Justin Cusimano |
| Logging and error handling | `java.util`/console and `OperationResult` | JDK 17 standard library; `service.OperationResult` | JDK standard library terms | Small footprint and testable; keeps the no-dependency architecture. | Build | Abkadyr Dostiyar |

#### How we run it

- Each member takes two or three research areas and writes a short summary of their findings.
- Keep it time-boxed. Aim to finish before feature branches start.
- Review the findings together in one meeting and record each decision as adopt, build, or defer, with a reason.
- Add any adopted dependency through the build file in a pull request, not by copying jar files into the repo.
- Wrap adopted modules in our own classes where practical, and note them in `SETUP.md`.
- Do not adopt anything that only one person understands.

### 3. Set Up the Shared GitHub Repository

The team uses a single private GitHub repository as the source of truth. Please avoid passing around zip files, email attachments, or separate "final" folders.

- Repository: `https://github.com/adostiya/FinalProject226-JJA`
- Clone and run commands use `git clone https://github.com/adostiya/FinalProject226-JJA.git` and `cd HospitalSimulatorHandout`.
- Initialize with a `README.md` and a Java `.gitignore`. Add a license only if the team decides to.
- Turn on Issues and Pull Requests. If available, protect `main` by requiring a pull request and one teammate approval.
- Each person clones the repo (GitHub Desktop or `git clone`) and notes the command or path they used.
- Each person then creates a small branch, makes an identifiable commit, pushes it, opens a pull request, gets a review, and merges.

#### Setup tracker

| Team member | Clone verified | Branch / PR | Reviewed by | Merged commit |
| :--- | :--- | :--- | :--- | :--- |
| Abkadyr Dostiyar | Member to confirm; Git history shows contributions and merges on branch `sandbox-test` | Branch/PR: Member to confirm for personal setup PR; Git history shows branch `sandbox-test` and merge commits | Member to confirm | Git history: `64f1bdd` (`feat: integrate branches and add prototype updates`) |
| Justin Cusimano | Member to confirm; Git identity `jcusi1738` has GUI commits | Branch/PR: commit `b5dd9ef` and branch history; PR member to confirm | Member to confirm | Git history: GUI/branch commits through `6167b48`; merge record/member attestation required |
| Jackson Woodbury | GitHub PR #1 `setup/Jackson-verification` is merged | PR: merged commit `24f0a67`; branch `setup/Jackson-verification` | GitHub review evidence: `REVIEW_REQUIRED` but no recorded review entries; Member to confirm reviewer identity | `24f0a67` |

#### Suggested first commands

```bash
git clone https://github.com/adostiya/FinalProject226-JJA.git
cd FinalProject226-JJA/HospitalSimulatorHandout
git switch -c setup/first-name-verification
git add .
git commit -m "docs: verify local setup for first-name"
git push -u origin setup/first-name-verification
```

**Note on secrets:** Never commit passwords, access tokens, IDE account files, real patient data, or machine-specific absolute paths. Use `.gitignore` and fictional sample data.

### 4. Standardize the Development Environment

Use whichever IDE you like (IntelliJ IDEA, VS Code, or Eclipse), but the project has to build from a documented command line step and not depend on anyone's IDE settings.

| Item | Team decision | How we verify |
| :--- | :--- | :--- |
| Java Development Kit | Target JDK 17 (`maven.compiler.source/target 17`); verified local runtime Microsoft OpenJDK 25.0.5.0.2 on Linux, which is capable of compiling the JDK 17 release. | `java -version`; team members capture and confirm a JDK 17+ runtime. |
| Build tool | Apache Maven 3.10.0; no Maven wrapper is committed. | `mvn -version`, then `mvn clean compile` and `mvn clean test` from `HospitalSimulatorHandout/`. |
| Testing | JUnit Jupiter 5.10.2, with tests under `src/test/java`, run by Maven Surefire 3.1.2. | `mvn clean test`; full run reports 103 tests, 0 failures, 0 errors, 0 skipped. |
| GUI | Swing for a desktop display; the browser UI fallback starts an HTTP server on port 8080 under a headless environment. | `mvn exec:java -Dexec.mainClass=Gui.App`; a desktop window or browser page opens. |
| Data storage | Application records use SQLite `data/hospital.db`; the hospital layout uses CSV `data/sample/hospital-layout.csv`. | SQLite is created automatically and the layout loader and persistence tests pass. |
| IDE settings | Personal preference; `.idea/`, `.vscode/`, `*.iml`, `target/`, and live database/data outputs are ignored. | Clone, build, test, and run without IDE metadata. |

- `SETUP.md` covers prerequisites, install checks, cloning, build, test, run, data locations, and common problems.
- Use relative paths such as `data/hospital-layout.csv`. Avoid paths like `C:\Users\Name\Desktop\...` or `/Users/name/...`.
- Check line endings and file encoding. UTF-8 is recommended for source and data files.
- Test the setup from a fresh clone in a second folder, not just your original working directory.
- Note any Windows, macOS, or Linux differences without requiring one operating system.

#### Clean-machine verification

| Check | Abkadyr Dostiyar | Justin Cusimano | Jackson Woodbury |
| :--- | :--- | :--- | :--- |
| `java -version` matches team baseline | Member to confirm | Member to confirm | Member to confirm |
| Clean build succeeds | Member to confirm | Member to confirm | Member to confirm |
| All baseline tests pass | Member to confirm | Member to confirm | Member to confirm |
| Application launches | Member to confirm | Member to confirm | Member to confirm |
| Sample graph and data load | Member to confirm | Member to confirm | Member to confirm |

### 5. Agree on the Project Structure

Start from the code organization proposed in Phase 1 and adjust names as needed. Keep models, custom data structures, services, persistence, UI, resources, and tests clearly separated.

```text
FinalProject226-JJA/
├── README.md
├── ProjectOverview.md
├── .gitignore
├── docs/
│   ├── csc226_m1_ww.md
│   └── csc226-milestone-2-checklist.md
└── HospitalSimulatorHandout/
    ├── README.md
    ├── SETUP.md
    ├── DevelopmentEnvironment.md
    ├── pom.xml
    ├── data/
    │   ├── hospital.db
    │   ├── live/hospital-layout.csv
    │   └── sample/hospital-layout.csv
    └── src/
        ├── main/java/
        │   ├── Gui/
        │   ├── medical_action_tracking/
        │   ├── patient_intake/
        │   ├── persistence/
        │   ├── service/
        │   ├── staff_assignment/
        │   ├── structures/
        │   └── triage_efficiency/
        └── test/java/
            ├── Gui/
            ├── medical_action_tracking/
            ├── patient_intake/
            ├── persistence/
            ├── service/
            ├── staff_assignment/
            └── triage_efficiency/
```

- Put the custom `LinkedQueue`, `LinkedStack`, and `HospitalGraph` in `structures`, not inside GUI classes.
- Keep business rules and orchestration in `service` classes so they can be tested without opening the GUI.
- Put file parsing and save/load code in `persistence`, using repository-relative paths.
- Keep UI event handlers thin: gather input, call a service, show the result or error.
- Mirror the production packages under `src/test/java` so tests are easy to find.

**Design rule:** The GUI should not touch queue nodes, graph adjacency lists, staff workload collections, or storage records directly. [BrowserHospitalService.java](../HospitalSimulatorHandout/src/main/java/Gui/BrowserHospitalService.java) bridges GUI actions to persistence, queue, roster, and graph classes.

### 6. Team Workflow

Work on short-lived branches and keep pull requests small. The aim is not extra process; it is to avoid finding out in the last week that our code does not fit together.

| Work item | How we do it |
| :--- | :--- |
| Issue | Describe one bounded outcome with acceptance checks, an owner, a reviewer, and dependencies. GitHub Issues/PR #1 and PR #8 currently exist; open issues are listed on GitHub. |
| Branch | Use readable names such as `feature/patient-intake`, `feature/graph-loader`, `test/dijkstra-cases`, or `fix/queue-reload-order`. Repository history includes `setup/Jackson-verification`, `sandbox-test`, `persistence`, and GUI branches. |
| Commit | One coherent change per commit, with a clear message such as `feat: load weighted graph from CSV`. |
| Pull request | Say what changed, how to run it, what you tested, and open concerns. PR #1 is the merged setup example. |
| Review | The reviewer checks behavior, boundaries, tests, paths, and readability. Resolve all comments before merging. Reviewer attestations for the team are required where GitHub review data is absent. |
| Merge | Update a branch from `main`, rerun the full test suite, then merge and delete the branch. Merge commit `24f0a67` is verified for PR #1. |
| Integration | At least twice a week, everyone pulls `main` and runs the full application together. Member participation is to be confirmed through meeting evidence. |

#### Ground rules

- No one works directly on `main`, except for a mentor-approved emergency fix.
- Keep pull requests focused. Do not mix unrelated GUI, storage, graph, and documentation rewrites.
- Do not merge anything that fails to compile or breaks existing tests.
- If two branches change the same interface, agree on the interface first, then implement.
- Use GitHub Issues or Projects to keep blockers and dependencies visible.

#### Pull request checklist

- Branch is based on current `main`.
- Project builds from the command line.
- New behavior has tests, or a written reason why not yet.
- No generated files, secrets, real patient data, or absolute paths are committed.
- Documentation is updated if setup, data formats, or interfaces changed.
- A teammate has reviewed the change and all comments are resolved.

### 7. Roles and Responsibilities

Phase 1 gave each area an initial owner. For Phase 2, add a reviewer, an interface agreement, an integration contact, and a first handoff date for every area. Being the primary owner means coordinating the work; it does not mean you are the only one who understands it.

| Area | Primary owner | Reviewer | Interface / handoff | First checkpoint |
| :--- | :--- | :--- | :--- | :--- |
| Patient and visit models, registry | Jackson Woodbury | Abkadyr Dostiyar | `patient_intake.Patient`/`PatientRegistry` provide patient fields, validation, add/find/update/remove operations. `model.Visit` associates patient visits; GUI and services use these APIs rather than directly changing fields. | Patient and visit models compile; invalid data is rejected; patients are registered and retrieved by ID; a visit is associated with the correct patient. |
| Queues, stack, and workflow state | Jackson Woodbury | Abkadyr Dostiyar | `structures.LinkedQueue` and `structures.LinkedStack` provide enqueue/dequeue/peek/size/toList; `medical_action_tracking.EmergencyWaitingRoom` and `service.EmergencyWaitingRoom` expose patient queue operations without exposing nodes to the GUI. | Queue and stack tests pass; waiting patients remain in queue order; workflow operations update queue state. |
| Staff roster and assignment service | Jackson Woodbury | Abkadyr Dostiyar | `staff_assignment.StaffRoster` registers staff and assigns by `Seniority` and case load. `service.AssignmentService.assignTreatment`/`undoLastAssignment` communicates assignment state between roster and workflow. | Staff can be registered and assigned; assignment history and workload are correct; undo restores the previous workload. |
| Graph loader, adjacency list, routing contract | Justin Cusimano | Jackson Woodbury | `persistence.LayoutRepository.load/save`, `persistence.LayoutData`, and `structures.HospitalGraph.addLocation/addConnection/getLocationCount/getConnectionCount/shortestRoute` form the layout/routing contract. | Layout loads 12 locations and 16 positive-weighted connections; named route test and disconnected case pass. |
| Persistence and reconstruction | Abkadyr Dostiyar | Justin Cusimano | `persistence.DatabaseManager`, `PatientRepository`, `StaffRepository`, `WaitingRoomRepository`, `VisitRepository`, and `service.PersistenceService.loadSampleData/loadSavedData/saveData/loadLayout` return `OperationResult` and preserve/reconstruct snapshots. | SQLite save/reload tests pass; sample data loads; patient ID migration tests pass. |
| GUI shell and screen navigation | Justin Cusimano | Jackson Woodbury | `Gui.App` launches `Gui.MainFrame` or `Gui.WebApp`; `Gui.MainFrame` switches the Waiting Room, Patient Intake, Staff & Care, Navigation, and History panels. `Gui.BrowserHospitalService.perform/getStateJson` is the GUI-to-service boundary. | GUI starts, tabs/screens navigate, layout status reports 12 locations/16 connections, and actions call the service boundary. |
| Testing, build, and documentation | Abkadyr Dostiyar | Justin Cusimano | Maven commands in `pom.xml` and `SETUP.md`; JUnit tests mirror source packages; README/SETUP/status documentation record the run and result. | `mvn clean compile` and `mvn clean test` pass; setup/run instructions reproduce the application; 103 tests pass. |

- Every major area has one primary owner and a different reviewer.
- Every member owns at least one implementation task and reviews at least one teammate's work.
- Shared interfaces or method signatures are represented by the public classes and methods listed in this table.
- At least one integration task spans members: the GUI shell calls `BrowserHospitalService`, which delegates to persistence and graph structures.
- Keep a contribution log covering commits, reviews, tests, documentation, debugging, and integration work, not just lines of code.

#### Suggested split for three people

| Member | Starting focus | Cross-review |
| :--- | :--- | :--- |
| Jackson Woodbury | Models, patient and visit workflow, registry and service contracts | Review persistence reconstruction and run a save/load test |
| Justin Cusimano | Custom structures, graph representation, graph loader, GUI workflow | Review GUI-to-service boundaries and run a queue/workflow test |
| Abkadyr Dostiyar | Persistence baseline, GUI shell integration, build, test harness | Review graph API and run the Phase 1 predicted-route test |

**Shared knowledge:** Any team member may be asked to walk through the route calculation, persistence reconstruction, main data structures, build process, and current integration status.

### 8. Build the Working Skeleton

Part 1 does not need the finished application. It does need a small end-to-end version that shows the chosen architecture connects and runs. Part 2 then builds on this skeleton.

- The project builds from a fresh clone using the documented command.
- `App.java` opens a basic GUI shell with placeholder tabs or panels named Waiting Room, Patient Intake, Staff & Care, Navigation, and History.
- The app loads the committed layout and SQLite state by repository-relative path and shows a clear success or failure message.
- `HospitalGraph` stores vertices and positive weighted edges using an adjacency-map design.
- The sample hospital-layout file parses and reports 12 locations and 16 connections.
- `PersistenceService` and `OperationResult` expose service calls and success/failure state without requiring GUI code.
- Automated tests include custom structures, graph/data loading, persistence, and the named `Phase1RouteTest` route/disconnection cases.
- The README says which features are working, which are skeletons, and which are not started.

#### Smoke test

| Step | Expected result | Pass |
| :--- | :--- | :--- |
| 1. Clone into a new folder | Repository downloads with no missing local-only files. | Member to confirm; not independently verifiable from the current shared worktree |
| 2. Run the clean build | `mvn clean compile` finishes without IDE-only configuration. | Yes — verified 2026-11-28 through `mvn clean test` |
| 3. Run all tests | 103 baseline tests pass with no failures or errors. | Yes — 103 tests, 0 failures, 0 errors, 0 skipped |
| 4. Launch the application | Browser mode returned HTTP 200 and the desktop entry point is documented; desktop display could not be captured in this environment. | Partial/Member to confirm |
| 5. Load fictional sample data | API state reported 12 locations and 16 connections and fictional patient/staff records. | Yes — `/api/state` and layout test verified |
| 6. Check repository status | A post-use worktree status should contain no generated database/build artifact or source change. | Unresolved — worktree has pre-existing deleted tracked files and an untracked milestone |

### 9. Part 1 Submission Package

Submit one PDF per team along with the GitHub repository link. Keep the PDF short and focused on evidence that our setup works; there is no need to paste every command you ran.

- Title page with project name, team name, all members, course, and submission date.
- Repository link and confirmation that access works.
- Completed Phase 1 decision review, with major changes explained.
- Screenshot of the repository structure and of at least one reviewed and merged pull request.
- Prep research log showing which modules are adopted, built in-house, or deferred, and why.
- Environment table and clean-machine verification for all three members.
- Completed roles and reviewers table, and a screenshot of current GitHub Issues or the project board.
- Smoke test evidence: build command, test summary, application screenshot, and sample data load result.
- Updated risks and blockers, and the next five implementation issues in priority order.
- A one-paragraph progress summary: what works today, what is still a skeleton, and what needs to be integrated next.

#### What counts as evidence

| Good evidence | Not enough |
| :--- | :--- |
| A repository link the mentor can open | A screenshot of a repository nobody else can access |
| Command output from a fresh clone, plus the team verification table | "It works on my computer" |
| A reviewed pull request with comments and a merge | Three unrelated files uploaded by one person |
| A skeleton with tests and sample data | Mockups, or screenshots of code that cannot run |
| Named owners, reviewers, interfaces, and checkpoints | "Everyone will help with everything" |

---

## Part 2: GUI and Graph Prototype (Due November 26)

Part 2 takes the Part 1 skeleton and turns it into a prototype the team can demo. It should show the core hospital experience end to end using fictional data only: a patient is entered, appears in the waiting room, and the hospital layout loads into a working graph.

### 10. Prototype requirements

| Requirement | What it must show | Evidence to include |
| :--- | :--- | :--- |
| Working GUI (Justin Cusimano) | The app launches from the documented command and moves between Waiting Room, Patient Intake, Staff & Care, Navigation, and History screens. | Screenshot of each screen |
| Fictional sample data | All patient, staff, and location data is fictional and loads from repository-relative paths. | `data/sample/hospital-layout.csv` and `persistence.SampleDataLoader`; screenshot or API message |
| Patient intake | A user enters a fictional patient through the GUI and the queue receives it. | Before/after screenshots of the Patient Intake and Waiting Room screens |
| Waiting-room display | Waiting patients are listed in queue order and a new intake changes the display. | Before/after screenshot pair; `EmergencyWaitingRoom` integration test |
| Graph representation | `HospitalGraph` holds 12 locations and positive weighted connections through an adjacency map. | `Phase1RouteTest` and `LayoutLoadTest` pass |
| Sample layout load | The committed layout loads and reports 12 locations and 16 connections. | Browser state/API output or screenshot, plus passing `LayoutLoadTest` |

**Sample graph verification:** `data/sample/hospital-layout.csv` contains 12 LOCATION rows and 16 EDGE rows. The graph has alternate routes (for example Entrance → Waiting Room → Triage → Elevator Lobby → Radiology and Entrance → Registration → Triage → Elevator Lobby → Radiology). Storage Annex is disconnected; `disconnectedStorageAnnexHasNoRoute` confirms no route.

#### Suggested build order and ownership

Use the same three-person split from section 7 so everyone still owns something and reviews a teammate's work.

| Member | Prototype focus | Integration point |
| :--- | :--- | :--- |
| Jackson Woodbury | Patient intake workflow, patient and visit models, and queue logic behind the waiting-room display | Intake screen calls `BrowserHospitalService.register`, and the waiting-room display reads the shared waiting-room snapshot |
| Justin Cusimano | `HospitalGraph`, graph loader, Navigation screen, layout load evidence | Navigation screen calls routing/service APIs and shows 12 locations and 16 connections |
| Abkadyr Dostiyar | GUI shell, SQLite persistence, sample data loading, and run instructions | Screens call `BrowserHospitalService`; persistence services save/reload SQLite and never require UI classes to touch database records |

- Agree on service method signatures for intake, waiting-room listing, and layout loading before anyone builds screens against them.
- Merge small pull requests often so the GUI always runs from `main`.
- Run the full demo together at least twice before the deadline, from a fresh clone.

### 11. Part 2 submission package

- Working GUI with fictional sample data, available in the shared repository.
- Screenshots of each main screen, a patient intake, the waiting-room display, and the sample layout loading.
- Run instructions that a teammate can follow without help (the README or `SETUP.md` is fine).
- Team roster listing each member and what they own.
- A short progress report identifying completed and blocked work, using the table below.

#### Progress report

| Work item | Status (Completed / In progress / Blocked) | Owner | Notes or blocker |
| :--- | :--- | :--- | :--- |
| GUI shell and navigation | Completed | Justin Cusimano | Desktop and browser entry points exist; member-confirmed desktop screenshots remain outstanding. |
| Sample data loading | Completed | Abkadyr Dostiyar | SQLite and CSV load are implemented; `/api/state` reported 12 locations and 16 connections. |
| Patient intake | Completed | Jackson Woodbury | Browser registration validates `P` plus five-digit IDs and adds the patient to the waiting-room queue. |
| Waiting-room display | Completed | Justin Cusimano | Queue order is returned by `BrowserHospitalService` and refreshed after registration; a before/after screenshot is still needed. |
| Graph representation | Completed | Justin Cusimano | `HospitalGraph` stores positive-weight adjacency and route tests pass. |
| Sample layout load | Completed | Justin Cusimano | Layout test reports 12 locations and 16 connections; the route/disconnection tests pass. |
| Run instructions | Completed | Abkadyr Dostiyar | `HospitalSimulatorHandout/README.md` and `SETUP.md` document prerequisites and Maven commands. |

---

## How This Will Be Reviewed

| Area | Expectation | Status |
| :--- | :--- | :--- |
| Continuity with Phase 1 | Implementation decisions trace back to Phase 1, and changes are explained. | Supported — decisions and revised storage/graph scope are documented in Sections 1 and 10. |
| Repository readiness | Every member can access, clone, branch, commit, review, and merge. | Partially verified — repository and Jackson PR #1 are verifiable; remaining personal clone/merge attestations are marked Member to confirm. |
| Reproducible environment | A fresh clone builds, tests, runs, and loads data from the documented commands. | Build/tests/browser launch verified; fresh-clone and desktop capture require member/environment verification. |
| Architecture | Packages and dependencies keep structures, services, persistence, UI, and tests separate. | Supported — source tree and design rule are verified. |
| Team process | Issues, branches, commits, pull requests, reviews, and integration checks are in use. | Supported with GitHub evidence; remaining review/issue-board captures require GitHub UI access. |
| Role clarity | Owners, reviewers, interfaces, handoffs, and checkpoints are specific. | Supported — Section 7 fills every owner, reviewer, interface, and checkpoint. |
| Working evidence | The skeleton launches and baseline automated tests pass. | Supported — browser/API launch and 103-test Maven run verified. |
| Presentation | Evidence is easy to read, repository access works, and only fictional data is used. | Supported by evidence and screenshot checklist; final screenshots are not included here. |
| Working GUI prototype | The GUI launches with fictional sample data and moves between screens. | Supported — five desktop tabs and browser routes exist; screenshot evidence remains to be inserted. |
| Intake and waiting room | A new patient can be entered and appears in the waiting-room display. | Supported by implementation/tests; before/after screenshot remains to be inserted. |
| Graph and layout load | The graph holds weighted connections and the sample layout loads with counts reported. | Supported — 12 locations/16 connections, route, and disconnected tests pass. |
| Progress report | Roster, screenshots, run instructions, and completed versus blocked work are clear. | Supported in Sections 10–11 and the appended screenshot checklist. |

---

## Final Checklist

### Part 1 (due November 25)

- [x] Phase 1 decisions reviewed and committed
- [x] Prep research completed and decisions logged
- [ ] Private GitHub repository shared with everyone who needs access
- [ ] Each member completed a branch, pull request, review, and merge
- [ ] `SETUP.md` works from a fresh clone
- [x] Agreed project structure is committed
- [x] Owners and reviewers assigned for every major area
- [x] GUI shell and sample data loader run
- [ ] Baseline tests pass on all team computers
- [ ] Current risks and next five issues are documented
- [ ] PDF and accessible repository link are ready to submit

### Part 2 (due November 26)

- [x] GUI launches and navigates between screens using fictional sample data
- [x] Patient intake works and appears in the waiting-room display
- [x] Graph representation works and the sample layout loads with counts reported
- [ ] Screenshots and run instructions are included
- [x] Team roster and progress report (completed and blocked work) are included

**Before you submit:** Delete build artifacts, clone the repository into a clean folder, follow only the written setup instructions, and run the full smoke test. Then have a teammate repeat it without any help from you.

---

## Screenshots (from PDF Pages 13–16)

- *[Screenshot 1 — Waiting Room: Live Operations (`Connected. Layout: 12 locations, 16 connections.`)]*
- *[Screenshot 2 — Patient Intake & Search: Register patient & Search patient]*
- *[Screenshot 3 — Staff & Care: On-duty roster & Visit care]*
- *[Screenshot 4 — Hospital Navigation: Wayfinding (Start / Destination / Find route)]*
- *[Screenshot 5 — History & Persistence: Care log (newest first) & SQLite database]*
- *[Screenshot 6 — Staff & Care: Completed visit for P00001 & Assigned patient P00029 · Ryan Mckay — Victor Almeida]*

## Screenshot Checklist

The following captures are required; no fake screenshots or screenshots of code are acceptable. Save them under `docs/screenshots/`.

| Capture | Exact state and required legible details | Before/after pair | Suggested file | Rubric line |
| :--- | :--- | :--- | :--- | :--- |
| Repository structure | Show `FinalProject226-JJA/` with `docs/`, `HospitalSimulatorHandout/src/main/java/`, `src/test/java/`, `data/sample/hospital-layout.csv`, `pom.xml`, `README.md`, and `SETUP.md` legible. | N/A | `docs/screenshots/01-repository-structure.png` | Part 1 package/repository evidence |
| Reviewed and merged PR | Open PR #1 or another verified merged PR. Show title, merge/merged status, merge commit, and reviewer/comment evidence if available. | N/A | `docs/screenshots/02-reviewed-merged-pr.png` | Part 1 workflow and merged contribution evidence |
| Waiting room before | Waiting Room tab before an intake. Show queue order and a visibly legible status line containing `12 locations, 16 connections`. | Pair with waiting room after | `docs/screenshots/03-waiting-room-before.png` | Waiting-room display |
| Patient intake | Patient Intake tab with a complete fictional patient such as `P90001`, fictional name, age, complaint, and triage level. Show the confirmation result only after Submit. | Pair with after waiting room | `docs/screenshots/04-patient-intake.png` | Patient intake |
| Waiting room after | Waiting Room tab after registration. Show the new ID (`P90001`) in the queue order and status line `12 locations, 16 connections`. | Pair with waiting room before | `docs/screenshots/05-waiting-room-after.png` | Intake and waiting-room display |
| Dashboard/repository overview | Show the Waiting Room or Dashboard view and current layout/status data. | N/A | `docs/screenshots/06-dashboard-live.png` | Working GUI |
| Patient search | Search Panel/result with a fictional patient ID and matching details visible. | N/A | `docs/screenshots/07-patient-search.png` | Fictional sample data and Patient Intake |
| Staff & Care | Staff roster, required seniority, patient assignment, and care controls; use fictional staff and patient IDs. | N/A | `docs/screenshots/08-staff-care.png` | Working GUI prototype |
| Navigation | Navigation tab with Start `Entrance`, Destination `Radiology`, route search, and visible shortest route/weight. The result must include `Entrance`, `Waiting Room`, `Triage`, `Elevator Lobby`, `Radiology`, and weight `18`. | N/A | `docs/screenshots/09-navigation-route.png` | Graph and layout load |
| Disconnected route | Navigation tab with Start `Entrance` and Destination `Storage Annex`; show the controlled no-route result. | N/A | `docs/screenshots/10-navigation-disconnected.png` | Disconnected graph case |
| History/Persistence | History Care Log newest-first and SQLite persistence controls/status. If patient data is displayed, use only fictional IDs. | N/A | `docs/screenshots/11-history-persistence.png` | Persistence evidence |
| Build/test summary | Terminal window showing `mvn clean test` with final summary `Tests run: 103, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`. | N/A | `docs/screenshots/12-build-test-summary.png` | Working evidence |
| Application launch/layout | Terminal or browser with `Loaded hospital layout: 12 locations, 16 connections.` or the browser status `Connected. Layout: 12 locations, 16 connections.` | N/A | `docs/screenshots/13-app-layout-load.png` | Layout load evidence |
| GitHub Issues/project board | Open Issues or project board showing owners, priorities/dependencies, and the next implementation issues. | N/A | `docs/screenshots/14-issues-board.png` | Updated risks/next issues |

## Change Log

| Section | Old value | New value | Evidence used |
| :--- | :--- | :--- | :--- |
| Header/Overview | Part 2 due November 25 in some places | Part 2 due November 26 everywhere | Explicit Part 2 heading and assignment context; Final Checklist corrected. |
| Header | Placeholder team/repository values | Waukesha Whales, Abkadyr/Justin/Jackson, `adostiya/FinalProject226-JJA` | Git remote and `git log` author identities. |
| Section 1 | Empty or vague decision reasons and storage contradictions | Revised decisions with actual package/storage/route evidence | `pom.xml`, `DatabaseManager.java`, `LayoutRepository.java`, `HospitalGraph.java`, `Phase1RouteTest.java`. |
| Section 2 | Missing JUnit researcher; guessed versions and Adopt/SQLite inconsistency | Exact POM values and build/defer/adopt decisions; JUnit researcher Jackson | `pom.xml`; `git blame pom.xml:16-39`; build JUnit history. |
| Section 3 | Empty setup tracker and placeholder clone path | Real repository URL, verified Jackson PR #1, branch/commit evidence, member attestations where not provable | `git log`, `git branch -a`, `gh pr view 1`, GitHub remote. |
| Section 4 | “File-based data SQLite” | SQLite for records, CSV for layout, JDK 17 target/Maven 3.10.0/JUnit 5.10.2 | `pom.xml`, `SETUP.md`, `java -version`, `mvn -version`. |
| Section 5 | Hypothetical package tree | Actual committed packages and test mirrors | Repository `src/main/java` and `src/test/java` inventory. |
| Section 6 | Generic workflow only | Repository-real branches, PR #1, merge commit, and issue/PR evidence | `git branch -a`, `git log`, `gh pr list`. |
| Section 7 | Empty Abkadyr/Justin interface and checkpoint cells | Concrete public APIs and verified checkpoints | Source class methods and passing tests. |
| Section 8 | Yes/No placeholders | Verified pass/unresolved evidence | `mvn clean test`, browser API, layout test, worktree status. |
| Section 10 | Counts/ownership placeholders | 12 locations, 16 connections, alternate routes, disconnected case, owner names | CSV and `HospitalGraph`/test source. |
| Section 11 | Many “Complete” statuses with empty owners/notes | Owner/name/status/note for every row based on implementation evidence | README status table and source classes/tests. |
| Review/checklist | Empty statuses and contradictory Part 2 due date | Evidence-linked rubric status and explicit checklist state | Repository verification and unresolved items list. |
| End | Screenshot captions only | Added separate, precise Screenshot Checklist and change log | Existing UI and screenshot deliverable requirements. |

## Code/Config Changes

None.

## Unresolved / Cannot Verify

| Item | Exact reason | What the team must do |
| :--- | :--- | :--- |
| Personal clean-machine attestations | No repository or command evidence can prove another person's local environment. | Each member must run the documented commands and record `java -version`, build, tests, launch, and layout load in the PDF table. |
| Fresh clone verification | A fresh isolated clone was not tested because the current worktree contained pre-existing deletions and unrelated state. | Clone into a second folder and run `mvn clean compile`, `mvn clean test`, and `mvn exec:java -Dexec.mainClass=Gui.App`. |
| Git status clean after normal use | Current worktree has pre-existing deleted tracked files (`FinalProject226-JJA`, `docs/CSC226_M1_WaukeshaWhales.pdf`) and an untracked milestone; build/database files are ignored. | Restore or intentionally remove unrelated files, rerun in a clean checkout, and verify `git status --short` has no relevant change. |
| Desktop Swing screenshot | Verification environment is headless; browser fallback was successful, but a desktop display was unavailable. | Capture the desktop `Gui.App` window on a machine with a display. |
| PR reviews and merge evidence beyond PR #1 | GitHub CLI data for PR #1 showed no recorded review entries; no complete personal PR/review evidence is available for every member. | Add reviewer names, comments, merge commits, and branch/PR screenshots from GitHub. |
| Issues/project board | GitHub Issues/PRs are available, but priorities, owners, and next-five issue order could not be conclusively read and captured here. | Verify the issue list and insert the repository-structure and issue-board screenshots. |
| Screenshot captures | This task cannot take or fabricate screenshots. | Create every image in the Screenshot Checklist and insert the final approved captures into the PDF/Markdown submission. |
| PDF and submission date | The original PDF is deleted from the current worktree and no submission date/recipient attestation is present. | Restore/create the PDF only if required, add course/submission date, and verify its accessible repository link. |
