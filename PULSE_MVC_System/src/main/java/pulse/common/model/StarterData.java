package pulse.common.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import pulse.common.db.DatabaseConnection;

/**
 * Starter (demo) data for a brand-new database. Each list is inserted ONLY when its table is EMPTY,
 * so it never duplicates rows and never touches existing data. Everything inserted here can be edited
 * from the Admin screens (Lookup Lists, Laboratories, Lab Test Catalogue, Manage Disease Information).
 */
public final class StarterData {
    private StarterData() { }

    public static void insertWhenEmpty() throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            if (isEmpty(connection, "specialty")) {
                for (String name : new String[] { "General Physician", "Cardiologist", "Dermatologist", "Neurologist",
                        "Pediatrician", "Psychiatrist", "Gynecologist", "Orthopedic Surgeon" }) {
                    insert(connection, "INSERT INTO specialty (specialty_name) VALUES (?)", name);
                }
            }
            if (isEmpty(connection, "test_category")) {
                for (String name : new String[] { "Blood", "Urine", "Imaging" }) {
                    insert(connection, "INSERT INTO test_category (category_name) VALUES (?)", name);
                }
            }
            if (isEmpty(connection, "laboratory")) {
                long location;
                try (PreparedStatement add = connection.prepareStatement(
                        "INSERT INTO location (address_line, city) VALUES ('Blue Area', 'Islamabad')", Statement.RETURN_GENERATED_KEYS)) {
                    add.executeUpdate();
                    try (ResultSet keys = add.getGeneratedKeys()) { keys.next(); location = keys.getLong(1); }
                }
                try (PreparedStatement lab = connection.prepareStatement(
                        "INSERT INTO laboratory (lab_name, location_id, contact_number) VALUES ('PULSE Diagnostics', ?, '03001234567')")) {
                    lab.setLong(1, location);
                    lab.executeUpdate();
                }
            }
            if (isEmpty(connection, "lab_test")) {
                execute(connection, "INSERT INTO lab_test (lab_id, test_name, category_id, price, preparation) "
                        + "SELECT l.lab_id, 'CBC', c.category_id, 1500.00, 'No special preparation.' FROM laboratory l, test_category c "
                        + "WHERE c.category_name = 'Blood' ORDER BY l.lab_id LIMIT 1");
                execute(connection, "INSERT INTO lab_test (lab_id, test_name, category_id, price, preparation) "
                        + "SELECT l.lab_id, 'Blood Glucose', c.category_id, 800.00, 'Fast for 8 hours.' FROM laboratory l, test_category c "
                        + "WHERE c.category_name = 'Blood' ORDER BY l.lab_id LIMIT 1");
            }
            if (isEmpty(connection, "disease")) {
                execute(connection, "INSERT INTO disease (disease_name, symptoms, causes, description, treatment_info, specialty_id) "
                        + "SELECT 'Seasonal Influenza', 'Fever, cough, sore throat, body ache', 'Influenza virus', "
                        + "'A common viral infection of the nose, throat and lungs.', 'Rest, fluids, see a doctor if severe.', "
                        + "(SELECT specialty_id FROM specialty WHERE specialty_name = 'General Physician')");
            }
        }
    }

    private static boolean isEmpty(Connection connection, String table) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rows = query.executeQuery()) {
            rows.next();
            return rows.getLong(1) == 0;
        }
    }

    private static void insert(Connection connection, String sql, String value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            statement.executeUpdate();
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }
}
