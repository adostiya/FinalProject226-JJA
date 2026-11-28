package medical_action_tracking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import patient_intake.Patient;
import patient_intake.PatientRegistry;

class IntakeToWaitingRoomIntegrationTest {
    @Test
    void registeredPatientIsNextInWaitingRoom() {
        Patient patient = new Patient("P00001", "Mara", "Lindqvist", 34, "Ankle sprain", 4,
                "Waiting", "Waiting Room", 8, "INS-10001");
        PatientRegistry registry = new PatientRegistry();
        registry.addPatient(patient);
        EmergencyWaitingRoom waitingRoom = new EmergencyWaitingRoom();

        assertTrue(waitingRoom.addPatient(registry.getPatientByID("P00001")));
        assertEquals("P00001", waitingRoom.nextPatient().getPatientID());
    }
}
