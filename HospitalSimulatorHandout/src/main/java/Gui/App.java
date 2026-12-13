package Gui;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.SwingUtilities;

/** Application entry point for the desktop or browser hospital application. */
public final class App {
    private App() {
    }

    public static void main(String[] args) {
        try {
            configureDataRoot();
            BrowserHospitalService hospital = BrowserHospitalService.withEmptyStart();
            System.out.println(hospital.getLayoutSummary());
            if (GraphicsEnvironment.isHeadless()) {
                WebApp.start(hospital);
            } else {
                SwingUtilities.invokeLater(() -> new MainFrame(hospital).setVisible(true));
            }
        } catch (IOException exception) {
            System.err.println("Could not start the hospital GUI: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static void configureDataRoot() {
        if (System.getProperty("hospital.root") != null) return;
        Path workingDirectory = Path.of("").toAbsolutePath().normalize();
        if (Files.isDirectory(workingDirectory.resolve("data").resolve("sample"))) return;
        Path projectDirectory = workingDirectory.resolve("HospitalSimulatorHandout");
        if (Files.isDirectory(projectDirectory.resolve("data").resolve("sample"))) {
            System.setProperty("hospital.root", projectDirectory.toString());
        }
    }
}