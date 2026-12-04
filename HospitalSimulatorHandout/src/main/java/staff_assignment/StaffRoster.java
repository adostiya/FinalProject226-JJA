package staff_assignment;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.TreeMap;
import java.util.TreeSet;

import medical_action_tracking.TreatmentHistory;
import medical_action_tracking.TreatmentRecord;

public class StaffRoster {
    // Week 3 stack-based history; every assignment is recorded here so it can be undone.
    private final TreatmentHistory history = new TreatmentHistory();

    // Outer map groups staff by seniority; each inner set is sorted by StaffMember's ordering.
    private final TreeMap<Seniority, TreeSet<StaffMember>> tiers = new TreeMap<>();

    // TODO: Add the staff member to the correct tier, and reject a duplicate staffId.
    public void addStaff(StaffMember staff) {
        if (findById(staff.getStaffId()) != null) {
            throw new IllegalArgumentException("Duplication");
        }
        tiers.computeIfAbsent(staff.getSeniority(), key -> new TreeSet<>()).add(staff);
    }

    // TODO: Pick the least-loaded staff member at or above "required", raise their load by 1, and return them.

public StaffMember assign(Seniority required) {

    if (required == null) {
        throw new IllegalArgumentException(
                "Required seniority is required.");
    }

    StaffMember selected = null;

    for (TreeSet<StaffMember> tier :
            tiers.tailMap(required, true).values()) {

        if (tier.isEmpty()) {
            continue;
        }

        StaffMember candidate = tier.first();

        if (selected == null
                || candidate.getCaseLoad()
                    < selected.getCaseLoad()) {

            selected = candidate;
        }

        // Equal workloads retain the lower qualifying seniority.
        // TreeSet.first() already resolves the staff ID tie-breaker.
    }

    if (selected == null) {
        throw new NoSuchElementException(
                "No qualified staff member is available.");
    }

    changeLoad(selected, selected.getCaseLoad() + 1);

    return selected;
}

    // TODO: Lower the staff member's load by 1 (never below 0) and keep the tree ordered.
    public void release(StaffMember staff) {
        int newLoad;
        
        if (staff == null) {
            return;
        }

        StaffMember staffMember = findById(staff.getStaffId());
        if (staffMember == null) {
            return;
        }

        if (staffMember.getCaseLoad()>0) {
            newLoad = staffMember.getCaseLoad() - 1;
        }
        else {
            return;
        }

        changeLoad(staffMember, newLoad);
    }

    // TODO: Return how many staff members are in the roster.
    public int size() {
        int total = 0;

        for (TreeSet<StaffMember> staffSet : tiers.values()) {
            total += staffSet.size();
        }
        return total;
    }

    public List<StaffMember> getAllStaff() {
        List<StaffMember> all = new ArrayList<StaffMember>();
        for (TreeSet<StaffMember> staffSet : tiers.values()) {
            all.addAll(staffSet);
        }
        return all;
    }

    // TODO: Print each tier, most senior first, listing its staff in order.
    public void displayRoster() {
        Seniority[] levels = Seniority.values();
        for (int i = levels.length - 1; i >= 0; i--) {
            Seniority level = levels[i];
            System.out.println(level + ":");
            TreeSet<StaffMember> staffSet = tiers.get(level);
            if (staffSet != null) {
                for (StaffMember staff : staffSet) {
                    System.out.println(" " +staff);
                }
            }
        }
    }

    // TODO: Remove the member, set the new load, then add them back (the only safe way to change a load).
    private void changeLoad(StaffMember member, int newLoad) {
        TreeSet<StaffMember> staffSet = tiers.get(member.getSeniority());

        if (staffSet == null || !staffSet.remove(member)) {
            throw new IllegalStateException();
        }

        member.setCaseLoad(newLoad);
        staffSet.add(member);
    }

    // TODO: Call assign(), record the treatment in history with the chosen staffId, and return that staff member.
    public StaffMember assignTreatment(String patientID, String treatment, String timestamp, Seniority required) {
        StaffMember assigned = assign(required);
        history.addTreatment(patientID, treatment, timestamp, assigned.getStaffId());
        return assigned;
    }

    // TODO: Pop the globally most recent treatment with your Week 3 undo, release whoever performed it, and return them (null if none).
    public StaffMember undoLastAssignment() {
        TreatmentRecord record = history.undoLastAction();

        if (record == null) {
            return null;
        }

        StaffMember staffMember = findById(record.getPerformedBy());
        if (staffMember != null) {
            release(staffMember);
        }

        return staffMember;
    }

    // TODO: Return the staff member with this staffId, or null if they are not in the roster.
    private StaffMember findById(String staffId) {
        for (TreeSet<StaffMember> staffSet : tiers.values()) {
            for (StaffMember staff : staffSet) {
                if (staff.getStaffId().equals(staffId)) {
                    return staff;
                }
            }
        }
        return null;
    }
}
