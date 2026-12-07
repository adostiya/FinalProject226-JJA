package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.sql.Connection;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import staff_assignment.Seniority;
import staff_assignment.StaffMember;
import staff_assignment.StaffRoster;

class StaffPersistenceTest {
    @TempDir
    Path tempDir;

    @Test
    void caseLoadSurvivesSaveAndLoad() throws Exception {
        DatabaseManager database = new DatabaseManager(tempDir.resolve("test.db"));
        StaffRepository repository = new StaffRepository();
        StaffRoster roster = new StaffRoster();
        roster.addStaff(new StaffMember("00001", "Dana Whitfield", Seniority.TECH, 0));
        roster.addStaff(new StaffMember("00002", "Nina Park", Seniority.NURSE, 3));

        try (Connection connection = database.openConnection()) {
            repository.saveAll(connection, roster);
        }
        StaffRoster loaded;
        try (Connection connection = database.openConnection()) {
            loaded = repository.loadAll(connection);
        }

        Map<String, Integer> loads = new TreeMap<String, Integer>();
        for (StaffMember member : loaded.getAllStaff()) {
            loads.put(member.getStaffId(), member.getCaseLoad());
        }
        assertEquals(2, loads.size());
        assertEquals(Integer.valueOf(0), loads.get("00001"));
        assertEquals(Integer.valueOf(3), loads.get("00002"));
    }

    @Test
    void rejectsNullCaseLoadWhenLoading() throws Exception {
        DatabaseManager database = new DatabaseManager(tempDir.resolve("null-case-load.db"));
        try (Connection connection = database.openConnection();
             var statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO staff (staff_id, name, seniority, case_load) "
                    + "VALUES ('00001', 'Dana Whitfield', 'TECH', NULL)");
        }

        try (Connection connection = database.openConnection()) {
            assertThrows(PersistenceException.class, () -> new StaffRepository().loadAll(connection));
        }
    }
}
