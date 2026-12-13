package pulse.model.repository;

import pulse.model.DatabaseConnection;
import pulse.model.entity.Domain.AccountChange;
import pulse.model.entity.Domain.Role;
import pulse.model.entity.Domain.UserAccount;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** SQL operations for login, registration, role profiles and administrator account management. */
public final class AccountRepository {
    public record Credentials(UserAccount account, String passwordHash) { }

    public Credentials findCredentials(String email) throws SQLException {
        String sql = "SELECT user_id, full_name, email, password_hash, role, account_status "
                + "FROM user_account WHERE email = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) return null;
                return new Credentials(readUser(rows), rows.getString("password_hash"));
            }
        }
    }

    public boolean firstAdminNeeded() throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM user_account WHERE role='ADMIN' AND account_status='ACTIVE'");
             ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getLong(1) == 0;
        }
    }

    public long createPublicAccount(String name, String email, String passwordHash, Role role) throws SQLException {
        if (role != Role.PATIENT && role != Role.DOCTOR) throw new SQLException("Public registration supports patient or doctor accounts only.");
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                long userId = insertAccount(connection, name, email, passwordHash, role);
                createRoleProfile(connection, userId, role, null);
                connection.commit();
                return userId;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public long createFirstAdmin(String name, String email, String passwordHash) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement check = connection.prepareStatement(
                        "SELECT user_id FROM user_account WHERE role='ADMIN' AND account_status='ACTIVE' FOR UPDATE");
                     ResultSet rows = check.executeQuery()) {
                    if (rows.next()) throw new SQLException("An active administrator already exists.");
                }
                long userId = insertAccount(connection, name, email, passwordHash, Role.ADMIN);
                connection.commit();
                return userId;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public List<UserAccount> searchAccounts(String query) throws SQLException {
        String sql = "SELECT user_id, full_name, email, role, account_status FROM user_account "
                + "WHERE (? = '' OR CAST(user_id AS CHAR) LIKE ? OR full_name LIKE ? OR email LIKE ?) "
                + "ORDER BY full_name LIMIT 250";
        String pattern = "%" + query + "%";
        List<UserAccount> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, query);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(readUser(rows));
            }
        }
        return result;
    }

    public UserAccount findUser(long userId) throws SQLException {
        String sql = "SELECT user_id, full_name, email, role, account_status FROM user_account WHERE user_id=?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? readUser(rows) : null;
            }
        }
    }

    public void updateAccount(long adminId, long targetId, String name, String email,
                              Role role, boolean active, Long labId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                UserAccount before = findUser(connection, targetId, true);
                if (before == null) throw new SQLException("User account was not found.");
                if (before.role() == Role.ADMIN && before.active() && (role != Role.ADMIN || !active)
                        && countOtherActiveAdmins(connection, targetId) == 0) {
                    throw new SQLException("At least one active administrator is required.");
                }
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE user_account SET full_name=?, email=?, role=?, account_status=? WHERE user_id=?")) {
                    update.setString(1, name);
                    update.setString(2, email);
                    update.setString(3, role.name());
                    update.setString(4, active ? "ACTIVE" : "INACTIVE");
                    update.setLong(5, targetId);
                    update.executeUpdate();
                }
                createRoleProfile(connection, targetId, role, labId);
                String action = "ACCOUNT_UPDATED";
                if (!before.active() && active) action = "ACCOUNT_REACTIVATED";
                else if (before.active() && !active) action = "ACCOUNT_DEACTIVATED";
                else if (before.role() != role) action = "ROLE_UPDATED";
                try (PreparedStatement log = connection.prepareStatement(
                        "INSERT INTO account_change_log (admin_id,target_user_id,action_name) VALUES (?,?,?)")) {
                    log.setLong(1, adminId);
                    log.setLong(2, targetId);
                    log.setString(3, action);
                    log.executeUpdate();
                }
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public long createAccountByAdmin(long adminId, String name, String email, String passwordHash,
                                     Role role, Long labId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                long userId = insertAccount(connection, name, email, passwordHash, role);
                createRoleProfile(connection, userId, role, labId);
                try (PreparedStatement log = connection.prepareStatement(
                        "INSERT INTO account_change_log (admin_id,target_user_id,action_name) VALUES (?,?,?)")) {
                    log.setLong(1, adminId);
                    log.setLong(2, userId);
                    log.setString(3, "ACCOUNT_CREATED");
                    log.executeUpdate();
                }
                connection.commit();
                return userId;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public List<AccountChange> changeHistory(long targetId) throws SQLException {
        String sql = "SELECT l.log_id, a.full_name, a.email, a.role, a.account_status, "
                + "l.action_name, DATE_FORMAT(l.changed_at,'%Y-%m-%d %H:%i') AS changed_at "
                + "FROM account_change_log l JOIN user_account a ON a.user_id=l.admin_id "
                + "WHERE l.target_user_id=? ORDER BY l.changed_at DESC LIMIT 100";
        List<AccountChange> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, targetId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(new AccountChange(rows.getLong("log_id"), rows.getString("full_name"),
                            rows.getString("email"), Role.valueOf(rows.getString("role")),
                            "ACTIVE".equals(rows.getString("account_status")), rows.getString("action_name"),
                            rows.getString("changed_at")));
                }
            }
        }
        return result;
    }

    public List<String[]> laboratories() throws SQLException {
        List<String[]> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT lab_id, lab_name FROM laboratory WHERE active=TRUE ORDER BY lab_name");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) result.add(new String[]{rows.getString(1), rows.getString(2)});
        }
        return result;
    }

    private long insertAccount(Connection connection, String name, String email, String passwordHash, Role role) throws SQLException {
        String sql = "INSERT INTO user_account(full_name,email,password_hash,role,account_status) VALUES (?,?,?,?, 'ACTIVE')";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, passwordHash);
            statement.setString(4, role.name());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
            }
        }
        throw new SQLException("Database did not return a user ID.");
    }

    private void createRoleProfile(Connection connection, long userId, Role role, Long labId) throws SQLException {
        String sql;
        if (role == Role.PATIENT) sql = "INSERT IGNORE INTO patient_profile(user_id) VALUES (?)";
        else if (role == Role.DOCTOR) sql = "INSERT IGNORE INTO doctor_profile(user_id) VALUES (?)";
        else if (role == Role.LAB_TECHNICIAN) {
            if (labId == null || labId <= 0) throw new SQLException("Select the technician's laboratory.");
            sql = "INSERT INTO lab_technician_profile(user_id,lab_id) VALUES (?,?) "
                    + "ON DUPLICATE KEY UPDATE lab_id=VALUES(lab_id)";
        } else return;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            if (role == Role.LAB_TECHNICIAN) statement.setLong(2, labId);
            statement.executeUpdate();
        }
    }

    private UserAccount findUser(Connection connection, long userId, boolean lock) throws SQLException {
        String sql = "SELECT user_id, full_name, email, role, account_status FROM user_account WHERE user_id=?" + (lock ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rows = statement.executeQuery()) { return rows.next() ? readUser(rows) : null; }
        }
    }

    private long countOtherActiveAdmins(Connection connection, long exceptUserId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM user_account WHERE role='ADMIN' AND account_status='ACTIVE' AND user_id<>?")) {
            statement.setLong(1, exceptUserId);
            try (ResultSet rows = statement.executeQuery()) { rows.next(); return rows.getLong(1); }
        }
    }

    private static UserAccount readUser(ResultSet rows) throws SQLException {
        return new UserAccount(rows.getLong("user_id"), rows.getString("full_name"), rows.getString("email"),
                Role.valueOf(rows.getString("role")), "ACTIVE".equals(rows.getString("account_status")));
    }
}
