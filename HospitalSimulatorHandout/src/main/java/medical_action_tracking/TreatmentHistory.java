package medical_action_tracking;

import java.util.List;

public class TreatmentHistory {
    private LinkedStack<TreatmentRecord> allRecords;

    public TreatmentHistory() {
        allRecords = new LinkedStack<>();
    }

    public TreatmentRecord addTreatment(String patientID, String treatment, String timestamp) {
        // This is a small worked example: create the record, then push it on the stack.
        TreatmentRecord record = new TreatmentRecord(patientID, treatment, timestamp);
        allRecords.push(record);
        return record;
    }

    public TreatmentRecord addTreatment(String patientID, String treatment, String timestamp, String performedBy) {
        TreatmentRecord record = new TreatmentRecord(patientID, treatment, timestamp, performedBy);
        allRecords.push(record);
        return record;
    }

    public TreatmentRecord addTreatment(String patientID, String treatment, String timestamp, String performedBy,
                                        String visitId) {
        TreatmentRecord record = new TreatmentRecord(patientID, treatment, timestamp, performedBy, visitId);
        allRecords.push(record);
        return record;
    }

    /**
     * Remove and return the newest record in the hospital-wide log.
     *
     * @return the newest record, or null when the log is empty
     */
    public TreatmentRecord undoLastAction() {
        return allRecords.pop();
    }

    /**
     * Return the complete log newest-first without changing the stack.
     */
    public String displayHistory() {
        return allRecords.toString();
    }

    public List<TreatmentRecord> getRecordsNewestFirst() {
        return allRecords.toList();
    }
}
