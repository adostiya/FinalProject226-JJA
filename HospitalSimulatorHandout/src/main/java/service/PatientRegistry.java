
package hospital.service;

import java.util.Arrays;

import model.Patient;

public class PatientRegistry {

    // Flat array used to store patients.
    private Patient[] patientRegistry;

    // Tracks the actual number of patients stored.
    private int size;

    private static final int INITIAL_CAPACITY = 10;

    public PatientRegistry() {
        patientRegistry = new Patient[INITIAL_CAPACITY];
        size = 0;
    }

    /**
     * Adds a patient to the registry.
     * Expands the array if it is full.
     *
     * @param patient patient to add
     */
    public void addPatient(Patient patient) {

        if (patient == null) {
            return;
        }

        // Prevent duplicate patient IDs.
        if (getPatientByID(patient.getPatientID()) != null) {
            throw new IllegalArgumentException(
                    "Duplicate patient ID: " + patient.getPatientID());
        }

        // Expand the array when full.
        if (size == patientRegistry.length) {
            expandArray();
        }

        patientRegistry[size] = patient;
        size++;
    }

    /**
     * Doubles the array capacity.
     */
    private void expandArray() {
        int newCapacity = patientRegistry.length * 2;

        patientRegistry = Arrays.copyOf(patientRegistry, newCapacity);
    }

    /**
     * Returns a defensive copy of the stored patients.
     *
     * @return array containing all registered patients
     */
    public Patient[] getPatientRegistry() {
        return Arrays.copyOf(patientRegistry, size);
    }

    /**
     * Searches for a patient using their patient ID.
     *
     * @param patientID ID to search for
     * @return matching patient, or null if not found
     */
    public Patient getPatientByID(String patientID) {

        if (patientID == null) {
            return null;
        }

        for (int i = 0; i < size; i++) {
            if (patientID.equals(patientRegistry[i].getPatientID())) {
                return patientRegistry[i];
            }
        }

        return null;
    }

    /**
     * Removes a patient using their patient ID.
     *
     * @param patientID ID of the patient to remove
     * @return true if removed, false otherwise
     */
    public boolean removePatient(String patientID) {

        if (patientID == null) {
            return false;
        }

        for (int i = 0; i < size; i++) {
            if (patientID.equals(patientRegistry[i].getPatientID())) {
                removePatient(i);
                return true;
            }
        }

        return false;
    }

    /**
     * Removes a patient using their array index.
     * Shifts remaining patients to fill the empty position.
     *
     * @param index index of the patient to remove
     * @return removed patient, or null if index is invalid
     */
    public Patient removePatient(int index) {

        if (index < 0 || index >= size) {
            return null;
        }

        Patient removed = patientRegistry[index];

        for (int i = index; i < size - 1; i++) {
            patientRegistry[i] = patientRegistry[i + 1];
        }

        size--;
        patientRegistry[size] = null;

        return removed;
    }

    /**
     * Updates an existing patient using their patient ID.
     *
     * @param updatedPatient patient containing updated information
     * @return true if updated, false if patient was not found
     */
    public boolean updatePatient(Patient updatedPatient) {

        if (updatedPatient == null ||
                updatedPatient.getPatientID() == null) {
            return false;
        }

        for (int i = 0; i < size; i++) {
            if (updatedPatient.getPatientID()
                    .equals(patientRegistry[i].getPatientID())) {

                patientRegistry[i] = updatedPatient;
                return true;
            }
        }

        return false;
    }

    /**
     * Returns the number of patients in the registry.
     */
    public int size() {
        return size;
    }

    /**
     * Checks whether the registry contains any patients.
     */
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public String toString() {
        return "PatientRegistry size=" + size
                + ", patients=" + Arrays.toString(getPatientRegistry());
    }
}
