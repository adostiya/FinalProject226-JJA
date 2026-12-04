package model;

import java.time.LocalDateTime;
import java.util.UUID;

public class Visit {

    public enum Status {
        WAITING,
        ASSIGNED,
        COMPLETED
    }

    private final String visitId;
    private final Patient patient;
    private final String complaint;
    private final LocalDateTime arrivalTime;

    private Status status;
    private String assignedStaffId;

    public Visit(model.Patient patient2) {
        this(UUID.randomUUID().toString(), patient2,
                patient2 == null ? null : patient2.getChiefComplaint(),
                LocalDateTime.now());
    }

    public Visit(String visitId, Patient patient,
                 String complaint, LocalDateTime arrivalTime) {

        if (visitId == null || visitId.isBlank())
            throw new IllegalArgumentException("Visit ID is required.");

        if (patient == null)
            throw new IllegalArgumentException("Patient is required.");

        if (complaint == null || complaint.isBlank())
            throw new IllegalArgumentException("Complaint is required.");

        if (arrivalTime == null)
            throw new IllegalArgumentException("Arrival time is required.");

        this.visitId = visitId;
        this.patient = patient;
        this.complaint = complaint;
        this.arrivalTime = arrivalTime;
        this.status = Status.WAITING;
    }

    public String getVisitId() {
        return visitId;
    }

    public Patient getPatient() {
        return patient;
    }

    public String getPatientID() {
        return patient.getPatientID();
    }

    public String getComplaint() {
        return complaint;
    }

    public LocalDateTime getArrivalTime() {
        return arrivalTime;
    }

    public Status getStatus() {
        return status;
    }

    public String getAssignedStaffId() {
        return assignedStaffId;
    }

    public void assign(String staffId) {
        if (status != Status.WAITING)
            throw new IllegalStateException(
                "Only waiting visits can be assigned.");

        if (staffId == null || staffId.isBlank())
            throw new IllegalArgumentException("Staff ID is required.");

        assignedStaffId = staffId;
        status = Status.ASSIGNED;
    }

    public void complete() {
        if (status != Status.ASSIGNED)
            throw new IllegalStateException(
                "Only assigned visits can be completed.");

        status = Status.COMPLETED;
    }

    @Override
    public String toString() {
        return "Visit ID: " + visitId
            + " | Patient: " + getPatientID()
            + " | Complaint: " + complaint
            + " | Status: " + status
            + " | Staff: " + assignedStaffId;
    }
}
