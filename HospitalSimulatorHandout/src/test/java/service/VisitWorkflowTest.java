package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import model.Patient;
import model.Visit;

class VisitWorkflowTest {
    @Test
    void completedVisitCannotBeAssignedAgain() {

        Patient patient = createTestPatient();

        Visit visit = new Visit(patient);

        visit.assign("S001");
        visit.complete();

        assertEquals(
            Visit.Status.COMPLETED,
            visit.getStatus()
        );

        assertThrows(
            IllegalStateException.class,
            () -> visit.assign("S002")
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
                null,
                9,
                "TEST");
    }
}