package pulse.model.repository;

import pulse.model.DatabaseConnection;
import pulse.model.entity.Domain.Disease;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** SQL operations for the disease catalogue and admin updates. */
public final class DiseaseRepository {
    public List<Disease> search(String query) throws SQLException {
        String sql = "SELECT disease_id,disease_name,symptoms,causes,description,treatment_info,related_specialty "
                + "FROM disease WHERE (?='' OR disease_name LIKE ? OR symptoms LIKE ? OR related_specialty LIKE ?) "
                + "ORDER BY disease_name LIMIT 250";
        String like = "%" + query + "%";
        List<Disease> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, query); statement.setString(2, like); statement.setString(3, like); statement.setString(4, like);
            try (ResultSet rows = statement.executeQuery()) { while (rows.next()) result.add(read(rows)); }
        }
        return result;
    }

    public long save(long adminId, Long diseaseId, String name, String symptoms, String causes,
                     String description, String treatment, String specialty) throws SQLException {
        String sql;
        if (diseaseId == null) {
            sql = "INSERT INTO disease(disease_name,symptoms,causes,description,treatment_info,related_specialty,updated_by) VALUES (?,?,?,?,?,?,?)";
        } else {
            sql = "UPDATE disease SET disease_name=?,symptoms=?,causes=?,description=?,treatment_info=?,related_specialty=?,updated_by=? WHERE disease_id=?";
        }
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name); statement.setString(2, symptoms); statement.setString(3, causes);
            statement.setString(4, description); statement.setString(5, treatment); statement.setString(6, specialty);
            statement.setLong(7, adminId);
            if (diseaseId != null) statement.setLong(8, diseaseId);
            if (statement.executeUpdate() != 1) throw new SQLException("Disease record was not found or could not be saved.");
            if (diseaseId != null) return diseaseId;
            try (ResultSet keys = statement.getGeneratedKeys()) { if (keys.next()) return keys.getLong(1); }
        }
        throw new SQLException("Disease ID was not returned.");
    }

    public List<Disease> all() throws SQLException { return search(""); }

    private static Disease read(ResultSet rows) throws SQLException {
        return new Disease(rows.getLong("disease_id"), rows.getString("disease_name"),
                rows.getString("symptoms"), rows.getString("causes"), rows.getString("description"),
                rows.getString("treatment_info"), rows.getString("related_specialty"));
    }
}
