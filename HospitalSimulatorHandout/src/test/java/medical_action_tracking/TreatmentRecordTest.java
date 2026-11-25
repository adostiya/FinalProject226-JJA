package medical_action_tracking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TreatmentRecordTest {
    @Test
    void constructorStoresPatientTreatmentAndTimestamp() {
        TreatmentRecord record = new TreatmentRecord("P00001", "X-ray", "2026-09-27 09:15");

        assertEquals("P00001", record.getPatientID());
        assertEquals("X-ray", record.getTreatmentName());
        assertEquals("2026-09-27 09:15", record.getTimestamp());
        assertNull(record.getPerformedBy());
        assertEquals("2026-09-27 09:15 | P00001 | X-ray", record.toString());
    }

    @Test
    void constructorStoresStaffWhoPerformedTreatment() {
        TreatmentRecord record = new TreatmentRecord("P00001", "X-ray", "2026-09-27 09:15", "S03");

        assertEquals("P00001", record.getPatientID());
        assertEquals("X-ray", record.getTreatmentName());
        assertEquals("2026-09-27 09:15", record.getTimestamp());
        assertEquals("S03", record.getPerformedBy());
        assertEquals("2026-09-27 09:15 | P00001 | X-ray", record.toString());
    }

    @Test
    void treatmentRecordStoresPerformedBy() {
        TreatmentRecord record = new TreatmentRecord("P00001", "MRI", "12:00", "S01");
        assertEquals("S01", record.getPerformedBy());
    }
}
