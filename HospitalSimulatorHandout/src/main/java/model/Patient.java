
package model;

public class Patient extends Person {

    private String patientID;
    private String chiefComplaint;
    private int triageLevel;
    private String currentStage;
    private String assignedRoom;
    private int arrivalHour;
    private String insuranceID;
    private int serviceMinutes;

    public Patient(String patientID, String firstName, String lastName, int age,
                   String chiefComplaint, int triageLevel, String currentStage,
                   String assignedRoom, int arrivalHour, String insuranceID) {

        super(firstName, lastName, age);

        this.patientID = patientID;
        this.chiefComplaint = chiefComplaint;
        this.triageLevel = triageLevel;
        this.currentStage = currentStage;
        this.assignedRoom = assignedRoom;
        this.arrivalHour = arrivalHour;
        this.insuranceID = insuranceID;
        this.serviceMinutes = 0;
    }

    // Getters

    public String getPatientID() {
        return patientID;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public int getAge() {
        return age;
    }

    public String getChiefComplaint() {
        return chiefComplaint;
    }

    public int getTriageLevel() {
        return triageLevel;
    }

    public String getCurrentStage() {
        return currentStage;
    }

    public String getAssignedRoom() {
        return assignedRoom;
    }

    public int getArrivalHour() {
        return arrivalHour;
    }

    public String getInsuranceID() {
        return insuranceID;
    }

    public int getServiceMinutes() {
        return serviceMinutes;
    }

    // Setters

    public void setPatientID(String patientID) {
        this.patientID = patientID;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public void setAge(int age) {
        if (age >= 0 && age <= 120) {
            this.age = age;
        }
    }

    public void setChiefComplaint(String chiefComplaint) {
        this.chiefComplaint = chiefComplaint;
    }

    public void setTriageLevel(int triageLevel) {
        if (triageLevel >= 1 && triageLevel <= 4) {
            this.triageLevel = triageLevel;
        }
    }

    public void setCurrentStage(String currentStage) {
        this.currentStage = currentStage;
    }

    public void setAssignedRoom(String assignedRoom) {
        this.assignedRoom = assignedRoom;
    }

    public void setArrivalHour(int arrivalHour) {
        if (arrivalHour >= 0 && arrivalHour <= 23) {
            this.arrivalHour = arrivalHour;
        }
    }

    public void setInsuranceID(String insuranceID) {
        this.insuranceID = insuranceID;
    }

    public void setServiceMinutes(int serviceMinutes) {
        if (serviceMinutes >= 0) {
            this.serviceMinutes = serviceMinutes;
        }
    }

    // Display patient information

    @Override
    public String toString() {
        return "Patient{" +
                "patientID='" + patientID + '\'' +
                ", name='" + firstName + " " + lastName + '\'' +
                ", age=" + age +
                ", chiefComplaint='" + chiefComplaint + '\'' +
                ", triageLevel=" + triageLevel +
                ", currentStage='" + currentStage + '\'' +
                ", assignedRoom='" + assignedRoom + '\'' +
                ", arrivalHour=" + arrivalHour +
                ", insuranceID='" + insuranceID + '\'' +
                ", serviceMinutes=" + serviceMinutes +
                '}';
    }
}
