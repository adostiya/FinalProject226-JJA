package persistence;

import java.util.Objects;
import java.util.ArrayList;
import java.util.List;

import medical_action_tracking.EmergencyWaitingRoom;
import medical_action_tracking.TreatmentHistory;
import model.Visit;
import patient_intake.PatientRegistry;
import staff_assignment.StaffRoster;

public final class HospitalSnapshot {
    private final PatientRegistry patients;
    private final EmergencyWaitingRoom waitingRoom;
    private final StaffRoster roster;
    private final TreatmentHistory history;
    private final LayoutData layout;
    private final List<Visit> visits;

    public HospitalSnapshot(PatientRegistry patients, EmergencyWaitingRoom waitingRoom, StaffRoster roster,
                            TreatmentHistory history, LayoutData layout) {
        this(patients, waitingRoom, roster, history, layout, new ArrayList<>());
    }

    public HospitalSnapshot(PatientRegistry patients, EmergencyWaitingRoom waitingRoom, StaffRoster roster,
                            TreatmentHistory history, LayoutData layout, List<Visit> visits) {
        this.patients = Objects.requireNonNull(patients);
        this.waitingRoom = Objects.requireNonNull(waitingRoom);
        this.roster = Objects.requireNonNull(roster);
        this.history = Objects.requireNonNull(history);
        this.layout = Objects.requireNonNull(layout);
        this.visits = new ArrayList<>(Objects.requireNonNull(visits));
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

    public List<Visit> getVisits() {
        return visits;
    }
}
