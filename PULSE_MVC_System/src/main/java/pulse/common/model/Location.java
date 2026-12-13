package pulse.common.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import pulse.common.db.DatabaseConnection;

/** Domain class Location (table location). Patient, Doctor and Laboratory point to it by location_id. */
public class Location {

    private long id;
    private String addressLine;
    private String city;

    public Location(long id, String addressLine, String city) {
        this.id = id;
        this.addressLine = addressLine;
        this.city = city;
    }

    public long getId() { return id; }
    public String getAddressLine() { return addressLine; }
    public String getCity() { return city; }

    /** "Blue Area, Islamabad". */
    public String getDisplayText() {
        return addressLine == null || addressLine.isBlank() ? city : addressLine + ", " + city;
    }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as Location.method(...)
    // Table location. Patient profile, doctor profile and laboratory save their address through here.
    // A typed city that is new becomes a new row, so it appears in every city dropdown afterwards.
    // ======================================================================================

    /** Returns the location_id for (address, city); inserts the row when it does not exist yet. */
    public static long findOrCreate(String addressLine, String city) throws SQLException {
        String select = "SELECT location_id FROM location WHERE address_line = ? AND city = ?";
        String insert = "INSERT INTO location (address_line, city) VALUES (?, ?)";
        try (Connection connection = DatabaseConnection.open()) {
            try (PreparedStatement query = connection.prepareStatement(select)) {
                query.setString(1, addressLine);
                query.setString(2, city);
                try (ResultSet rows = query.executeQuery()) {
                    if (rows.next()) return rows.getLong(1);
                }
            }
            try (PreparedStatement add = connection.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
                add.setString(1, addressLine);
                add.setString(2, city);
                add.executeUpdate();
                try (ResultSet keys = add.getGeneratedKeys()) {
                    keys.next();
                    return keys.getLong(1);
                }
            }
        }
    }
}
