package pulse.model.repository;

import pulse.model.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Inserts small public catalogue examples so the lab-search screen is useful after first setup. */
public final class CatalogRepository {
    public void seedCatalogIfEmpty() throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                if (count(connection, "laboratory") == 0) seedLabs(connection);
                if (count(connection, "lab_test") == 0 && hasSampleLabs(connection)) seedTests(connection);
                if (count(connection, "disease") == 0) seedDiseases(connection);
                connection.commit();
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    private void seedLabs(Connection connection) throws SQLException {
        long islamabad = insertLocation(connection, "Blue Area", "Islamabad", "ICT");
        long lahore = insertLocation(connection, "Gulberg III", "Lahore", "Punjab");
        insertLab(connection, "City Lab", islamabad, "03001234567");
        insertLab(connection, "PULSE Diagnostics", lahore, "03007654321");
    }

    private void seedTests(Connection connection) throws SQLException {
        long cityLab = labId(connection, "City Lab");
        long pulseLab = labId(connection, "PULSE Diagnostics");
        insertTest(connection, cityLab, "CBC", "Blood", "1500.00", "No special preparation is usually needed.");
        insertTest(connection, cityLab, "Blood Glucose", "Blood", "800.00", "Fasting may be required; follow your clinician's instructions.");
        insertTest(connection, cityLab, "Urine Analysis", "Urine", "700.00", "Use a clean-catch midstream sample.");
        insertTest(connection, pulseLab, "Lipid Profile", "Blood", "2200.00", "Fasting may be requested by the laboratory.");
        insertTest(connection, pulseLab, "Liver Function Test", "Blood", "2500.00", "Ask the laboratory whether fasting is required.");
    }

    private void seedDiseases(Connection connection) throws SQLException {
        insertDisease(connection, "Seasonal influenza", "Fever, cough, fatigue", "Influenza viruses", "A respiratory infection. A clinician can assess symptoms and risk.", "Rest, fluids and clinician-directed care.", "General Physician");
        insertDisease(connection, "Hypertension", "Often no symptoms; headache may occur", "Multiple factors, including family history", "Persistently raised blood pressure requires clinical review.", "Monitoring and clinician-directed treatment.", "Cardiologist");
        insertDisease(connection, "Migraine", "Recurring headache, light sensitivity", "Neurological condition with possible triggers", "A recurring headache disorder with individual triggers.", "Clinician assessment and trigger management.", "Neurologist");
    }

    private long insertLocation(Connection connection, String address, String city, String region) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO location(address_line,city,region) VALUES (?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, address); statement.setString(2, city); statement.setString(3, region); statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) { if (keys.next()) return keys.getLong(1); }
        }
        throw new SQLException("Could not create a sample location.");
    }

    private void insertLab(Connection connection, String name, long locationId, String contact) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO laboratory(lab_name,location_id,contact_number) VALUES (?,?,?)")) {
            statement.setString(1, name); statement.setLong(2, locationId); statement.setString(3, contact); statement.executeUpdate();
        }
    }

    private long labId(Connection connection, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT lab_id FROM laboratory WHERE lab_name=?")) {
            statement.setString(1, name);
            try (ResultSet rows = statement.executeQuery()) { if (rows.next()) return rows.getLong(1); }
        }
        throw new SQLException("Sample laboratory could not be found.");
    }

    private void insertTest(Connection connection, long labId, String name, String category,
                            String price, String preparation) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO lab_test(lab_id,test_name,category,price,preparation) VALUES (?,?,?,?,?)")) {
            statement.setLong(1, labId); statement.setString(2, name); statement.setString(3, category);
            statement.setBigDecimal(4, new java.math.BigDecimal(price)); statement.setString(5, preparation); statement.executeUpdate();
        }
    }

    private void insertDisease(Connection connection, String name, String symptoms, String causes,
                               String description, String treatment, String specialty) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO disease(disease_name,symptoms,causes,description,treatment_info,related_specialty) VALUES (?,?,?,?,?,?)")) {
            statement.setString(1, name); statement.setString(2, symptoms); statement.setString(3, causes);
            statement.setString(4, description); statement.setString(5, treatment); statement.setString(6, specialty); statement.executeUpdate();
        }
    }

    private long count(Connection connection, String table) throws SQLException {
        // Table names come from fixed startup branches, never from user input.
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rows.next(); return rows.getLong(1);
        }
    }

    private boolean hasSampleLabs(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(DISTINCT lab_name) FROM laboratory WHERE lab_name IN ('City Lab','PULSE Diagnostics')");
             ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getInt(1) == 2;
        }
    }
}
