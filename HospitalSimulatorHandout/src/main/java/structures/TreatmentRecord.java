package structures;

public class TreatmentRecord {
    private final String patientID;
    private final String visitId;
    private final String treatmentName;
    private final String timestamp;
    private final String performedBy;

    public TreatmentRecord(String patientID, String treatmentName, String timestamp) {
        this(patientID, treatmentName, timestamp, null, null);
    }

    public TreatmentRecord(String patientID, String treatmentName, String timestamp, String performedBy) {
        this(patientID, treatmentName, timestamp, performedBy, null);
    }

    public TreatmentRecord(String patientID, String treatmentName, String timestamp, String performedBy,
                           String visitId) {
        if (patientID == null || patientID.isBlank()
                || treatmentName == null || treatmentName.isBlank()
                || timestamp == null || timestamp.isBlank()) {
            throw new IllegalArgumentException("All treatment record fields are required.");
        }

        this.patientID = patientID;
        this.visitId = visitId;
        this.treatmentName = treatmentName;
        this.timestamp = timestamp;
        this.performedBy = performedBy;
    }

    public String getPatientID() {
        return patientID;
    }

    public String getVisitID() {
        return visitId;
    }

    public String getVisitId() {
        return visitId;
    }

    public String getTreatmentName() {
        return treatmentName;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public String getPerformedBy() {
        return performedBy;
    }

    @Override
    public String toString() {
        if (visitId == null) {
            return timestamp + " | "
                    + patientID + " | "
                    + treatmentName;
        }

        return timestamp + " | "
                + patientID + " | "
                + visitId + " | "
                + treatmentName + " | "
                + performedBy;
    }
}
