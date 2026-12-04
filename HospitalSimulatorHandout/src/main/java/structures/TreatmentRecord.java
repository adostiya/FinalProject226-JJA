package structures;

public class TreatmentRecord {
    private String patientID;
    private String treatmentName;
    private String timestamp;
    private String performedBy;
    private String visitId;

    public TreatmentRecord(String patientID, String treatmentName, String timestamp) {
        this.patientID = patientID;
        this.treatmentName = treatmentName;
        this.timestamp = timestamp;
    }

    public TreatmentRecord(String patientID, String treatmentName, String timestamp, String performedBy) {
        this(patientID, treatmentName, timestamp, performedBy, null);
    }

    public TreatmentRecord(String patientID, String treatmentName, String timestamp, String performedBy,
                           String visitId) {
        this.patientID = patientID;
        this.treatmentName = treatmentName;
        this.timestamp = timestamp;
        this.performedBy = performedBy;
        this.visitId = visitId;
    }

    public String getPatientID() {
        // TODO: Return the patient ID.
        return patientID;
    }

    public String getTreatmentName() {
        // TODO: Return the treatment description.
        return treatmentName;
    }

    public String getTimestamp() {
        // TODO: Return the timestamp.
        return timestamp;
    }

    public String getPerformedBy() {
        return performedBy;
    }

    public String getVisitId() {
        return visitId;
    }

    @Override
    public String toString() {
        // TODO: Return "timestamp | patientID | treatmentName".
        return timestamp + " | " + patientID + " | " + treatmentName;
    }
}
