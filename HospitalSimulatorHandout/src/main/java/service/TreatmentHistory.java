
package service;

import java.util.List;

import structures.LinkedStack;
import structures.TreatmentRecord;

public class TreatmentHistory {

    private final LinkedStack<TreatmentRecord> allRecords;

    public TreatmentHistory() {
        allRecords = new LinkedStack<>();
    }

    public void addTreatment(
            String patientID,
            String visitID,
            String treatment,
            String timestamp,
            String staffID) {

        TreatmentRecord record = new TreatmentRecord(
                patientID,
                treatment,
                timestamp,
                staffID,
                visitID
        );

        allRecords.push(record);
    }

    public void addTreatment(
            String patientID,
            String treatment,
            String timestamp) {
        addTreatment(patientID, null, treatment, timestamp, null);
    }

    public void addTreatment(
            String patientID,
            String treatment,
            String timestamp,
            String staffID) {
        addTreatment(patientID, null, treatment, timestamp, staffID);
    }

    public TreatmentRecord undoLastAction() {
        return allRecords.pop();
    }

    public List<TreatmentRecord> getRecordsNewestFirst() {
        return allRecords.toList();
    }

    public String displayHistory() {
        return allRecords.toString();
    }

    public boolean isEmpty() {
        return allRecords.isEmpty();
    }

    public int size() {
        return allRecords.size();
    }
}
