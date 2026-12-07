package persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.regex.Pattern;

import patient_intake.Patient;
import staff_assignment.StaffMember;

public final class Validation {
    private static final Pattern PATIENT_ID = Pattern.compile("P\\d{5}");
    private static final Pattern STAFF_ID = Pattern.compile("\\d{5}");
    private static final Pattern TIME = Pattern.compile("([01]\\d|2[0-3]):[0-5]\\d");

    private Validation() {
    }

    public static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    static int requiredInt(ResultSet rows, String column, String recordDescription)
            throws SQLException, PersistenceException {
        int value = rows.getInt(column);
        if (rows.wasNull()) {
            throw new PersistenceException(recordDescription + " has no " + column + " value.");
        }
        return value;
    }

    public static void patient(Patient patient) throws PersistenceException {
        String id = patient.getPatientID();
        if (isBlank(id) || !PATIENT_ID.matcher(id).matches()) {
            throw new PersistenceException("Patient ID must be P followed by exactly 5 digits but was \"" + id + "\".");
        }
        if (isBlank(patient.getFirstName())) {
            throw new PersistenceException("Patient " + id + ": first name must not be empty.");
        }
        if (isBlank(patient.getLastName())) {
            throw new PersistenceException("Patient " + id + ": last name must not be empty.");
        }
        if (patient.getAge() < 0 || patient.getAge() > 120) {
            throw new PersistenceException("Patient " + id + ": age must be between 0 and 120 but was "
                    + patient.getAge() + ".");
        }
        if (isBlank(patient.getChiefComplaint())) {
            throw new PersistenceException("Patient " + id + ": chief complaint must not be empty.");
        }
        if (patient.getTriageLevel() < 1 || patient.getTriageLevel() > 4) {
            throw new PersistenceException("Patient " + id + ": triage level must be between 1 and 4 but was "
                    + patient.getTriageLevel() + ".");
        }
        if (isBlank(patient.getCurrentStage())) {
            throw new PersistenceException("Patient " + id + ": current stage must not be empty.");
        }
        if (isBlank(patient.getAssignedRoom())) {
            throw new PersistenceException("Patient " + id + ": assigned room must not be empty.");
        }
        if (patient.getArrivalHour() < 0 || patient.getArrivalHour() > 23) {
            throw new PersistenceException("Patient " + id + ": arrival hour must be between 0 and 23 but was "
                    + patient.getArrivalHour() + ".");
        }
        if (patient.getServiceMinutes() < 0) {
            throw new PersistenceException("Patient " + id + ": service minutes must not be negative.");
        }
    }

    public static void staff(StaffMember member) throws PersistenceException {
        if (member == null) {
            throw new PersistenceException("Staff member must not be null.");
        }
        String id = member.getStaffId();
        if (isBlank(id) || !STAFF_ID.matcher(id).matches()) {
            throw new PersistenceException("Staff ID must be exactly 5 digits but was \"" + id + "\".");
        }
        if (isBlank(member.getName())) {
            throw new PersistenceException("Staff " + id + ": name must not be empty.");
        }
        if (member.getSeniority() == null) {
            throw new PersistenceException("Staff " + id + ": seniority must not be empty.");
        }
        if (member.getCaseLoad() < 0) {
            throw new PersistenceException("Staff " + id + ": case load must not be negative.");
        }
    }

    public static void treatment(String patientId, String treatmentName, String timestamp)
            throws PersistenceException {
        if (isBlank(patientId)) {
            throw new PersistenceException("Treatment record: patient ID must not be empty.");
        }
        if (isBlank(treatmentName)) {
            throw new PersistenceException("Treatment record for " + patientId + ": treatment must not be empty.");
        }
        if (timestamp == null || !TIME.matcher(timestamp).matches()) {
            throw new PersistenceException("Treatment record for " + patientId
                    + ": timestamp must look like 12:00 but was \"" + timestamp + "\".");
        }
    }
}
