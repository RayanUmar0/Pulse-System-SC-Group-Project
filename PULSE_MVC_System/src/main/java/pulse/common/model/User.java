package pulse.common.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import pulse.common.db.DatabaseConnection;
import pulse.common.session.Role;

/** Domain class UserAccount (table user_account). Shared by every member: login, accounts, profiles. */
public class User {

    private long id;
    private String fullName;
    private String email;
    private Role role;
    private boolean active;

    public User(long id, String fullName, String email, Role role, boolean active) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.active = active;
    }

    public long getId() { return id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    /** "ACTIVE" or "INACTIVE", the text stored in user_account.account_status. */
    public String getStatusText() { return active ? "ACTIVE" : "INACTIVE"; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as User.method(...)
    // Table user_account (+ the empty profile row each role needs).
    // Used by Sign in / Register / First admin (common/auth) and by Mujeeb's Manage User Accounts.
    // ======================================================================================

    /** SELECT the account by email. Returns null when no account has this email. */
    public static User findByEmail(String email) throws SQLException {
        String sql = "SELECT user_id, full_name, email, role, account_status FROM user_account WHERE email = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, email);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? readUser(rows) : null;
            }
        }
    }

    /** SELECT password_hash for one email (only the login check needs it). */
    public static String findPasswordHash(String email) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT password_hash FROM user_account WHERE email = ?")) {
            query.setString(1, email);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? rows.getString(1) : null;
            }
        }
    }

    /** SELECT one account by id (used to re-check that the logged-in account is still active). */
    public static User findById(long userId) throws SQLException {
        String sql = "SELECT user_id, full_name, email, role, account_status FROM user_account WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, userId);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? readUser(rows) : null;
            }
        }
    }

    /** True when the email is already used by any account (optionally ignoring one user id). */
    public static boolean existsByEmail(String email, long ignoreUserId) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT COUNT(*) FROM user_account WHERE email = ? AND user_id <> ?")) {
            query.setString(1, email);
            query.setLong(2, ignoreUserId);
            try (ResultSet rows = query.executeQuery()) {
                rows.next();
                return rows.getLong(1) > 0;
            }
        }
    }

    /** Number of ACTIVE administrators. 0 means the first-admin setup must be shown. */
    public static long countActiveAdmins() throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT COUNT(*) FROM user_account WHERE role = 'ADMIN' AND account_status = 'ACTIVE'");
             ResultSet rows = query.executeQuery()) {
            rows.next();
            return rows.getLong(1);
        }
    }

    /**
     * Creates an account and the empty profile row its role needs, in ONE transaction:
     *   INSERT INTO user_account ...
     *   PATIENT -> INSERT INTO patient_profile (user_id)
     *   DOCTOR  -> INSERT INTO doctor_profile (user_id)
     *   LAB_TECHNICIAN -> INSERT INTO lab_technician_profile (user_id, lab_id)
     * Returns the new user_id.
     */
    public static long insertAccount(String name, String email, String passwordHash, Role role, long labId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                long userId;
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO user_account (full_name, email, password_hash, role, account_status) "
                                + "VALUES (?, ?, ?, ?, 'ACTIVE')", Statement.RETURN_GENERATED_KEYS)) {
                    insert.setString(1, name);
                    insert.setString(2, email);
                    insert.setString(3, passwordHash);
                    insert.setString(4, role.name());
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        keys.next();
                        userId = keys.getLong(1);
                    }
                }
                insertProfileRow(connection, userId, role, labId);
                connection.commit();
                return userId;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    /** Adds the empty profile row for a role (used by insertAccount and when an admin changes a role). */
    public static void insertProfileRow(Connection connection, long userId, Role role, long labId) throws SQLException {
        String sql = switch (role) {
            case PATIENT -> "INSERT IGNORE INTO patient_profile (user_id) VALUES (?)";
            case DOCTOR -> "INSERT IGNORE INTO doctor_profile (user_id) VALUES (?)";
            case LAB_TECHNICIAN -> "INSERT INTO lab_technician_profile (user_id, lab_id) VALUES (?, ?) "
                    + "ON DUPLICATE KEY UPDATE lab_id = VALUES(lab_id)";
            case ADMIN -> null;
        };
        if (sql == null) return;
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            insert.setLong(1, userId);
            if (role == Role.LAB_TECHNICIAN) insert.setLong(2, labId);
            insert.executeUpdate();
        }
    }

    /** Converts one result row to a User. */
    public static User readUser(ResultSet rows) throws SQLException {
        return new User(rows.getLong("user_id"), rows.getString("full_name"), rows.getString("email"),
                Role.valueOf(rows.getString("role")), "ACTIVE".equals(rows.getString("account_status")));
    }

    /** UPDATE the password hash of one account (My Account -> Change password). */
    public static void updatePasswordHash(long userId, String passwordHash) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement update = connection.prepareStatement(
                     "UPDATE user_account SET password_hash = ? WHERE user_id = ?")) {
            update.setString(1, passwordHash);
            update.setLong(2, userId);
            update.executeUpdate();
        }
    }
}
