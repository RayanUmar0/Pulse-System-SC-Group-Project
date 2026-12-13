package pulse.rayan.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;

/** Domain class Disease Information (table disease, linked to a Specialty). Use case: Manage Disease Information (Rayan). */
public class Disease {

    private long id;
    private String name;
    private String symptoms;
    private String causes;
    private String description;
    private String treatment;
    private long specialtyId;
    private String specialtyName;

    public Disease(long id, String name) {
        this.id = id;
        this.name = name;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }
    public String getCauses() { return causes; }
    public void setCauses(String causes) { this.causes = causes; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getTreatment() { return treatment; }
    public void setTreatment(String treatment) { this.treatment = treatment; }
    public long getSpecialtyId() { return specialtyId; }
    public void setSpecialtyId(long specialtyId) { this.specialtyId = specialtyId; }
    public String getSpecialtyName() { return specialtyName; }
    public void setSpecialtyName(String specialtyName) { this.specialtyName = specialtyName; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as Disease.method(...)
    // Rayan - SQL for Manage Disease Information and the read-only Disease Information screen. Tables: disease, specialty.
    // ======================================================================================

    private static final String SELECT =
            "SELECT d.disease_id, d.disease_name, d.symptoms, d.causes, d.description, d.treatment_info, d.specialty_id, "
            + "s.specialty_name FROM disease d LEFT JOIN specialty s ON s.specialty_id = d.specialty_id ";

    /** Diseases whose name or symptoms contain the text (empty text = all). */
    public static List<Disease> search(String text) throws SQLException {
        List<Disease> diseases = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(
                     SELECT + "WHERE d.disease_name LIKE ? OR d.symptoms LIKE ? ORDER BY d.disease_name")) {
            query.setString(1, "%" + text + "%");
            query.setString(2, "%" + text + "%");
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) diseases.add(read(rows));
            }
        }
        return diseases;
    }

    /** Alternate 1: id of a disease with the same name (case-insensitive), 0 when none. */
    public static long findIdByName(String name) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement("SELECT disease_id FROM disease WHERE disease_name = ?")) {
            query.setString(1, name);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? rows.getLong(1) : 0;
            }
        }
    }

    /** INSERT a new disease, recording the admin who saved it. */
    public static void insert(Disease disease, long adminId) throws SQLException {
        String sql = "INSERT INTO disease (disease_name, symptoms, causes, description, treatment_info, specialty_id, updated_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement insert = connection.prepareStatement(sql)) {
            fill(insert, disease, adminId);
            insert.executeUpdate();
        }
    }

    /** UPDATE an existing disease. */
    public static void update(Disease disease, long adminId) throws SQLException {
        String sql = "UPDATE disease SET disease_name = ?, symptoms = ?, causes = ?, description = ?, treatment_info = ?, "
                + "specialty_id = ?, updated_by = ? WHERE disease_id = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement update = connection.prepareStatement(sql)) {
            fill(update, disease, adminId);
            update.setLong(8, disease.getId());
            update.executeUpdate();
        }
    }

    private static void fill(PreparedStatement statement, Disease d, long adminId) throws SQLException {
        statement.setString(1, d.getName());
        statement.setString(2, d.getSymptoms());
        statement.setString(3, d.getCauses());
        statement.setString(4, d.getDescription());
        statement.setString(5, d.getTreatment());
        if (d.getSpecialtyId() > 0) statement.setLong(6, d.getSpecialtyId()); else statement.setNull(6, java.sql.Types.BIGINT);
        statement.setLong(7, adminId);
    }

    private static Disease read(ResultSet rows) throws SQLException {
        Disease d = new Disease(rows.getLong("disease_id"), rows.getString("disease_name"));
        d.setSymptoms(rows.getString("symptoms"));
        d.setCauses(rows.getString("causes"));
        d.setDescription(rows.getString("description"));
        d.setTreatment(rows.getString("treatment_info"));
        d.setSpecialtyId(rows.getLong("specialty_id"));
        d.setSpecialtyName(rows.getString("specialty_name") == null ? "" : rows.getString("specialty_name"));
        return d;
    }
}
