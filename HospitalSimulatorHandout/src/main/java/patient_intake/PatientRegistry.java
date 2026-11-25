package patient_intake;

import java.util.Arrays;

public class PatientRegistry {
    private static final int INITIAL_CAPACITY = 10;

    private Patient[] patientRegistry = new Patient[INITIAL_CAPACITY];
    private int size;

    public void addPatient(Patient patient) {
        if (patient == null) {
            return;
        }
        if (size == patientRegistry.length) {
            patientRegistry = Arrays.copyOf(patientRegistry, patientRegistry.length * 2);
        }
        patientRegistry[size++] = patient;
    }

    public Patient[] getPatientRegistry() {
        return Arrays.copyOf(patientRegistry, size);
    }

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

    public boolean removePatient(String patientID) {
        for (int i = 0; i < size; i++) {
            if (patientRegistry[i].getPatientID().equals(patientID)) {
                removePatient(i);
                return true;
            }
        }
        return false;
    }

    public Patient removePatient(int index) {
        if (index < 0 || index >= size) {
            return null;
        }
        Patient removed = patientRegistry[index];
        System.arraycopy(patientRegistry, index + 1, patientRegistry, index, size - index - 1);
        patientRegistry[--size] = null;
        return removed;
    }

    public boolean updatePatient(Patient updatedPatient) {
        if (updatedPatient == null || updatedPatient.getPatientID() == null) {
            return false;
        }
        for (int i = 0; i < size; i++) {
            if (updatedPatient.getPatientID().equals(patientRegistry[i].getPatientID())) {
                patientRegistry[i] = updatedPatient;
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return "PatientRegistry size=" + size + ", patients=" + Arrays.toString(getPatientRegistry());
    }
}
