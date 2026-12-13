package service;

import model.Patient;
// import model.Visit;

public class HospitalWorkflow {

    private final PatientRegistry registry;
    private final EmergencyWaitingRoom waitingRoom;

    public HospitalWorkflow(
            PatientRegistry registry,
            EmergencyWaitingRoom waitingRoom) {

        this.registry = registry;
        this.waitingRoom = waitingRoom;
    }

    public boolean registerPatient(Patient patient) {
        if (patient == null) {
            return false;
        }

        registry.addPatient(patient);

        return waitingRoom.addPatient(patient);
    }

    public Patient callNextPatient() {
        return waitingRoom.nextPatient();
    }
}