package Gui;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import javax.swing.SwingUtilities;

/** Application entry point for the desktop or browser hospital application. */
public final class App {
    private App() {
    }

    public static void main(String[] args) {
        try {
            BrowserHospitalService hospital = new BrowserHospitalService();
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
}