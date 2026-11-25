
package model;

import java.time.LocalDateTime;

public class TreatmentRecord {

    private final String patientID;
    private final String treatmentName;
    private final LocalDateTime timestamp;
    private final String staffId;
    private final String visitId;

    public TreatmentRecord(String patientID, String treatmentName,
                           LocalDateTime timestamp, String staffId,
                           String visitId) {

        if (patientID == null || patientID.isBlank()) {
            throw new IllegalArgumentException("Patient ID cannot be empty.");
        }

        if (treatmentName == null || treatmentName.isBlank()) {
            throw new IllegalArgumentException("Treatment name cannot be empty.");
        }

        if (timestamp == null) {
            throw new IllegalArgumentException("Timestamp cannot be null.");
        }

        this.patientID = patientID;
        this.treatmentName = treatmentName;
        this.timestamp = timestamp;
        this.staffId = staffId;
        this.visitId = visitId;
    }

    // Getters

    public String getPatientID() {
        return patientID;
    }

    public String getTreatmentName() {
        return treatmentName;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getStaffId() {
        return staffId;
    }

    public String getVisitId() {
        return visitId;
    }

    @Override
    public String toString() {
        return timestamp + " | " + patientID + " | " + treatmentName
                + " | Staff: " + staffId
                + " | Visit: " + visitId;
    }
}
