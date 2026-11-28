package persistence;

import java.util.Objects;

import medical_action_tracking.EmergencyWaitingRoom;
import medical_action_tracking.TreatmentHistory;
import patient_intake.PatientRegistry;
import staff_assignment.StaffRoster;

public final class HospitalSnapshot {
    private final PatientRegistry patients;
    private final EmergencyWaitingRoom waitingRoom;
    private final StaffRoster roster;
    private final TreatmentHistory history;
    private final LayoutData layout;

    public HospitalSnapshot(PatientRegistry patients, EmergencyWaitingRoom waitingRoom, StaffRoster roster,
                            TreatmentHistory history, LayoutData layout) {
        this.patients = Objects.requireNonNull(patients);
        this.waitingRoom = Objects.requireNonNull(waitingRoom);
        this.roster = Objects.requireNonNull(roster);
        this.history = Objects.requireNonNull(history);
        this.layout = Objects.requireNonNull(layout);
    }

    public PatientRegistry getPatients() {
        return patients;
    }

    public EmergencyWaitingRoom getWaitingRoom() {
        return waitingRoom;
    }

    public StaffRoster getRoster() {
        return roster;
    }

    public TreatmentHistory getHistory() {
        return history;
    }

    public LayoutData getLayout() {
        return layout;
    }
}
