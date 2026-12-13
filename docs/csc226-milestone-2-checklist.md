# Hospital Operations and Navigation System

## Intern Project, Phase 2: Team Setup, Working Skeleton, and GUI/Graph Prototype

| Item | Details |
| :--- | :--- |
| **Team** |  |
| **Part 1 due (Setup and Working Skeleton)** | November 25 |
| **Part 2 due (GUI and Graph Prototype)** | November 25 |
| **Deliverable** | **Part 1:** one PDF status report and a link to the team GitHub repository. **Part 2:** a working GUI and graph prototype with screenshots, run instructions, team roster, and a short progress report. |
| **Phase goal** | **Part 1:** get everyone on the same repository, build, and structure. **Part 2:** demonstrate a working prototype with fictional data. |

---

## Overview

In Phase 1 the team wrote up what we plan to build. Phase 2 is about getting ready to build it together. By the end, all three team members should be working out of one shared repository, running the same Java project, following the same folder structure, and able to run a small working slice of the application before we start on the larger features.

**Our working definition of done:** a new teammate can clone the repository on a clean machine, follow the README, build and test the project, load the sample data, and see who owns and who reviews each upcoming feature. If it only runs on one person’s laptop, it is not finished.

Phase 2 has two parts. **Part 1 (due November 25)** is the team setup: shared repository, prep research, environment, structure, workflow, roles, and a working skeleton. **Part 2 (due November 26)** is the GUI and graph prototype, built on the Part 1 foundation, showing patient intake, a waiting-room display, and a working graph loaded from fictional sample data.

---

## Part 1 Deliverables (Due November 25)

| \# | Item | Minimum bar |
| :--- | :--- | :--- |
| 1 | **Phase 1 decision review** | Each design decision is marked keep, revise, or defer, with a reason. |
| 2 | **Prep research** | Existing modules are researched, logged, and each marked adopt, build, or defer. |
| 3 | **Shared GitHub repository** | All members have access and each has at least one identifiable contribution. |
| 4 | **Development environment** | Java and build versions, run commands, and common fixes are documented and not tied to one IDE. |
| 5 | **Project structure** | Packages, resources, tests, and ownership are visible in the repository. |
| 6 | **Team workflow** | Branch, commit, pull request, review, merge, and issue conventions are written down and have been used. |
| 7 | **Working skeleton** | The project compiles, launches, loads sample data, and passes baseline tests. |
| 8 | **Roles and integration plan** | Owners, reviewers, interfaces, handoff dates, and checkpoints are assigned. |
| 9 | **Status report package** | Repo link, screenshots, command output, progress notes, and updated risks. |

---

## Part 2 Deliverable (Due November 26): GUI and Graph Prototype

Submit a working GUI with fictional sample data, patient intake, a waiting-room display, a working graph representation, and evidence that the sample layout loads. The submission also includes screenshots, run instructions, a team roster, and a short progress report identifying completed and blocked work.

| \# | Item | Minimum bar |
| :--- | :--- | :--- |
| 1 | **Working GUI** | Launches from the documented command and lets the user move between screens. |
| 2 | **Fictional sample data** | All patient, staff, and location data is fictional and loads from the repository. |
| 3 | **Patient intake** | A user can enter a new fictional patient through the GUI. |
| 4 | **Waiting-room display** | Waiting patients are shown in queue order and the display reflects new intake. |
| 5 | **Graph representation** | `HospitalGraph` holds locations and weighted connections. |
| 6 | **Layout load evidence** | The sample layout loads, and the app or test output reports the location and connection counts. |
| 7 | **Screenshots and run instructions** | Screenshots of each key screen, plus steps a teammate can follow to run the project. |
| 8 | **Team roster and progress report** | Names and roles, plus a short report listing completed and blocked work. |

---

## Part 1: Team Setup and Working Skeleton (Due November 25)

Sections 1 through 9 below make up Part 1. Finish them before moving on to the prototype in Part 2.

### 1. Review the Phase 1 Plan

Before anyone starts writing classes, sit down together with the Phase 1 document. Keep what still makes sense, fix what does not, and write down every change so the team is not quietly building different things.

* Add the final Phase 1 PDF to `docs/milestone-1/`, or link to it from the README.
* Review the four wireframes and pick the first workflow that will connect the GUI to the core logic.
* Compare the proposed package and class tree to what we will really build, and update it.
* Confirm the storage format, file names or tables, ID scheme, queue ordering approach, and graph layout format.
* Check the sample graph: at least 10 locations, 12 weighted connections with positive weights, some alternate routes, and one disconnected case.
* Turn the predicted shortest route from Phase 1 into a named automated test.
* Move each Phase 1 risk into GitHub Issues with an owner, a mitigation task, and a review date.

| Phase 1 decision | Keep / Revise / Defer | Reason or evidence |
| :--- | :--- | :--- |
| Required feature scope |  |  |
| Wireframe navigation flow |  |  |
| Package and class organization |  |  |
| Storage approach and IDs |  |  |
| Graph file format and route prediction |  |  |
| Team responsibilities and major risks |  |  |

> **Checkpoint:** Commit this decision review before anyone starts a feature branch, so the team shares one baseline.

---

### 2. Prep Research: Reuse Before You Build

Before splitting up implementation work, spend a short, focused block checking whether existing libraries or modules can cover parts of the project. The goal is to avoid spending days rebuilding commodity pieces so the team’s time goes to what is specific to this hospital system.

> **Scope:** Confirm with your mentor which components must be written by the team. The custom `LinkedQueue`, `LinkedStack`, and `HospitalGraph` from the Phase 1 plan are expected to be built in-house. Research on those areas can inform your design, but do not replace them with a library unless your mentor approves.

#### Research areas

| Area | Question to answer |
| :--- | :--- |
| **File parsing (CSV or similar)** | Is there a maintained parser that handles quoting, encoding, and bad rows better than hand-written code? |
| **Data storage** | If we use a local database or serialization, is there a lightweight option that runs from a clean clone with no separate install? |
| **GUI components** | Are there layout, table, or theming add-ons for Swing or JavaFX that save real time? |
| **Graph display** | Is there a module that can draw the hospital map? (Display only. The routing logic stays ours.) |
| **Testing helpers** | Are there assertion, mocking, or test-data tools worth adding beyond JUnit 5? |
| **Logging and error handling** | Do we want a logging module, or is simple console output enough for now? |
| **Build and dependency management** | How will Maven or Gradle pull in each dependency, and which versions work with our agreed JDK? |

#### How to evaluate a candidate

* License allows use in our project and is recorded in the research log.
* Actively maintained: recent releases, open issues being answered.
* Documentation and examples are good enough for a new teammate to pick up quickly.
* Compatible with our JDK and build tool, and installs from a clean clone without manual steps.
* Small footprint: it should not drag in a long chain of other dependencies.
* Fits our architecture: it can sit behind a service or persistence class so we can swap it later.
* Does not require real patient data, accounts, or network access to run.

#### Research log

| Component | Candidate module | Version and source | License | Pros and cons | Decision (adopt / build / defer) | Researcher |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
|  |  |  |  |  |  |  |
|  |  |  |  |  |  |  |
|  |  |  |  |  |  |  |
|  |  |  |  |  |  |  |

#### How we run it

* Each member takes two or three research areas and writes a short summary of their findings.
* Keep it time-boxed. Aim to finish before feature branches start.
* Review the findings together in one meeting and record each decision as adopt, build, or defer, with a reason.
* Add any adopted dependency through the build file in a pull request, not by copying jar files into the repo.
* Wrap adopted modules in our own classes where practical, and document them in the root `README.md`.
* Do not adopt anything that only one person understands.

---

### 3. Set Up the Shared GitHub Repository

The team uses a single private GitHub repository as the source of truth. Please avoid passing around zip files, email attachments, or separate “final” folders.

* One teammate creates a private repository named `CSC226-Hospital-System-TeamName`.
* Invite every teammate, plus your mentor if asked, under **Settings → Collaborators**.
* Initialize with a `README.md` and a Java `.gitignore`. Add a license only if the team decides to.
* Write a short repository description noting that the project uses fictional data only.
* Turn on Issues and Pull Requests. If available, protect `main` by requiring a pull request and one teammate approval.
* Each person clones the repo (GitHub Desktop or `git clone`) and notes the command or path they used.
* Each person then creates a small branch, makes an identifiable commit, pushes it, opens a pull request, gets a review, and merges.

#### Setup tracker

| Team member | Clone verified | Branch / PR | Reviewed by | Merged commit |
| :--- | :--- | :--- | :--- | :--- |
|  |  |  |  |  |
|  |  |  |  |  |
|  |  |  |  |  |

#### Suggested first commands

```bash
git clone <repository-url>
cd CSC226-Hospital-System-TeamName
git switch -c setup/<first-name>-verification
git add .
git commit -m "docs: verify local setup for <first-name>"
git push -u origin setup/<first-name>-verification
```

> **Note on secrets:** Never commit passwords, access tokens, IDE account files, real patient data, or machine-specific absolute paths. Use `.gitignore` and fictional sample data.

---

### 4. Standardize the Development Environment

Use whichever IDE you like (IntelliJ IDEA, VS Code, or Eclipse), but the project has to build from a documented command line step and not depend on anyone’s IDE settings.

| Item | Team decision | How we verify |
| :--- | :--- | :--- |
| **Java Development Kit** | Agree on one LTS version and record the vendor and exact version. | Everyone captures their `java -version` output. |
| **Build tool** | Choose Maven or Gradle and commit the build files and wrapper. | A clean build succeeds from the repository root. |
| **Testing** | JUnit 5, with tests under `src/test/java`. | The baseline test command passes on every machine. |
| **GUI** | Swing or JavaFX; note any required modules. | A minimal window opens from the documented command. |
| **Data storage** | File-based data or a local database, as chosen in Phase 1. | Sample data loads using repository-relative paths. |
| **IDE settings** | Personal preference; share settings only where helpful. | Nothing in `.idea`, `.vscode`, `bin`, `out`, or `target` is needed to run the project. |

* Update the root `README.md` with prerequisites, install checks, cloning, build/test/run commands, and fixes for common problems.
* Use relative paths such as `data/hospital-layout.csv`. Avoid paths like `C:\Users\Name\Desktop\...` or `/Users/name/...`
* Check line endings and file encoding. UTF-8 is recommended for source and data files.
* Test the setup from a fresh clone in a second folder, not just your original working directory.
* Note any Windows, macOS, or Linux differences without requiring one operating system.

#### Clean-machine verification

| Check | Member 1 | Member 2 | Member 3 |
| :--- | :---: | :---: | :---: |
| `java -version` matches team baseline | Yes / No | Yes / No | Yes / No |
| Clean build succeeds | Yes / No | Yes / No | Yes / No |
| All baseline tests pass | Yes / No | Yes / No | Yes / No |
| Application launches | Yes / No | Yes / No | Yes / No |
| Sample graph and data load | Yes / No | Yes / No | Yes / No |

---

### 5. Agree on the Project Structure

Start from the code organization proposed in Phase 1 and adjust names as needed. Keep models, custom data structures, services, persistence, UI, resources, and tests clearly separated.

```text
CSC226-Hospital-System-TeamName/
├── README.md
├── CONTRIBUTING.md
├── docs/
│   ├── milestone-1/
│   ├── architecture/
│   └── screenshots/
├── data/
│   ├── hospital-layout.csv
│   └── sample/
├── src/
│   ├── main/java/edu/carroll/csc226/hospital/
│   │   ├── model/
│   │   ├── structures/
│   │   ├── service/
│   │   ├── persistence/
│   │   ├── ui/
│   │   └── App.java
│   └── test/java/edu/carroll/csc226/hospital/
│       ├── structures/
│       ├── service/
│       └── persistence/
└── pom.xml or build.gradle(.kts)
```

* Put the custom `LinkedQueue`, `LinkedStack`, and `HospitalGraph` in `structures`, not inside GUI classes.
* Keep business rules and orchestration in `service` classes so they can be tested without opening the GUI.
* Put file parsing and save/load code in `persistence`, using repository-relative paths.
* Keep UI event handlers thin: gather input, call a service, show the result or error.
* Mirror the production packages under `src/test/java` so tests are easy to find.

> **Design rule:** The GUI should not touch queue nodes, graph adjacency lists, staff workload collections, or storage records directly. Those belong to the structures and services, where they can be tested.

---

### 6. Team Workflow

Work on short-lived branches and keep pull requests small. The aim is not extra process; it is to avoid finding out in the last week that our code does not fit together.

| Work item | How we do it |
| :--- | :--- |
| **Issue** | Describe one bounded outcome with acceptance checks, an owner, a reviewer, and any dependencies. |
| **Branch** | Use a readable name such as `feature/patient-intake`, `feature/graph-loader`, `test/dijkstra-cases`, or `fix/queue-reload-order`. |
| **Commit** | One coherent change per commit, with a clear message such as `feat: load weighted graph from CSV`. |
| **Pull request** | Say what changed, how to run it, what you tested, and any open concerns. Add screenshots for UI changes. |
| **Review** | The reviewer checks behavior, design boundaries, tests, paths, and readability. Resolve all comments before merging. |
| **Merge** | Update your branch from `main`, rerun the full test suite, then merge and delete the branch. |
| **Integration** | At least twice a week, everyone pulls `main` and runs the full application together. |

#### Ground rules

* No one works directly on `main`, except for a mentor-approved emergency fix.
* Keep pull requests focused. Do not mix unrelated GUI, storage, graph, and documentation rewrites.
* Do not merge anything that fails to compile or breaks existing tests.
* If two branches change the same interface, agree on the interface first, then implement.
* Use GitHub Issues or Projects to keep blockers and dependencies visible.

#### Pull request checklist

* \[ \] Branch is based on current `main`.
* \[ \] Project builds from the command line.
* \[ \] New behavior has tests, or a written reason why not yet.
* \[ \] No generated files, secrets, real patient data, or absolute paths are committed.
* \[ \] Documentation is updated if setup, data formats, or interfaces changed.
* \[ \] A teammate has reviewed the change and all comments are resolved.

---

### 7. Roles and Responsibilities

Phase 1 gave each area an initial owner. For Phase 2, add a reviewer, an interface agreement, an integration contact, and a first handoff date for every area. Being the primary owner means coordinating the work; it does not mean you are the only one who understands it.

| Area | Primary owner | Reviewer | Interface / handoff | First checkpoint |
| :--- | :--- | :--- | :--- | :--- |
| Patient and visit models, registry |  |  |  |  |
| Queues, stack, and workflow state |  |  |  |  |
| Staff roster and assignment service |  |  |  |  |
| Graph loader, adjacency list, routing contract |  |  |  |  |
| Persistence and reconstruction |  |  |  |  |
| GUI shell and screen navigation |  |  |  |  |
| Testing, build, and documentation |  |  |  |  |

* Every major area has one primary owner and a different reviewer.
* Every member owns at least one implementation task and reviews at least one teammate’s work.
* Write shared interfaces or method signatures before parallel work depends on them.
* Include at least one integration task that spans two members’ areas.
* Keep a contribution log covering commits, reviews, tests, documentation, debugging, and integration work, not just lines of code.

#### Suggested split for three people

| Member | Starting focus | Cross-review |
| :--- | :--- | :--- |
| **A** | Models, patient and visit workflow, service contracts | Review persistence reconstruction and test one save/load case. |
| **B** | Custom structures, graph representation, graph loader | Review GUI-to-service boundaries and test one workflow case. |
| **C** | Persistence baseline, GUI shell, build, test harness | Review the graph API and test the Phase 1 predicted route. |

> **Shared knowledge:** Any team member may be asked to walk through the route calculation, persistence reconstruction, main data structures, build process, and current integration status.

---

### 8. Build the Working Skeleton

Part 1 does not need the finished application. It does need a small end-to-end version that shows the chosen architecture connects and runs. Part 2 then builds on this skeleton.

* The project builds from a fresh clone using the documented command.
* `App.java` opens a basic GUI shell with placeholder tabs or panels named **Dashboard**, **Patient**, **Visit**, and **Navigation**.
* The app loads a fictional sample data file by relative path and shows a clear success or failure message.
* `HospitalGraph` stores vertices and positive weighted edges using the agreed adjacency-list design.
* The sample hospital-layout file parses and reports at least the number of locations and connections.
* One service can be called without the GUI and returns a result object or a clear error instead of printing.
* At least three automated tests pass: one for a custom structure, one for graph/data loading, and one for the Phase 1 predicted route (a placeholder is fine if Dijkstra is not ready).
* The README says which features are working, which are skeletons, and which are not started.

#### Smoke test

| Step | Expected result | Pass |
| :--- | :--- | :---: |
| 1\. Clone into a new folder | Repository downloads with no missing local-only files. | Yes / No |
| 2\. Run the clean build | Build finishes without relying on IDE-only configuration. | Yes / No |
| 3\. Run all tests | Baseline tests pass, and any failure points to the responsible component. | Yes / No |
| 4\. Launch the application | GUI shell opens and navigation controls are visible. | Yes / No |
| 5\. Load fictional sample data | App reports the loaded patients or locations, or a clear controlled error. | Yes / No |
| 6\. Check repository status | `git status` shows a clean working tree after normal use. | Yes / No |

---

### 9. Part 1 Submission Package

Submit one PDF per team along with the GitHub repository link. Keep the PDF short and focused on evidence that our setup works; there is no need to paste every command you ran.

* Title page with project name, team name, all members, course, and submission date.
* Repository link and confirmation that access works.
* Completed Phase 1 decision review, with major changes explained.
* Screenshot of the repository structure and of at least one reviewed and merged pull request.
* Prep research log showing which modules were adopted, built in-house, or deferred, and why.
* Environment table and clean-machine verification for all three members.
* Completed roles and reviewers table, and a screenshot of current GitHub Issues or the project board.
* Smoke test evidence: build command, test summary, application screenshot, and sample data load result.
* Updated risks and blockers, and the next five implementation issues in priority order.
* A one-paragraph progress summary: what works today, what is still a skeleton, and what needs to be integrated next.

#### What counts as evidence

| Good evidence | Not enough |
| :--- | :--- |
| A repository link the mentor can open | A screenshot of a repository nobody else can access |
| Command output from a fresh clone, plus the team verification table | “It works on my computer” |
| A reviewed pull request with comments and a merge | Three unrelated files uploaded by one person |
| A skeleton with tests and sample data | Mockups, or screenshots of code that cannot run |
| Named owners, reviewers, interfaces, and checkpoints | “Everyone will help with everything” |

---

## Part 2: GUI and Graph Prototype (Due November 26)

Part 2 takes the Part 1 skeleton and turns it into a prototype the team can demo. It should show the core hospital experience end to end using fictional data only: a patient is entered, appears in the waiting room, and the hospital layout loads into a working graph.

### 10. Prototype Requirements

| Requirement | What it must show | Evidence to include |
| :--- | :--- | :--- |
| **Working GUI** | The app launches from the documented command, and the user can move between the Dashboard, Patient, Visit, and Navigation screens. | Screenshot of each screen |
| **Fictional sample data** | All patient, staff, and location data is fictional and loads from repository-relative paths. | Sample data file in the repo, and a screenshot or message showing it loaded |
| **Patient intake** | A user can enter a new fictional patient through the GUI, and the system records it. | Before and after screenshots of an intake |
| **Waiting-room display** | Waiting patients are listed in queue order, and a new intake shows up in the display. | Screenshot of the display before and after an intake |
| **Graph representation** | `HospitalGraph` holds locations and positive weighted connections through the agreed adjacency-list design. | Graph test results, or a screen showing the graph contents |
| **Sample layout load** | The hospital layout file loads and the app reports the number of locations and connections. | Screenshot or command output, plus the passing load test |

#### Suggested build order and ownership

Use the same three-person split from section 7 so everyone still owns something and reviews a teammate’s work.

| Member | Prototype focus | Integration point |
| :--- | :--- | :--- |
| **A** | Patient intake workflow, patient and visit models, and the queue logic behind the waiting-room display | Intake screen calls the service, and the waiting-room display reads from the same queue |
| **B** | `HospitalGraph`, graph loader, and layout load evidence | Navigation screen shows the loaded location and connection counts |
| **C** | GUI shell and screen navigation, sample data loading, and run instructions | Screens call services only and never touch queues or graph nodes directly |

* Agree on service method signatures for intake, waiting-room listing, and layout loading before anyone builds screens against them.
* Merge small pull requests often so the GUI always runs from `main`.
* Run the full demo together at least twice before the deadline, from a fresh clone.

---

### 11. Part 2 Submission Package

* Working GUI with fictional sample data, available in the shared repository.
* Screenshots of each main screen, a patient intake, the waiting-room display, and the sample layout loading.
* Run instructions that a teammate can follow without help (the root `README.md` is the main source).
* Team roster listing each member and what they own.
* A short progress report identifying completed and blocked work, using the table below.

#### Progress report

| Work item | Status (Completed / In progress / Blocked) | Owner | Notes or blocker |
| :--- | :--- | :--- | :--- |
| GUI shell and navigation |  |  |  |
| Sample data loading |  |  |  |
| Patient intake |  |  |  |
| Waiting-room display |  |  |  |
| Graph representation |  |  |  |
| Sample layout load |  |  |  |
| Run instructions |  |  |  |

---

## How This Will Be Reviewed

| Area | Expectation | Status |
| :--- | :--- | :---: |
| **Continuity with Phase 1** | Implementation decisions trace back to Phase 1, and changes are explained. |  |
| **Repository readiness** | Every member can access, clone, branch, commit, review, and merge. |  |
| **Reproducible environment** | A fresh clone builds, tests, runs, and loads data from the documented commands. |  |
| **Architecture** | Packages and dependencies keep structures, services, persistence, UI, and tests separate. |  |
| **Team process** | Issues, branches, commits, pull requests, reviews, and integration checks are in use. |  |
| **Role clarity** | Owners, reviewers, interfaces, handoffs, and checkpoints are specific. |  |
| **Working evidence** | The skeleton launches and baseline automated tests pass. |  |
| **Presentation** | Evidence is easy to read, repository access works, and only fictional data is used. |  |
| **Working GUI prototype** | The GUI launches with fictional sample data and moves between screens. |  |
| **Intake and waiting room** | A new patient can be entered and appears in the waiting-room display. |  |
| **Graph and layout load** | The graph holds weighted connections and the sample layout loads with counts reported. |  |
| **Progress report** | Roster, screenshots, run instructions, and completed versus blocked work are clear. |  |

---

## Final Checklist

### Part 1 (due November 25)

* \[ \] Phase 1 decisions reviewed and committed
* \[ \] Prep research completed and decisions logged
* \[ \] Private GitHub repository shared with everyone who needs access
* \[ \] Each member completed a branch, pull request, review, and merge
* \[ \] The root `README.md` works from a fresh clone
* \[ \] Agreed project structure is committed
* \[ \] Owners and reviewers assigned for every major area
* \[ \] GUI shell and sample data loader run
* \[ \] Baseline tests pass on all team computers
* \[ \] Current risks and next five issues are documented
* \[ \] PDF and accessible repository link are ready to submit

### Part 2 (due November 25)

* \[ \] GUI launches and navigates between screens using fictional sample data
* \[ \] Patient intake works and appears in the waiting-room display
* \[ \] Graph representation works and the sample layout loads with counts reported
* \[ \] Screenshots and run instructions are included
* \[ \] Team roster and progress report (completed and blocked work) are included

> **Before you submit:** Delete build artifacts, clone the repository into a clean folder, follow only the written setup instructions, and run the full smoke test. Then have a teammate repeat it without any help from you.