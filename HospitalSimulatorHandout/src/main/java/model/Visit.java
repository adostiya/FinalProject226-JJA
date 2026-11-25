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
        this.visitId = visitId;
        this.patient = patient;
        this.complaint = complaint;
        this.arrivalTime = LocalDateTime.now();
        this.status = Status.WAITING;
    }

    public String getVisitId() {
        return visitId;
    }

    public Patient getPatient() {
        return patient;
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

    public void setStatus(Status status) {
        this.status = status;
    }
}