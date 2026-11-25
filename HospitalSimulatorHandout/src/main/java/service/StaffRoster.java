package service;

import java.util.NoSuchElementException;
import java.util.TreeMap;
import java.util.TreeSet;

import model.Seniority;
import model.StaffMember;
import structures.TreatmentRecord;

public class StaffRoster {

    // Stores treatment assignments so the most recent assignment can be undone.
    private final TreatmentHistory history = new TreatmentHistory();

    // Groups staff by seniority. Each TreeSet sorts staff by workload,
    // then by staff ID.
    private final TreeMap<Seniority, TreeSet<StaffMember>> tiers =
            new TreeMap<>();

    /**
     * Adds a staff member to the appropriate seniority tier.
     * Duplicate staff IDs are not allowed.
     */
    public void addStaff(StaffMember staff) {
        if (staff == null) {
            throw new IllegalArgumentException("Staff member cannot be null.");
        }

        if (findById(staff.getStaffId()) != null) {
            throw new IllegalArgumentException(
                    "Duplicate staffId: " + staff.getStaffId());
        }

        tiers.computeIfAbsent(
                staff.getSeniority(),
                key -> new TreeSet<>()
        ).add(staff);
    }

    /**
     * Assigns the least-loaded qualified staff member.
     * Staff must have the required seniority or higher.
     */
    public StaffMember assign(Seniority required) {
        if (required == null) {
            throw new IllegalArgumentException(
                    "Required seniority cannot be null.");
        }

        StaffMember assignedStaff = null;

        // tailMap includes the required level and all higher levels.
        // Iteration goes from lower to higher seniority.
        for (TreeSet<StaffMember> staffSet :
                tiers.tailMap(required, true).values()) {

            if (staffSet.isEmpty()) {
                continue;
            }

            // The first member has the lowest workload in this tier.
            StaffMember candidate = staffSet.first();

            if (assignedStaff == null
                    || candidate.getCaseLoad()
                    < assignedStaff.getCaseLoad()) {

                assignedStaff = candidate;
            }
        }

        if (assignedStaff == null) {
            throw new NoSuchElementException(
                    "No qualified staff member is available.");
        }

        // Increase workload while keeping the TreeSet correctly ordered.
        changeLoad(assignedStaff, assignedStaff.getCaseLoad() + 1);

        return assignedStaff;
    }

    /**
     * Releases one assignment from a staff member.
     * Workload cannot become negative.
     */
    public void release(StaffMember staff) {
        if (staff == null) {
            return;
        }

        StaffMember rosterMember = findById(staff.getStaffId());

        if (rosterMember == null || rosterMember.getCaseLoad() == 0) {
            return;
        }

        changeLoad(rosterMember, rosterMember.getCaseLoad() - 1);
    }

    /**
     * Returns the total number of staff members.
     */
    public int size() {
        int total = 0;

        for (TreeSet<StaffMember> staffSet : tiers.values()) {
            total += staffSet.size();
        }

        return total;
    }

    /**
     * Displays staff from most senior to least senior.
     * Members within each tier are displayed in TreeSet order.
     */
    public void displayRoster() {
        Seniority[] levels = Seniority.values();

        for (int i = levels.length - 1; i >= 0; i--) {
            Seniority level = levels[i];

            System.out.println(level + ":");

            TreeSet<StaffMember> staffSet = tiers.get(level);

            if (staffSet != null) {
                for (StaffMember staff : staffSet) {
                    System.out.println(" " + staff);
                }
            }
        }
    }

    /**
     * Safely changes a staff member's workload.
     * The member must be removed from the TreeSet before its
     * workload changes, then added back afterward.
     */
    private void changeLoad(StaffMember member, int newLoad) {
        TreeSet<StaffMember> staffSet =
                tiers.get(member.getSeniority());

        if (staffSet == null || !staffSet.remove(member)) {
            throw new IllegalStateException(
                    "Staff member could not be found in their seniority tier.");
        }

        member.setCaseLoad(newLoad);

        staffSet.add(member);
    }

    /**
     * Assigns a staff member to a treatment and records the assignment
     * so it can be undone later.
     */
    public StaffMember assignTreatment(
            String patientID,
            String treatment,
            String timestamp,
            Seniority required) {

        StaffMember assigned = assign(required);

        history.addTreatment(
                patientID,
                treatment,
                timestamp,
                assigned.getStaffId()
        );

        return assigned;
    }

    /**
     * Undoes the most recent treatment assignment and releases
     * the workload from the staff member who performed it.
     *
     * Returns null if there is no assignment to undo.
     */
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

    /**
     * Finds a staff member by ID.
     * Returns null if the ID is not in the roster.
     */
    StaffMember findById(String staffId) {
        if (staffId == null) {
            return null;
        }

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