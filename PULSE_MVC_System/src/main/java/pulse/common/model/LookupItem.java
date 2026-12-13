package pulse.common.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;

/**
 * One option of a dropdown that is loaded from the database: an id and the text to show.
 * Used for specialties, cities, laboratories, test categories, lab tests, diseases, doctors.
 * id 0 is the placeholder ("Select a laboratory", "Any specialty").
 */
public class LookupItem {

    private final long id;
    private final String name;

    public LookupItem(long id, String name) {
        this.id = id;
        this.name = name;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public boolean isPlaceholder() { return id == 0; }

    /** JComboBox shows this text. */
    @Override
    public String toString() { return name; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as LookupItem.method(...)
    // All dropdown lists of PULSE come from here (never from a Java array):
    // specialties, test categories, payment methods, cities, laboratories, diseases.
    // Used by: Huzaifa (doctor profile, search doctor, diagnosis), Mujeeb (lab search, catalogue, accounts),
    // Rayan (disease information, booking), and the Admin "Dropdown Lists" screen.
    // ======================================================================================

    /** SELECT active rows of a lookup table, sorted by name. Feeds LookupComboBox. */
    public static List<LookupItem> findActive(LookupList list) throws SQLException {
        String sql = "SELECT " + list.idColumn + ", " + list.nameColumn + " FROM " + list.table
                + " WHERE active = TRUE ORDER BY " + list.nameColumn;
        return readItems(sql);
    }

    /**
     * Returns the id of a lookup value; inserts it first when it does not exist yet.
     * The name match is case-insensitive (the column collation is _ci), and the UNIQUE key
     * on the name column is the second guard against duplicates.
     */
    public static long findOrCreate(LookupList list, String name) throws SQLException {
        long existing = findIdByName(list, name);
        if (existing > 0) return existing;
        String sql = "INSERT INTO " + list.table + " (" + list.nameColumn + ") VALUES (?)";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement insert = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            insert.setString(1, name);
            insert.executeUpdate();
            try (ResultSet keys = insert.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) return findIdByName(list, name); // saved by someone else meanwhile
            throw exception;
        }
    }

    /** SELECT id by name, 0 when not found. */
    public static long findIdByName(LookupList list, String name) throws SQLException {
        String sql = "SELECT " + list.idColumn + " FROM " + list.table + " WHERE " + list.nameColumn + " = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, name);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? rows.getLong(1) : 0;
            }
        }
    }

    /** SELECT the name of one ACTIVE value, or null when the id is unknown or deactivated. */
    public static String findActiveName(LookupList list, long id) throws SQLException {
        String sql = "SELECT " + list.nameColumn + " FROM " + list.table + " WHERE " + list.idColumn + " = ? AND active = TRUE";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, id);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? rows.getString(1) : null;
            }
        }
    }

    /** Admin screen: every row with its status and how many records use it. */
    public static List<String[]> findAllForAdmin(LookupList list) throws SQLException {
        String sql = "SELECT x." + list.idColumn + ", x." + list.nameColumn + ", x.active, " + list.usageSql
                + " AS used FROM " + list.table + " x ORDER BY x." + list.nameColumn;
        List<String[]> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet result = query.executeQuery()) {
            while (result.next()) {
                rows.add(new String[] {
                        String.valueOf(result.getLong(1)), result.getString(2),
                        result.getBoolean(3) ? "Active" : "Inactive", String.valueOf(result.getLong(4)) });
            }
        }
        return rows;
    }

    /** UPDATE the name of one lookup row. */
    public static void rename(LookupList list, long id, String newName) throws SQLException {
        String sql = "UPDATE " + list.table + " SET " + list.nameColumn + " = ? WHERE " + list.idColumn + " = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement update = connection.prepareStatement(sql)) {
            update.setString(1, newName);
            update.setLong(2, id);
            update.executeUpdate();
        }
    }

    /** UPDATE active flag. Inactive values vanish from new choices but stay on old records. */
    public static void setActive(LookupList list, long id, boolean active) throws SQLException {
        String sql = "UPDATE " + list.table + " SET active = ? WHERE " + list.idColumn + " = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement update = connection.prepareStatement(sql)) {
            update.setBoolean(1, active);
            update.setLong(2, id);
            update.executeUpdate();
        }
    }

    /** SELECT DISTINCT city FROM location: every city ever saved becomes a choice. */
    public static List<LookupItem> findCities() throws SQLException {
        return readItems("SELECT MIN(location_id), city FROM location GROUP BY city ORDER BY city");
    }

    /** Active laboratories with their city, e.g. "City Lab (Islamabad)". */
    public static List<LookupItem> findActiveLaboratories() throws SQLException {
        return readItems("SELECT l.lab_id, CONCAT(l.lab_name, ' (', loc.city, ')') FROM laboratory l "
                + "JOIN location loc ON loc.location_id = l.location_id WHERE l.active = TRUE ORDER BY l.lab_name");
    }

    /** Disease names, used by the Online Diagnosis "linked disease" dropdown. */
    public static List<LookupItem> findDiseases() throws SQLException {
        return readItems("SELECT disease_id, disease_name FROM disease ORDER BY disease_name");
    }

    /** Doctors who saved a profile, for the booking screen, e.g. "Dr. Huzaifa - Dermatologist". */
    public static List<LookupItem> findBookableDoctors(long specialtyId) throws SQLException {
        String sql = "SELECT u.user_id, CONCAT('Dr. ', u.full_name, ' - ', COALESCE(s.specialty_name, 'General')) "
                + "FROM doctor_profile d JOIN user_account u ON u.user_id = d.user_id "
                + "LEFT JOIN specialty s ON s.specialty_id = d.specialty_id "
                + "WHERE u.account_status = 'ACTIVE' AND d.profile_active = TRUE AND d.consultation_fee > 0 "
                + "AND (? = 0 OR d.specialty_id = ?) ORDER BY u.full_name";
        List<LookupItem> items = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, specialtyId);
            query.setLong(2, specialtyId);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) items.add(new LookupItem(rows.getLong(1), rows.getString(2)));
            }
        }
        return items;
    }

    private static List<LookupItem> readItems(String sql) throws SQLException {
        List<LookupItem> items = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) items.add(new LookupItem(rows.getLong(1), rows.getString(2)));
        }
        return items;
    }
}
