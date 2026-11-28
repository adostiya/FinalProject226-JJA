// package staff_assignment;

// public class Main {
//     //TODO, create a main file to demonstrate your roster: add staff, assign treatments, undo one, release cases,
//     //and show each treatment's performedBy staffId
//     public static void main(String[] args) {
//         StaffRoster roster = new StaffRoster();

//         StaffMember tech1 = new StaffMember("00001", "tech1", Seniority.TECH);
//         StaffMember nurse1 = new StaffMember("00002", "nurse1", Seniority.NURSE);
//         StaffMember nurse2 = new StaffMember("00003", "nurse2", Seniority.NURSE);
//         StaffMember nurse3 = new StaffMember("00004", "nurse3", Seniority.NURSE);
//         StaffMember resident1 = new StaffMember("00005", "resident1", Seniority.RESIDENT);
//         StaffMember attending1 = new StaffMember("00009", "attending1", Seniority.ATTENDING);

//         roster.addStaff(tech1);
//         roster.addStaff(nurse1);
//         roster.addStaff(nurse2);
//         roster.addStaff(nurse3);
//         roster.addStaff(resident1);
//         roster.addStaff(attending1);

//         roster.displayRoster();

//         StaffMember assigned1 = roster.assignTreatment("P00001", "Check In", "12:00", Seniority.NURSE);
//         System.out.println(assigned1.getStaffId());

//         StaffMember assigned2 = roster.assignTreatment("P00002", "MRI", "11:00", Seniority.RESIDENT);
//         System.out.println(assigned2.getStaffId());

//         roster.displayRoster();

//         System.out.println(roster.undoLastAssignment().getName());

//         System.out.println(assigned1.getCaseLoad());
//         roster.release(assigned1);
//         System.out.println(assigned1.getCaseLoad());

//         roster.displayRoster();
        
//         System.out.println(roster.size());
//     }
// }

//Not currently being used
