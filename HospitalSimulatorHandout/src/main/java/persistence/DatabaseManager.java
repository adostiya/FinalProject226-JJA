package persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    public static final Path DEFAULT_DATABASE = Paths.get("data", "hospital.db");

    private static final String[] SCHEMA = {
        "CREATE TABLE IF NOT EXISTS patients ("
            + "patient_id TEXT PRIMARY KEY, first_name TEXT, last_name TEXT, age INTEGER, "
            + "chief_complaint TEXT, triage_level INTEGER, current_stage TEXT, assigned_room TEXT, "
            + "arrival_hour INTEGER, insurance_id TEXT, service_minutes INTEGER)",
        "CREATE TABLE IF NOT EXISTS staff ("
            + "staff_id TEXT PRIMARY KEY, name TEXT, seniority TEXT, case_load INTEGER)",
        "CREATE TABLE IF NOT EXISTS treatment_records ("
            + "seq INTEGER PRIMARY KEY AUTOINCREMENT, patient_id TEXT, treatment_name TEXT, "
            + "timestamp TEXT, performed_by TEXT)",
        "CREATE TABLE IF NOT EXISTS waiting_room ("
            + "patient_id TEXT PRIMARY KEY, triage_level INTEGER, lane_position INTEGER)"
    };

    private final Path databaseFile;

    public DatabaseManager() {
        this(DEFAULT_DATABASE);
    }

    public DatabaseManager(Path databaseFile) {
        this.databaseFile = databaseFile;
    }

    public Connection openConnection() throws PersistenceException {
        Connection connection = null;
        try {
            Path parent = databaseFile.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile);
            try (Statement statement = connection.createStatement()) {
                for (String sql : SCHEMA) {
                    statement.executeUpdate(sql);
                }
            }
            return connection;
        } catch (IOException exception) {
            throw new PersistenceException("Could not create the data folder for " + databaseFile + ".", exception);
        } catch (SQLException exception) {
            closeQuietly(connection);
            throw wrap("Could not open the database " + databaseFile, exception);
        }
    }

    public static PersistenceException wrap(String message, SQLException exception) {
        return new PersistenceException(message + ": " + exception.getMessage(), exception);
    }

    private static void closeQuietly(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
                return;
            }
        }
    }
}
