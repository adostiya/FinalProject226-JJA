package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import model.Visit;
import model.VisitStatus;
import patient_intake.Patient;

class VisitWorkflowTest {
    @Test
    void completedVisitCannotBeAssignedAgain() {

        Patient patient = createTestPatient();

        Visit visit = new Visit("V001", patient, patient.getChiefComplaint());

        visit.assignTo("S001", "Treatment Room 1");
        visit.complete();

        assertEquals(
            VisitStatus.COMPLETED,
            visit.getStatus()
        );

        assertThrows(
            IllegalStateException.class,
            () -> visit.assignTo("S002", "Treatment Room 1")
        );
    }

    private Patient createTestPatient() {
        return new Patient(
                "P001",
                "Test",
                "Patient",
                30,
                "Chest pain",
                2,
                "Waiting",
                "Waiting Room",
                9,
                "TEST");
    }
}