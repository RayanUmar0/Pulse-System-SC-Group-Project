package pulse.model.repository;

import pulse.model.DatabaseConnection;
import pulse.model.entity.Domain.LabTestEntry;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** SQL access for the administrator-managed lab test catalogue. */
public final class LabCatalogueRepository {
    public List<LabTestEntry> search(String query) throws SQLException {
        String sql = "SELECT t.test_id,t.lab_id,t.test_name,t.category,l.lab_name,loc.city,"
                + "t.price,t.preparation,t.available FROM lab_test t "
                + "JOIN laboratory l ON l.lab_id=t.lab_id "
                + "JOIN location loc ON loc.location_id=l.location_id "
                + "WHERE (?='' OR t.test_name LIKE ? OR t.category LIKE ? OR l.lab_name LIKE ?) "
                + "ORDER BY t.test_name,l.lab_name LIMIT 300";
        String pattern = "%" + query + "%";
        List<LabTestEntry> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, query);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(new LabTestEntry(rows.getLong("test_id"),
                        rows.getLong("lab_id"), rows.getString("test_name"), rows.getString("category"),
                        rows.getString("lab_name"), rows.getString("city"), rows.getBigDecimal("price"),
                        rows.getString("preparation"), rows.getBoolean("available")));
            }
        }
        return result;
    }

    public List<String[]> laboratories() throws SQLException {
        String sql = "SELECT l.lab_id,l.lab_name,loc.city FROM laboratory l "
                + "JOIN location loc ON loc.location_id=l.location_id "
                + "WHERE l.active=TRUE ORDER BY l.lab_name";
        List<String[]> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) result.add(new String[]{rows.getString("lab_id"),
                    rows.getString("lab_name"), rows.getString("city")});
        }
        return result;
    }

    public long save(Long testId, long labId, String name, String category,
                     BigDecimal price, String preparation, boolean available) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            if (testId == null) {
                String sql = "INSERT INTO lab_test(lab_id,test_name,category,price,preparation,available) "
                        + "VALUES (?,?,?,?,?,?)";
                try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    bind(statement, labId, name, category, price, preparation, available);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (keys.next()) return keys.getLong(1);
                    }
                }
                throw new SQLException("Database did not return a lab test ID.");
            }

            String sql = "UPDATE lab_test SET lab_id=?,test_name=?,category=?,price=?,preparation=?,available=? "
                    + "WHERE test_id=?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, labId, name, category, price, preparation, available);
                statement.setLong(7, testId);
                if (statement.executeUpdate() == 0) {
                    try (PreparedStatement check = connection.prepareStatement("SELECT 1 FROM lab_test WHERE test_id=?")) {
                        check.setLong(1, testId);
                        try (ResultSet rows = check.executeQuery()) {
                            if (!rows.next()) throw new SQLException("The selected lab test no longer exists.");
                        }
                    }
                }
            }
            return testId;
        }
    }

    private void bind(PreparedStatement statement, long labId, String name, String category,
                      BigDecimal price, String preparation, boolean available) throws SQLException {
        statement.setLong(1, labId);
        statement.setString(2, name);
        statement.setString(3, category);
        statement.setBigDecimal(4, price);
        statement.setString(5, preparation);
        statement.setBoolean(6, available);
    }
}
