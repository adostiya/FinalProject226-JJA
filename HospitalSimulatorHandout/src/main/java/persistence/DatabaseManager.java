package persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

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
            + "timestamp TEXT, performed_by TEXT, visit_id TEXT)",
        "CREATE TABLE IF NOT EXISTS visits ("
            + "visit_id TEXT PRIMARY KEY, patient_id TEXT NOT NULL, complaint TEXT NOT NULL, "
            + "arrival_time TEXT NOT NULL, triage_level INTEGER NOT NULL, status TEXT NOT NULL, "
            + "lane_order INTEGER NOT NULL, assigned_staff_id TEXT, location TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS gui_assignments ("
            + "patient_id TEXT PRIMARY KEY, staff_id TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS waiting_room ("
            + "patient_id TEXT PRIMARY KEY, triage_level INTEGER, lane_position INTEGER)"
    };
    private static final String[] PATIENT_ID_TABLES = {
        "patients", "treatment_records", "gui_assignments", "waiting_room", "visits"
    };
    private static final Pattern LEGACY_PATIENT_ID = Pattern.compile("P\\d{3}");
    private static final Pattern NUMERIC_PATIENT_ID = Pattern.compile("P\\d+");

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
            ensureColumn(connection, "treatment_records", "visit_id", "TEXT");
            migrateLegacyPatientIds(connection);
            return connection;
        } catch (IOException exception) {
            throw new PersistenceException("Could not create the data folder for " + databaseFile + ".", exception);
        } catch (SQLException exception) {
            closeQuietly(connection);
            throw wrap("Could not open the database " + databaseFile, exception);
        }
    }

    private static void ensureColumn(Connection connection, String table, String column, String type)
            throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (columns.next()) {
                if (column.equals(columns.getString("name"))) {
                    return;
                }
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
        }
    }

    private static void migrateLegacyPatientIds(Connection connection) throws SQLException {
        boolean originalAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            Set<String> usedIds = new HashSet<>();
            List<String> legacyIds = new ArrayList<>();
            int nextSequence = 1;
            try (Statement statement = connection.createStatement();
                 ResultSet rows = statement.executeQuery("SELECT patient_id FROM patients ORDER BY patient_id")) {
                while (rows.next()) {
                    String id = rows.getString(1);
                    usedIds.add(id);
                    if (LEGACY_PATIENT_ID.matcher(id).matches()) {
                        legacyIds.add(id);
                    }
                    if (NUMERIC_PATIENT_ID.matcher(id).matches()) {
                        try {
                            nextSequence = Math.max(nextSequence, Integer.parseInt(id.substring(1)) + 1);
                        } catch (NumberFormatException ignored) {
                            throw new SQLException("Cannot migrate patient IDs because an existing ID is too large.");
                        }
                    }
                }
            }

            Map<String, String> migrations = new LinkedHashMap<>();
            for (String id : legacyIds) {
                String target = String.format(Locale.ROOT, "P%05d", Integer.parseInt(id.substring(1)));
                if (usedIds.contains(target)) {
                    while (nextSequence <= 99999
                            && usedIds.contains(String.format(Locale.ROOT, "P%05d", nextSequence))) {
                        nextSequence++;
                    }
                    if (nextSequence > 99999) {
                        throw new SQLException("Cannot migrate patient ID " + id + ": no five-digit ID is available.");
                    }
                    target = String.format(Locale.ROOT, "P%05d", nextSequence++);
                }
                usedIds.add(target);
                migrations.put(id, target);
            }

            for (String table : PATIENT_ID_TABLES) {
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE " + table + " SET patient_id = ? WHERE patient_id = ?")) {
                    for (String legacyId : migrations.keySet()) {
                        update.setString(1, "__patient_id_migration__" + legacyId);
                        update.setString(2, legacyId);
                        update.executeUpdate();
                    }
                }
            }
            for (String table : PATIENT_ID_TABLES) {
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE " + table + " SET patient_id = ? WHERE patient_id = ?")) {
                    for (Map.Entry<String, String> migration : migrations.entrySet()) {
                        update.setString(1, migration.getValue());
                        update.setString(2, "__patient_id_migration__" + migration.getKey());
                        update.executeUpdate();
                    }
                }
            }
            connection.commit();
        } catch (SQLException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(originalAutoCommit);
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
