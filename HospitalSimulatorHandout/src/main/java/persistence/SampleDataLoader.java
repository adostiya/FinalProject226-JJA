package persistence;

import medical_action_tracking.EmergencyWaitingRoom;
import medical_action_tracking.TreatmentHistory;
import patient_intake.Patient;
import patient_intake.PatientRegistry;
import staff_assignment.Seniority;
import staff_assignment.StaffMember;
import staff_assignment.StaffRoster;

public final class SampleDataLoader {
    private SampleDataLoader() {
    }

    public static HospitalSnapshot build(LayoutData layout) {
        PatientRegistry patients = new PatientRegistry();
        addPatient(patients, "P00001", "Mara", "Lindqvist", 34, "Ankle sprain", 4, "Waiting", "Waiting Room", 8,
                "INS-10001", 10);
        addPatient(patients, "P00002", "Jonas", "Okafor", 61, "Chest tightness", 2, "Waiting", "Triage", 9,
                "INS-10002", 25);
        addPatient(patients, "P00003", "Priya", "Natarajan", 8, "High fever", 3, "Waiting", "Waiting Room", 9,
                "INS-10003", 15);
        addPatient(patients, "P00004", "Tobias", "Brandt", 47, "Severe bleeding", 1, "Waiting", "Triage", 10,
                "INS-10004", 40);
        addPatient(patients, "P00005", "Elena", "Marchetti", 72, "Shortness of breath", 1, "Waiting", "Triage", 10,
                "INS-10005", 35);
        addPatient(patients, "P00006", "Kwame", "Asante", 29, "Migraine", 3, "In Treatment", "Treatment Room 1", 7,
                "INS-10006", 20);
        addPatient(patients, "P00007", "Sofia", "Hartmann", 55, "Abdominal pain", 2, "In Treatment",
                "Treatment Room 2", 8, "INS-10007", 30);
        addPatient(patients, "P00008", "Liam", "Fitzgerald", 19, "Wrist fracture", 3, "Imaging", "Radiology", 8,
                "INS-10008", 20);

        EmergencyWaitingRoom waitingRoom = new EmergencyWaitingRoom();
        String[] waitingIds = {"P00004", "P00005", "P00002", "P00003", "P00001"};
        for (String id : waitingIds) {
            waitingRoom.addPatient(patients.getPatientByID(id));
        }

        StaffRoster roster = new StaffRoster();
        roster.addStaff(new StaffMember("00001", "Dana Whitfield", Seniority.TECH, 0));
        roster.addStaff(new StaffMember("00002", "Nina Park", Seniority.NURSE, 2));
        roster.addStaff(new StaffMember("00003", "Omar Haddad", Seniority.NURSE, 0));
        roster.addStaff(new StaffMember("00004", "Rita Shah", Seniority.RESIDENT, 1));
        roster.addStaff(new StaffMember("00005", "Victor Almeida", Seniority.ATTENDING, 0));

        TreatmentHistory history = new TreatmentHistory();
        history.addTreatment("P00006", "Initial assessment", "07:15", "00002");
        history.addTreatment("P00007", "Vital signs check", "08:05", "00004");
        history.addTreatment("P00008", "X-ray ordered", "08:30", "00002");
        history.addTreatment("P00007", "ECG recorded", "08:40", "00004");
        history.addTreatment("P00006", "Pain relief", "12:00", "00002");

        return new HospitalSnapshot(patients, waitingRoom, roster, history, layout);
    }

    private static void addPatient(PatientRegistry registry, String id, String first, String last, int age,
                                   String complaint, int triage, String stage, String room, int arrivalHour,
                                   String insurance, int serviceMinutes) {
        Patient patient = new Patient(id, first, last, age, complaint, triage, stage, room, arrivalHour, insurance);
        patient.setServiceMinutes(serviceMinutes);
        registry.addPatient(patient);
    }
}
