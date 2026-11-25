package model;

import java.time.LocalDateTime;

public class Visit {

    public enum Status {
        WAITING,
        IN_TREATMENT,
        COMPLETED
    }

    private final String visitId;
    private final Patient patient;
    private final String complaint;
    private final LocalDateTime arrivalTime;
    private Status status;

    public Visit(String visitId, Patient patient, String complaint) {

        if (visitId == null || visitId.isBlank()) {
            throw new IllegalArgumentException("Visit ID cannot be empty.");
        }

        if (patient == null) {
            throw new IllegalArgumentException("Visit must be associated with a patient.");
        }

        if (complaint == null || complaint.isBlank()) {
            throw new IllegalArgumentException("Complaint cannot be empty.");
        }

        this.visitId = visitId;
        this.patient = patient;
        this.complaint = complaint;
        this.arrivalTime = LocalDateTime.now();
        this.status = Status.WAITING;
    }

    // Getters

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

    // Setters

    public void setStatus(Status status) {
        if (status == null) {
            throw new IllegalArgumentException("Visit status cannot be null.");
        }

        this.status = status;
    }

    // Display visit information

    @Override
    public String toString() {
        return "Visit ID: " + visitId
                + " | Patient ID: " + patient.getPatientID()
                + " | Patient: " + patient.getFirstName() + " " + patient.getLastName()
                + " | Complaint: " + complaint
                + " | Arrival: " + arrivalTime
                + " | Status: " + status;
    }
}