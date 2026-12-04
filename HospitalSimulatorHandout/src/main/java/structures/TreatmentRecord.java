
package structures;

public class TreatmentRecord {

    private final String patientID;
    private final String visitID;
    private final String treatmentName;
    private final String timestamp;
    private final String performedBy;

    public TreatmentRecord(
            String patientID,
            String treatmentName,
            String timestamp) {
        this(patientID, null, treatmentName, timestamp, null);
    }

    public TreatmentRecord(
            String patientID,
            String treatmentName,
            String timestamp,
            String performedBy) {
        this(patientID, null, treatmentName, timestamp, performedBy);
    }

    public TreatmentRecord(
            String patientID,
            String visitID,
            String treatmentName,
            String timestamp,
            String performedBy) {

        if (patientID == null || patientID.isBlank()
                || treatmentName == null || treatmentName.isBlank()
                || timestamp == null || timestamp.isBlank()) {
            throw new IllegalArgumentException(
                    "All treatment record fields are required.");
        }

        this.patientID = patientID;
        this.visitID = visitID;
        this.treatmentName = treatmentName;
        this.timestamp = timestamp;
        this.performedBy = performedBy;
    }

    public String getPatientID() {
        return patientID;
    }

    public String getVisitID() {
        return visitID;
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
        if (visitID == null) {
            return timestamp + " | "
                    + patientID + " | "
                    + treatmentName;
        }

        return timestamp + " | "
                + patientID + " | "
                + visitID + " | "
                + treatmentName + " | "
                + performedBy;
    }
}
