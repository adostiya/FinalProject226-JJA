package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import staff_assignment.Seniority;
import staff_assignment.StaffMember;
import staff_assignment.StaffRoster;

public class StaffRepository {
    public void saveAll(Connection connection, StaffRoster roster) throws PersistenceException {
        try {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM staff");
            }
            String sql = "INSERT INTO staff (staff_id, name, seniority, case_load) VALUES (?, ?, ?, ?)";
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                for (StaffMember member : roster.getAllStaff()) {
                    Validation.staff(member);
                    insert.setString(1, member.getStaffId());
                    insert.setString(2, member.getName());
                    insert.setString(3, member.getSeniority().name());
                    insert.setInt(4, member.getCaseLoad());
                    insert.executeUpdate();
                }
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not save staff", exception);
        }
    }

    public StaffRoster loadAll(Connection connection) throws PersistenceException {
        StaffRoster roster = new StaffRoster();
        String sql = "SELECT staff_id, name, seniority, case_load FROM staff ORDER BY staff_id";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                String id = rows.getString("staff_id");
                String savedSeniority = rows.getString("seniority");
                Seniority seniority;
                try {
                    seniority = Seniority.valueOf(savedSeniority);
                } catch (IllegalArgumentException exception) {
                    throw new PersistenceException("Saved staff " + id + " has an unknown seniority \""
                            + savedSeniority + "\".", exception);
                } catch (NullPointerException exception) {
                    throw new PersistenceException("Saved staff " + id + " has no seniority.", exception);
                }
                StaffMember member = new StaffMember(id, rows.getString("name"), seniority,
                        Validation.requiredInt(rows, "case_load", "Saved staff " + id));
                Validation.staff(member);
                roster.addStaff(member);
            }
        } catch (SQLException exception) {
            throw DatabaseManager.wrap("Could not load staff", exception);
        }
        return roster;
    }
}
