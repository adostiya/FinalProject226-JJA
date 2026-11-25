
package model;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

import service.PatientRegistry;

public class Main {

    public static void main(String[] args) {

        String filePath = "src/main/java/model/patients.csv";
        PatientRegistry patients = new PatientRegistry();

        try (Scanner fileReader = new Scanner(new File(filePath))) {

            // Skip the CSV header.
            if (fileReader.hasNextLine()) {
                fileReader.nextLine();
            }

            while (fileReader.hasNextLine()) {

                String line = fileReader.nextLine();
                String[] parts = line.split(",");

                // Parse the patient fields.
                String patientID = parts[0];
                String fullName = parts[1];
                int age = Integer.parseInt(parts[2]);
                String chiefComplaint = parts[3];
                int triageLevel = Integer.parseInt(parts[4]);
                String currentStage = parts[5];
                String assignedRoom = parts[6];
                int arrivalHour = Integer.parseInt(parts[7]);
                String insuranceID = parts[8];

                // Split the full name.
                String[] nameParts = fullName.split(" ");

                String firstName = nameParts[0];
                String lastName = "";

                if (nameParts.length > 1) {
                    lastName = nameParts[1];
                }

                // Create a Patient object.
                Patient patient = new Patient(
                    patientID,
                    firstName,
                    lastName,
                    age,
                    chiefComplaint,
                    triageLevel,
                    currentStage,
                    assignedRoom,
                    arrivalHour,
                    insuranceID
                );

                // Add patient to the registry.
                patients.addPatient(patient);
            }

            // Display the completed registry.
            System.out.println("Completed registry:");
            System.out.println(patients.toString());

        } catch (FileNotFoundException exception) {

            // Report a missing input file.
            System.out.println("Error! Missing input file");
        }
    }
}
