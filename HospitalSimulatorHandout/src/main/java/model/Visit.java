package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import patient_intake.Patient;
import structures.TreatmentRecord;

public class Visit {
    private final String visitId;
    private final Patient patient;
    private final String complaint;
    private final LocalDateTime arrivalTime;
    private final int triageLevel;
    private VisitStatus status;
    private int laneOrder;
    private String assignedStaffId;
    private String location;
    private final List<TreatmentRecord> careEntries;

    public Visit(String visitId, Patient patient, String complaint) {
        this(visitId, patient, complaint, LocalDateTime.now(), patient == null ? 0 : patient.getTriageLevel(),
                VisitStatus.WAITING, 1, null, patient == null ? null : patient.getAssignedRoom(),
                Collections.emptyList());
    }

    public Visit(String visitId, Patient patient, String complaint, LocalDateTime arrivalTime, int triageLevel,
                 VisitStatus status, int laneOrder, String assignedStaffId, String location,
                 List<TreatmentRecord> careEntries) {

        if (visitId == null || visitId.isBlank()) {
            throw new IllegalArgumentException("Visit ID cannot be empty.");
        }

        if (patient == null) {
            throw new IllegalArgumentException("Visit must be associated with a patient.");
        }

        if (complaint == null || complaint.isBlank()) {
            throw new IllegalArgumentException("Complaint cannot be empty.");
        }
        if (arrivalTime == null) {
            throw new IllegalArgumentException("Visit arrival time cannot be null.");
        }
        if (triageLevel < 1 || triageLevel > 4) {
            throw new IllegalArgumentException("Visit triage level must be from 1 to 4.");
        }
        if (status == null) {
            throw new IllegalArgumentException("Visit status cannot be null.");
        }
        if ((status == VisitStatus.WAITING && laneOrder < 1)
                || (status != VisitStatus.WAITING && laneOrder != 0)) {
            throw new IllegalArgumentException("Waiting Visits need a positive lane order; other states use zero.");
        }
        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("Visit location cannot be empty.");
        }
        if (status == VisitStatus.WAITING && assignedStaffId != null) {
            throw new IllegalArgumentException("A waiting Visit cannot have assigned staff.");
        }
        if (status == VisitStatus.ASSIGNED && (assignedStaffId == null || assignedStaffId.isBlank())) {
            throw new IllegalArgumentException("An assigned Visit must have assigned staff.");
        }
        if (status == VisitStatus.COMPLETED && assignedStaffId != null && assignedStaffId.isBlank()) {
            throw new IllegalArgumentException("A completed Visit cannot have a blank assigned staff ID.");
        }
        if (careEntries == null) {
            throw new IllegalArgumentException("Visit care entries cannot be null.");
        }

        this.visitId = visitId;
        this.patient = patient;
        this.complaint = complaint;
        this.arrivalTime = arrivalTime;
        this.triageLevel = triageLevel;
        this.status = status;
        this.laneOrder = laneOrder;
        this.assignedStaffId = assignedStaffId;
        this.location = location;
        this.careEntries = new ArrayList<>(careEntries);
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

    public int getTriageLevel() {
        return triageLevel;
    }

    public VisitStatus getStatus() {
        return status;
    }

    public int getLaneOrder() {
        return laneOrder;
    }

    public String getAssignedStaffId() {
        return assignedStaffId;
    }

    public String getLocation() {
        return location;
    }

    public List<TreatmentRecord> getCareEntries() {
        return Collections.unmodifiableList(careEntries);
    }

    public void setLaneOrder(int laneOrder) {
        if (status != VisitStatus.WAITING || laneOrder < 1) {
            throw new IllegalArgumentException("Only a waiting Visit can have a positive lane order.");
        }
        this.laneOrder = laneOrder;
    }

    public void assignTo(String staffId, String assignedLocation) {
        if (status != VisitStatus.WAITING) {
            throw new IllegalStateException("Only a waiting Visit can be assigned.");
        }
        if (staffId == null || staffId.isBlank()) {
            throw new IllegalArgumentException("Assigned staff ID cannot be empty.");
        }
        if (assignedLocation == null || assignedLocation.isBlank()) {
            throw new IllegalArgumentException("Assigned location cannot be empty.");
        }
        status = VisitStatus.ASSIGNED;
        laneOrder = 0;
        assignedStaffId = staffId;
        location = assignedLocation;
    }

    public void complete() {
        if (status != VisitStatus.ASSIGNED) {
            throw new IllegalStateException("Only an assigned Visit can be completed.");
        }
        status = VisitStatus.COMPLETED;
        laneOrder = 0;
    }

    public void moveTo(String location) {
        if (status != VisitStatus.ASSIGNED) {
            throw new IllegalStateException("Only an assigned Visit can be moved.");
        }
        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("Visit location cannot be empty.");
        }
        this.location = location;
    }

    public void addCareEntry(TreatmentRecord record) {
        if (record == null || !visitId.equals(record.getVisitId())
                || !patient.getPatientID().equals(record.getPatientID())) {
            throw new IllegalArgumentException("Care entry must reference this Visit and its patient.");
        }
        careEntries.add(record);
    }

    public boolean removeCareEntry(TreatmentRecord record) {
        return careEntries.remove(record);
    }

    @Override
    public String toString() {
        return "Visit ID: " + visitId
                + " | Patient ID: " + patient.getPatientID()
                + " | Patient: " + patient.getFirstName() + " " + patient.getLastName()
                + " | Complaint: " + complaint
                + " | Arrival: " + arrivalTime
                + " | Triage: " + triageLevel
                + " | Status: " + status
                + " | Assigned staff: " + assignedStaffId
                + " | Location: " + location;
    }
}
