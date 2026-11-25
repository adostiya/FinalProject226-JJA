
package model;

public class StaffMember implements Comparable<StaffMember> {

    private final String staffId;
    private final String name;
    private final Seniority seniority;
    private int caseLoad;

    public StaffMember(String staffId, String name, Seniority seniority) {
        this.staffId = staffId;
        this.name = name;
        this.seniority = seniority;
        this.caseLoad = 0;
    }

<<<<<<< HEAD:HospitalSimulatorHandout/src/main/java/model/StaffMember.java
    // Getters
=======
    public StaffMember(String staffId, String name, Seniority seniority, int caseLoad) {
        this(staffId, name, seniority);
        if (caseLoad < 0) {
            throw new IllegalArgumentException("caseLoad must not be negative");
        }
        this.caseLoad = caseLoad;
    }
>>>>>>> origin/persistence:HospitalSimulatorHandout/src/main/java/staff_assignment/StaffMember.java

    public String getStaffId() {
        return staffId;
    }

    public String getName() {
        return name;
    }

    public Seniority getSeniority() {
        return seniority;
    }

    public int getCaseLoad() {
        return caseLoad;
    }

    // Update staff workload

    public void setCaseLoad(int caseLoad) {
        if (caseLoad >= 0) {
            this.caseLoad = caseLoad;
        }
    }

    // Compare staff by workload, then staff ID

    @Override
    public int compareTo(StaffMember other) {
        int compareLoad = Integer.compare(this.caseLoad, other.caseLoad);

        if (compareLoad != 0) {
            return compareLoad;
        }

        return this.staffId.compareTo(other.staffId);
    }

    // Display staff information

    @Override
    public String toString() {
        return name + " (" + staffId + ", " + seniority +
                ", load " + caseLoad + ")";
    }
}
