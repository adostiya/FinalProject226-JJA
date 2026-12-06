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

    public void addStaff(StaffMember staff) {
        if (findById(staff.getStaffId()) != null) {
            throw new IllegalArgumentException("Duplication");
        }
        tiers.computeIfAbsent(staff.getSeniority(), key -> new TreeSet<>()).add(staff);
    }

    public StaffMember assign(Seniority required) {
        if (required == null) {
            throw new IllegalArgumentException("Required seniority is required.");
        }

        StaffMember selected = null;
        for (TreeSet<StaffMember> tier : tiers.tailMap(required, true).values()) {
            if (tier.isEmpty()) {
                continue;
            }
            StaffMember candidate = tier.first();
            if (selected == null || candidate.getCaseLoad() < selected.getCaseLoad()) {
                selected = candidate;
            }
        }

        if (selected == null) {
            throw new NoSuchElementException("No qualified staff member is available.");
        }

        changeLoad(selected, selected.getCaseLoad() + 1);
        return selected;
    }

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

    private void changeLoad(StaffMember member, int newLoad) {
        TreeSet<StaffMember> staffSet = tiers.get(member.getSeniority());

        if (staffSet == null || !staffSet.remove(member)) {
            throw new IllegalStateException();
        }

        member.setCaseLoad(newLoad);
        staffSet.add(member);
    }

    public StaffMember assignTreatment(String patientID, String treatment, String timestamp, Seniority required) {
        StaffMember assigned = assign(required);
        history.addTreatment(patientID, treatment, timestamp, assigned.getStaffId());
        return assigned;
    }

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
