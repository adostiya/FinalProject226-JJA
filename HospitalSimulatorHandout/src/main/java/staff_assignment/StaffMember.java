package staff_assignment;

public class StaffMember implements Comparable<StaffMember> {
    private final String staffId;
    private final String name;
    private final Seniority seniority;
    private int caseLoad;

    public StaffMember(String staffId, String name, Seniority seniority) {
        this(staffId, name, seniority, 0);
    }

    public StaffMember(String staffId, String name, Seniority seniority, int caseLoad) {
        if (caseLoad < 0) {
            throw new IllegalArgumentException("caseLoad must not be negative");
        }
        this.staffId = staffId;
        this.name = name;
        this.seniority = seniority;
        this.caseLoad = caseLoad;
    }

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

    public void setCaseLoad(int caseLoad) {
        if (caseLoad < 0) {
            throw new IllegalArgumentException("caseLoad must not be negative");
        }
        this.caseLoad = caseLoad;
    }

    @Override
    public int compareTo(StaffMember other) {
        int loadOrder = Integer.compare(caseLoad, other.caseLoad);
        return loadOrder != 0 ? loadOrder : staffId.compareTo(other.staffId);
    }

    @Override
    public String toString() {
        return name + " (" + staffId + ", " + seniority + ", load " + caseLoad + ")";
    }
}
