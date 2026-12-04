
package service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import model.Visit;
import patient_intake.Patient;
import patient_intake.PatientRegistry;
import medical_action_tracking.EmergencyWaitingRoom;
import staff_assignment.Seniority;
import staff_assignment.StaffMember;
import staff_assignment.StaffRoster;

public class VisitWorkflow {

    private final PatientRegistry patients;
    private final EmergencyWaitingRoom waitingRoom;
    private final StaffRoster staffRoster;
    private final TreatmentHistory history;

    private final Map<String, Visit> visits = new LinkedHashMap<>();
    private final Map<String, Visit> activeVisits = new LinkedHashMap<>();

    public VisitWorkflow(
            PatientRegistry patients,
            EmergencyWaitingRoom waitingRoom,
            StaffRoster staffRoster,
            TreatmentHistory history) {

        this.patients = patients;
        this.waitingRoom = waitingRoom;
        this.staffRoster = staffRoster;
        this.history = history;
    }

    // Register a patient and create exactly one Visit.
    public Visit registerPatient(Patient patient) {

        if (patient == null)
            throw new IllegalArgumentException("Patient is required.");

        String patientId = patient.getPatientID();

        if (patientId == null || patientId.isBlank())
            throw new IllegalArgumentException("Patient ID is required.");

        if (patients.getPatientByID(patientId) != null)
            throw new IllegalArgumentException("Duplicate patient ID.");

        if (visits.values().stream().anyMatch(
                v -> v.getPatientID().equals(patientId))) {
            throw new IllegalArgumentException(
                    "A Visit already exists for this patient.");
        }

        if (patient.getTriageLevel() < 1
                || patient.getTriageLevel() > 4) {
            throw new IllegalArgumentException("Invalid triage level.");
        }

        model.Patient visitPatient = new model.Patient(
                patient.getPatientID(),
                patient.getFirstName(),
                patient.getLastName(),
                patient.getAge(),
                patient.getChiefComplaint(),
                patient.getTriageLevel(),
                patient.getCurrentStage(),
                patient.getAssignedRoom(),
                patient.getArrivalHour(),
                patient.getInsuranceID());

        Visit visit = new Visit(visitPatient);

        // Queue insertion must succeed before registration is committed.
        if (!waitingRoom.addPatient(patient))
            throw new IllegalStateException(
                    "Patient could not enter the waiting room.");

        try {
            patients.addPatient(patient);
            visits.put(visit.getVisitId(), visit);
        } catch (RuntimeException exception) {
            patients.removePatient(patientId);
            throw exception;
        }

        return visit;
    }

    // Find the current Visit belonging to a patient.
    public Visit findCurrentVisit(String patientId) {

        return visits.values().stream()
                .filter(v -> v.getPatientID().equals(patientId))
                .filter(v -> v.getStatus() != Visit.Status.COMPLETED)
                .findFirst()
                .orElse(null);
    }

    // Assign the next patient to a qualified staff member.
    public StaffMember assignNextVisit(Seniority required) {

        StaffMember staff = staffRoster.assign(required);

        Patient patient = waitingRoom.nextPatient();

        if (patient == null) {
            staffRoster.release(staff);
            throw new IllegalStateException(
                    "No patients are waiting.");
        }

        Visit visit = findCurrentVisit(patient.getPatientID());

        if (visit == null) {
            staffRoster.release(staff);
            throw new IllegalStateException(
                    "No active Visit exists for this patient.");
        }

        try {
            visit.assign(staff.getStaffId());
            activeVisits.put(visit.getVisitId(), visit);
            return staff;
        } catch (RuntimeException exception) {
            staffRoster.release(staff);
            throw exception;
        }
    }

    // Record care against the active Visit.
    public void recordCare(
            String visitId,
            String description) {

        Visit visit = activeVisits.get(visitId);

        if (visit == null
                || visit.getStatus() != Visit.Status.ASSIGNED) {
            throw new IllegalStateException(
                    "Care requires an active assigned Visit.");
        }

        String timestamp = LocalDateTime.now().format(
                DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        history.addTreatment(
                visit.getPatientID(),
                visit.getVisitId(),
                description,
                timestamp,
                visit.getAssignedStaffId()
        );
    }

    // Complete a Visit and release its staff member.
    public void completeVisit(String visitId) {

        Visit visit = activeVisits.get(visitId);

        if (visit == null)
            throw new IllegalStateException(
                    "Visit is not currently assigned.");

        if (visit.getStatus() != Visit.Status.ASSIGNED)
            throw new IllegalStateException(
                    "Visit cannot be completed twice.");

        StaffMember assignedStaff = null;

        for (StaffMember member : staffRoster.getAllStaff()) {
            if (member.getStaffId().equals(
                    visit.getAssignedStaffId())) {
                assignedStaff = member;
                break;
            }
        }

        if (assignedStaff == null)
            throw new IllegalStateException(
                    "Assigned staff member could not be found.");

        // Complete first, then release workload.
        visit.complete();
        staffRoster.release(assignedStaff);
        activeVisits.remove(visitId);
    }

    public Visit getVisit(String visitId) {
        return visits.get(visitId);
    }

    public Collection<Visit> getAllVisits() {
        return java.util.Collections.unmodifiableCollection(
                visits.values());
    }
}
