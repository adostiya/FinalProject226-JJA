# Final Project

## Integrated Hospital Operations and Navigation System

**Combined functional checkpoint, final submission, and demonstration**

| Parameter | Details | Parameter | Details |
| :--- | :--- | :--- | :--- |
| **Team size** | 3 students | **Final due** | December 14 |
| **Submit** | PDF + GitHub repository + video | **In-class check** | December 7 in class (no separate submission) |

**The goal.** Submit one coherent, working system. You are not completing a separate Milestone 3 report. The December 7 class meeting is a development check; the application, report, repository, and video are all due December 14.

**Definition of done.** From a fresh clone, another person can follow the README, build and test the project, launch the application, complete the required fictional patient workflow, calculate a correct shortest route, restart and restore required state, and verify each team member’s contribution.

### Four Deliverables

| Deliverable | What it must contain |
| :--- | :--- |
| **Working repository** | Complete application, tests, fictional sample data, README, and accessible main branch. |
| **Concise PDF report** | Evidence, test totals, structures/complexities, contributions, and known limitations. |
| **3–5 minute video** | A focused demonstration of the required workflow and one controlled failure. |
| **December 7 check** | Show current code and blockers in class; no separate upload or report. |

---

## 1. What You Are Submitting

* One accessible GitHub repository containing the complete application, source code, tests, sample data, and setup instructions.
* One concise PDF report containing the repository link, screenshots, test summary, data-structure analysis, contribution evidence, and known limitations.
* One 3–5 minute demonstration video showing the application running from the submitted main branch.

| Item # | PDF report: include these six items |
| :--- | :--- |
| **1** |  |
| **2** |  |
| **3** |  |
| **4** |  |
| **5** |  |
| **6** |  |

> Keep the report short. Use four to six readable screenshots and compact tables. Do not paste source files, full console logs, or repeated explanations.

---

## 2. What the Application Must Do

* Register a fictional patient, create a visit, and place the visit in exactly one of four triage queues.
* Display waiting patients by triage priority, preserving FIFO order within the same triage level.
* Find a patient by ID and display the patient’s current visit information.
* Assign qualified staff using this order: lowest workload, then lower qualifying seniority, then staff ID.
* Record a fictional care action, calculate a shortest hospital route, and complete the visit without changing staff workload more than once.

| Step | Demonstration action | Visible result |
| :--- | :--- | :--- |
| **1** | Register three fictional patients, including two at the same triage level. | Each appears once; the equal-level pair stays FIFO. |
| **2** | Search for one patient and assign qualified staff. | Correct patient/visit appears; deterministic staff is selected and workload rises once. |
| **3** | Record one fictional care action. | The action is linked to the active visit and appears first in recent history. |
| **4** | Calculate a route where alternate paths exist. | The minimum ordered route and total weight are displayed. |
| **5** | Complete the visit, then attempt completion again. | Workload falls once; the second request makes no further change. |
| **6** | Restart/reload, then show one controlled failure. | Required state is restored; invalid input or unavailable behavior does not corrupt state. |

**State rule.** A visit may be waiting, assigned, or complete. A failed operation must preserve the prior valid state. Assigning raises workload once; completing lowers it once; repeating either action must not change workload again.

---

## 3. Dijkstra and Data-Structure Requirements

* Implement Dijkstra shortest-path routing in your own core logic. Java `PriorityQueue` may manage the frontier, but no graph or shortest-path library may calculate or reconstruct the route.
* Return a structured result containing success/failure status, an ordered start-to-destination route, total weight, and a clear message.
* Keep the required custom linked queues, hospital-wide linked stack, adjacency-list `HospitalGraph`, staff roster strategy, and patient lookup strategy connected to real application behavior.
* Keep business rules in testable services. The GUI must not traverse queue nodes, inspect adjacency lists, or recalculate staff selection.

| Routing case | Required result |
| :--- | :--- |
| **Valid reachable route** | Show the minimum-weight ordered route and total weight. |
| **Start equals destination** | Return the single location with weight 0. |
| **Unreachable destination** | Return a clear no-route result, not a partial route. |
| **Invalid location** | Return a controlled validation error naming the invalid input. |
| **Zero or negative weight** | Reject the connection before routing. |
| **Equal-cost routes** | Either minimum route is acceptable if repeated runs are deterministic. |

**Scope.** A graphical floor plan is optional. A clear textual route such as `Entrance, Triage, Radiology` plus total weight satisfies the display requirement.

---

## 4. Required Tests and Persistence

* Run all tests through one documented command from the repository root.
* Test routing for a known minimum route, same start/destination, unreachable destination, invalid location, invalid weight, and a second valid graph.
* Test triage priority/FIFO order, duplicate patient rejection, staff tie-breakers, unavailable staff, and exactly-once workload release.
* Save and reload the graph, patients, visits, waiting-queue order, active staff assignments/workloads, and care history into a new application or service instance.

| State that must survive restart | Required verification |
| :--- | :--- |
| **Graph/layout** | Same locations and weighted connections reload. |
| **Patients and visits** | IDs and relationships reconnect correctly. |
| **Waiting queues** | Exact triage lane and FIFO order return. |
| **Assignments/workloads** | Active assignments and derived workloads agree. |
| **Care history** | Actions return in global newest-first order. |

**Persistence means reconstruction.** Writing a file is not enough. A test must load the saved data into a new application or service instance and verify the relationships above.

---

## 5. Evidence and Final Check

* Demonstrate the required workflow and one controlled failure using fictional data.
* Include exact build, test, and run commands plus the number of tests passed, failed, and skipped.
* Identify each required data structure, its class, its application use, and the expected complexity of its key operation.
* List known defects truthfully with severity, reproduction steps, owner, and workaround if one exists.
* Provide one merged implementation contribution and one code review for every team member.

| Item # | Video: show these five things |
| :--- | :--- |
| **1** |  |
| **2** |  |
| **3** |  |
| **4** |  |
| **5** |  |

### December 7 In-Class Development Check

No document is due on December 7. Each team should be ready to show the current `main` branch and answer four questions:

* \[ \] Dijkstra is implemented or substantially working.
* \[ \] At least the known-route test runs.
* \[ \] The GUI calls the team’s core services.
* \[ \] The team can name its remaining blockers and show the corresponding GitHub Issues.

**Checkpoint boundary.** Feedback on December 7 clarifies existing requirements and identifies defects. It will not add a new major feature that must be completed by December 14.

### Final Submission Checklist

* \[ \] Fresh clone builds, runs all tests, and launches from written instructions.
* \[ \] Required workflow and all routing cases work from `main`.
* \[ \] Save/reload reconstruction has been tested in a new instance.
* \[ \] PDF is concise, repository access works, and only fictional data appears.
* \[ \] Video is 3–5 minutes, readable, and shows the submitted version.

**Submit once.** Upload the concise PDF and video, and provide the accessible GitHub repository link by December 14. The repository state on `main` is the version that will be evaluated.