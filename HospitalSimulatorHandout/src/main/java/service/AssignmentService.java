package service;

import model.StaffMember;
import model.Seniority;
import structures.TreatmentRecord;

public class AssignmentService {

    private final StaffRoster staffRoster;
    private final TreatmentHistory history;

    public AssignmentService(
            StaffRoster staffRoster,
            TreatmentHistory history) {

        this.staffRoster = staffRoster;
        this.history = history;
    }

    public StaffMember assignTreatment(
            String patientID,
            String treatment,
            String timestamp,
            Seniority required) {

        StaffMember staff =
                staffRoster.assign(required);

        history.addTreatment(
                patientID,
                treatment,
                timestamp,
                staff.getStaffId()
        );

        return staff;
    }

    public StaffMember undoLastAssignment() {
        TreatmentRecord record = history.undoLastAction();

        if (record == null) {
            return null;
        }

        StaffMember staff =
                staffRoster.findById(record.getPerformedBy());

        if (staff != null) {
            staffRoster.release(staff);
        }

        return staff;
    }
}