package pulse.mujeeb.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;

/** Domain class Laboratory (table laboratory, located at one Location). Admin screen Laboratories (Mujeeb). */
public class Laboratory {

    private long id;
    private String name;
    private String addressLine;
    private String city;
    private String contactNumber;
    private boolean active;

    public Laboratory(long id, String name, String addressLine, String city, String contactNumber, boolean active) {
        this.id = id;
        this.name = name;
        this.addressLine = addressLine;
        this.city = city;
        this.contactNumber = contactNumber;
        this.active = active;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getAddressLine() { return addressLine; }
    public String getCity() { return city; }
    public String getContactNumber() { return contactNumber; }
    public boolean isActive() { return active; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as Laboratory.method(...)
    // Mujeeb - SQL for the admin Laboratories screen. Tables: laboratory, location.
    // ======================================================================================

    /** Every laboratory with its address. */
    public static List<Laboratory> findAll() throws SQLException {
        String sql = "SELECT l.lab_id, l.lab_name, loc.address_line, loc.city, l.contact_number, l.active "
                + "FROM laboratory l JOIN location loc ON loc.location_id = l.location_id ORDER BY l.lab_name";
        List<Laboratory> labs = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                labs.add(new Laboratory(rows.getLong(1), rows.getString(2), rows.getString(3), rows.getString(4),
                        rows.getString(5), rows.getBoolean(6)));
            }
        }
        return labs;
    }

    /** True when a laboratory with this name already exists in this city (ignoring one lab id). */
    public static boolean existsByNameInCity(String name, String city, long ignoreLabId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM laboratory l JOIN location loc ON loc.location_id = l.location_id "
                + "WHERE l.lab_name = ? AND loc.city = ? AND l.lab_id <> ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, name);
            query.setString(2, city);
            query.setLong(3, ignoreLabId);
            try (ResultSet rows = query.executeQuery()) {
                rows.next();
                return rows.getLong(1) > 0;
            }
        }
    }

    /** INSERT a laboratory at a location. */
    public static void insert(String name, long locationId, String contact) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement insert = connection.prepareStatement(
                     "INSERT INTO laboratory (lab_name, location_id, contact_number, active) VALUES (?, ?, ?, TRUE)")) {
            insert.setString(1, name);
            insert.setLong(2, locationId);
            insert.setString(3, contact);
            insert.executeUpdate();
        }
    }

    /** UPDATE name, location and contact. */
    public static void update(long labId, String name, long locationId, String contact) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement update = connection.prepareStatement(
                     "UPDATE laboratory SET lab_name = ?, location_id = ?, contact_number = ? WHERE lab_id = ?")) {
            update.setString(1, name);
            update.setLong(2, locationId);
            update.setString(3, contact);
            update.setLong(4, labId);
            update.executeUpdate();
        }
    }

    /** Deactivate / reactivate. An inactive lab's tests disappear from Search Lab Test. */
    public static void setActive(long labId, boolean active) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement update = connection.prepareStatement("UPDATE laboratory SET active = ? WHERE lab_id = ?")) {
            update.setBoolean(1, active);
            update.setLong(2, labId);
            update.executeUpdate();
        }
    }
}
