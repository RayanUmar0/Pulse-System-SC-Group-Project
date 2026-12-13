package pulse.mujeeb.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;
import pulse.common.model.User;
import pulse.common.session.Role;

/** A User plus the laboratory of a lab technician. Use case: Manage User Accounts (Mujeeb). */
public class UserAccount extends User {

    private long labId;
    private String labName;

    public UserAccount(long id, String fullName, String email, Role role, boolean active, long labId, String labName) {
        super(id, fullName, email, role, active);
        this.labId = labId;
        this.labName = labName;
    }

    public long getLabId() { return labId; }
    public String getLabName() { return labName; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as UserAccount.method(...)
    // Mujeeb - SQL for Manage User Accounts (Administrator).
    // Tables: user_account, lab_technician_profile, laboratory, account_change_log
    // (new accounts are inserted through the shared User.insertAccount).
    // ======================================================================================

    private static final String SELECT =
            "SELECT u.user_id, u.full_name, u.email, u.role, u.account_status, COALESCE(tp.lab_id, 0) AS lab_id, "
            + "COALESCE(l.lab_name, '') AS lab_name FROM user_account u "
            + "LEFT JOIN lab_technician_profile tp ON tp.user_id = u.user_id LEFT JOIN laboratory l ON l.lab_id = tp.lab_id ";

    /** Search by name / email text and optional role (null = all roles). */
    public static List<UserAccount> search(String text, Role role) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE (u.full_name LIKE ? OR u.email LIKE ?) ");
        if (role != null) sql.append("AND u.role = ? ");
        sql.append("ORDER BY u.full_name");
        List<UserAccount> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql.toString())) {
            query.setString(1, "%" + text + "%");
            query.setString(2, "%" + text + "%");
            if (role != null) query.setString(3, role.name());
            try (ResultSet result = query.executeQuery()) {
                while (result.next()) rows.add(read(result));
            }
        }
        return rows;
    }

    /** One account or null. */
    public static UserAccount findById(long userId) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(SELECT + "WHERE u.user_id = ?")) {
            query.setLong(1, userId);
            try (ResultSet result = query.executeQuery()) {
                return result.next() ? read(result) : null;
            }
        }
    }

    /** Creates the account (shared User) and writes ACCOUNT_CREATED to the change log. */
    public static long create(String name, String email, String passwordHash, Role role, long labId, long adminId) throws SQLException {
        long id = User.insertAccount(name, email, passwordHash, role, labId);
        log(adminId, id, "ACCOUNT_CREATED");
        return id;
    }

    /**
     * Saves name, email, role (and the technician's lab) in ONE transaction, adds the profile row the new role
     * needs, and records who made the change and when (account_change_log).
     */
    public static void update(long userId, String name, String email, Role role, long labId, long adminId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE user_account SET full_name = ?, email = ?, role = ? WHERE user_id = ?")) {
                update.setString(1, name);
                update.setString(2, email);
                update.setString(3, role.name());
                update.setLong(4, userId);
                update.executeUpdate();
                User.insertProfileRow(connection, userId, role, labId);
                insertLog(connection, adminId, userId, "ACCOUNT_UPDATED");
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    /** UPDATE account_status (ACTIVE / INACTIVE) and log it. A deactivated account cannot sign in. */
    public static void setStatus(long userId, boolean active, long adminId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE user_account SET account_status = ? WHERE user_id = ?")) {
                update.setString(1, active ? "ACTIVE" : "INACTIVE");
                update.setLong(2, userId);
                update.executeUpdate();
                insertLog(connection, adminId, userId, active ? "ACCOUNT_REACTIVATED" : "ACCOUNT_DEACTIVATED");
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    /** Last 50 changes: {time, admin, account, action}. */
    public static List<Object[]> findRecentChanges() throws SQLException {
        String sql = "SELECT g.log_id, g.changed_at, a.full_name, t.full_name, g.action_name FROM account_change_log g "
                + "JOIN user_account a ON a.user_id = g.admin_id JOIN user_account t ON t.user_id = g.target_user_id "
                + "ORDER BY g.changed_at DESC, g.log_id DESC LIMIT 50";
        List<Object[]> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet result = query.executeQuery()) {
            while (result.next()) {
                rows.add(new Object[] { result.getLong(1), result.getTimestamp(2).toLocalDateTime().toString().replace('T', ' '),
                        result.getString(3), result.getString(4), result.getString(5) });
            }
        }
        return rows;
    }

    private static void log(long adminId, long targetId, String action) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            insertLog(connection, adminId, targetId, action);
        }
    }

    private static void insertLog(Connection connection, long adminId, long targetId, String action) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO account_change_log (admin_id, target_user_id, action_name) VALUES (?, ?, ?)")) {
            insert.setLong(1, adminId);
            insert.setLong(2, targetId);
            insert.setString(3, action);
            insert.executeUpdate();
        }
    }

    private static UserAccount read(ResultSet rows) throws SQLException {
        return new UserAccount(rows.getLong("user_id"), rows.getString("full_name"), rows.getString("email"),
                Role.valueOf(rows.getString("role")), "ACTIVE".equals(rows.getString("account_status")),
                rows.getLong("lab_id"), rows.getString("lab_name"));
    }
}
