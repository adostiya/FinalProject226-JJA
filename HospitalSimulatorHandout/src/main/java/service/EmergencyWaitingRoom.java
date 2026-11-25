
package service;

import model.Patient;
import structures.LinkedQueue;

public class EmergencyWaitingRoom {

    private final LinkedQueue<Patient> level1;
    private final LinkedQueue<Patient> level2;
    private final LinkedQueue<Patient> level3;
    private final LinkedQueue<Patient> level4;

    private final int capacity;

    public EmergencyWaitingRoom(int capacity) {

        if (capacity < 0) {
            throw new IllegalArgumentException("Capacity cannot be negative.");
        }

        level1 = new LinkedQueue<>();
        level2 = new LinkedQueue<>();
        level3 = new LinkedQueue<>();
        level4 = new LinkedQueue<>();

        this.capacity = capacity;
    }

    public EmergencyWaitingRoom() {
        this(Integer.MAX_VALUE);
    }

    /**
     * Adds a patient to the FIFO queue matching their triage level.
     *
     * @param patient patient being added
     * @return true if added; false if invalid or the lane is full
     */
    public boolean addPatient(Patient patient) {

        if (patient == null ||
                patient.getTriageLevel() < 1 ||
                patient.getTriageLevel() > 4) {
            return false;
        }

        LinkedQueue<Patient> targetLane;

        switch (patient.getTriageLevel()) {
            case 1:
                targetLane = level1;
                break;
            case 2:
                targetLane = level2;
                break;
            case 3:
                targetLane = level3;
                break;
            case 4:
                targetLane = level4;
                break;
            default:
                return false;
        }

        if (targetLane.size() >= capacity) {
            return false;
        }

        targetLane.enqueue(patient);
        return true;
    }

    /**
     * Removes the next patient according to triage priority.
     * Level 1 has the highest priority, followed by levels 2, 3, and 4.
     *
     * Patients within each lane are processed FIFO.
     *
     * @return next patient, or null if the waiting room is empty
     */
    public Patient nextPatient() {

        if (!level1.isEmpty()) {
            return level1.dequeue();
        }

        if (!level2.isEmpty()) {
            return level2.dequeue();
        }

        if (!level3.isEmpty()) {
            return level3.dequeue();
        }

        if (!level4.isEmpty()) {
            return level4.dequeue();
        }

        return null;
    }

    /**
     * Checks whether all triage queues are empty.
     */
    public boolean isEmpty() {
        return level1.isEmpty()
                && level2.isEmpty()
                && level3.isEmpty()
                && level4.isEmpty();
    }

    /**
     * Returns the total number of patients waiting.
     */
    public int size() {
        return level1.size()
                + level2.size()
                + level3.size()
                + level4.size();
    }

    /**
     * Returns the maximum capacity of each individual triage lane.
     */
    public int getCapacity() {
        return capacity;
    }
}
