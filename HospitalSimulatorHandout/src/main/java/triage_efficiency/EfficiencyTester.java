package triage_efficiency;

import patient_intake.Patient;

public class EfficiencyTester {
    public Patient linearSearch(Patient[] patients, String patientID) {
        if (patients == null || patientID == null) {
            return null;
        }
        for (Patient patient : patients) {
            if (patient != null && patientID.equalsIgnoreCase(patient.getPatientID())) {
                return patient;
            }
        }
        return null;
    }

    public Patient binarySearch(Patient[] patients, String patientID) {
        if (patients == null || patientID == null) {
            return null;
        }
        int low = 0;
        int high = patients.length - 1;
        while (low <= high) {
            int middle = low + (high - low) / 2;
            Patient patient = patients[middle];
            if (patient == null) {
                high = middle - 1;
                continue;
            }
            int comparison = patient.getPatientID().compareToIgnoreCase(patientID);
            if (comparison == 0) {
                return patient;
            }
            if (comparison < 0) {
                low = middle + 1;
            } else {
                high = middle - 1;
            }
        }
        return null;
    }

    public Patient logNSearch(Patient[] patients, String patientID) {
        if (patients == null || patientID == null || patients.length == 0) {
            return null;
        }
        if (patients[0] != null && patientID.equalsIgnoreCase(patients[0].getPatientID())) {
            return patients[0];
        }

        int bound = 1;
        while (bound < patients.length && patients[bound] != null
                && patients[bound].getPatientID().compareToIgnoreCase(patientID) < 0) {
            bound *= 2;
        }

        int low = bound / 2;
        int high = Math.min(bound, patients.length - 1);
        while (low <= high) {
            int middle = low + (high - low) / 2;
            Patient patient = patients[middle];
            if (patient == null) {
                high = middle - 1;
                continue;
            }
            int comparison = patient.getPatientID().compareToIgnoreCase(patientID);
            if (comparison == 0) {
                return patient;
            }
            if (comparison < 0) {
                low = middle + 1;
            } else {
                high = middle - 1;
            }
        }
        return null;
    }
}
