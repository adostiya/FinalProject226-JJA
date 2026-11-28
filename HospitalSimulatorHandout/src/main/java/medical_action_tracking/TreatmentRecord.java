package medical_action_tracking;

public class TreatmentRecord extends structures.TreatmentRecord {
    public TreatmentRecord(String patientID, String treatmentName, String timestamp) {
        super(patientID, treatmentName, timestamp);
    }

    public TreatmentRecord(String patientID, String treatmentName, String timestamp, String performedBy) {
        super(patientID, treatmentName, timestamp, performedBy);
    }
}
