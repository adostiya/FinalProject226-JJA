package hospital.service;

import model.TreatmentRecord;
import structures.LinkedStack;

public class TreatmentHistory {

    private final LinkedStack<TreatmentRecord> allRecords;

    public TreatmentHistory() {
        allRecords = new LinkedStack<>();
    }

    /**
     * Add a treatment record without an assigned staff member.
     */
    public void addTreatment(String patientID, String treatment, String timestamp) {
        TreatmentRecord record = new TreatmentRecord(
                patientID,
                treatment,
                timestamp
        );

        allRecords.push(record);
    }

    /**
     * Add a treatment record with the ID of the staff member
     * who performed the treatment.
     */
    public void addTreatment(String patientID, String treatment,
                             String timestamp, String staffId) {
        TreatmentRecord record = new TreatmentRecord(
                patientID,
                treatment,
                timestamp,
                staffId
        );

        allRecords.push(record);
    }

    /**
     * Remove and return the newest treatment record.
     *
     * @return the newest record, or null if the history is empty
     */
    public TreatmentRecord undoLastAction() {
        return allRecords.pop();
    }

    /**
     * Display the complete treatment history, newest first,
     * without modifying the stack.
     *
     * @return the treatment history as a String
     */
    public String displayHistory() {
        return allRecords.toString();
    }

    /**
     * Check whether the treatment history is empty.
     */
    public boolean isEmpty() {
        return allRecords.isEmpty();
    }

    /**
     * Return the number of treatment records.
     */
    public int size() {
        return allRecords.size();
    }
}