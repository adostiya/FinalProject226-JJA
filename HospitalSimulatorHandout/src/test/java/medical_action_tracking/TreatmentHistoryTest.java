package medical_action_tracking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TreatmentHistoryTest {
    @Test
    void displayReturnsWholeLogNewestFirstWithoutChangingStack() {
        TreatmentHistory history = new TreatmentHistory();
        history.addTreatment("P00001", "Assessment", "2026-09-27 09:00");
        history.addTreatment("P00002", "X-ray", "2026-09-27 09:05");
        history.addTreatment("P00001", "Medication", "2026-09-27 09:10");

        String displayed = history.displayHistory();

        assertEquals("[2026-09-27 09:10 | P00001 | Medication, "
            + "2026-09-27 09:05 | P00002 | X-ray, "
            + "2026-09-27 09:00 | P00001 | Assessment]", displayed);
        assertEquals("Medication", history.undoLastAction().getTreatmentName());
        assertEquals("[2026-09-27 09:05 | P00002 | X-ray, "
            + "2026-09-27 09:00 | P00001 | Assessment]", history.displayHistory());
    }

    @Test
    void undoRemovesOnlyTheGloballyNewestRecord() {
        TreatmentHistory history = new TreatmentHistory();
        history.addTreatment("P00002", "P00002 older", "2026-09-27 09:00");
        history.addTreatment("P00001", "P00001 action", "2026-09-27 09:05");
        history.addTreatment("P00003", "P00003 newer", "2026-09-27 09:10");

        TreatmentRecord removed = history.undoLastAction();

        assertEquals("P00003 newer", removed.getTreatmentName());
        assertEquals("P00001 action", history.undoLastAction().getTreatmentName());
        assertEquals("P00002 older", history.undoLastAction().getTreatmentName());
    }

    @Test
    void emptyLogDisplaysEmptyAndUndoReturnsNull() {
        TreatmentHistory history = new TreatmentHistory();

        assertEquals("[]", history.displayHistory());
        assertNull(history.undoLastAction());
    }

    @Test
    void fourArgumentAddTreatmentStoresStaffIdAndThreeArgumentOverloadStillWorks() {
        TreatmentHistory history = new TreatmentHistory();
        history.addTreatment("P00001", "Assessment", "2026-09-27 09:00");
        history.addTreatment("P00002", "X-ray", "2026-09-27 09:05", "S03");

        TreatmentRecord assigned = history.undoLastAction();

        assertEquals("P00002", assigned.getPatientID());
        assertEquals("S03", assigned.getPerformedBy());
        assertEquals("X-ray", assigned.getTreatmentName());
        assertNull(history.undoLastAction().getPerformedBy());
    }
}
