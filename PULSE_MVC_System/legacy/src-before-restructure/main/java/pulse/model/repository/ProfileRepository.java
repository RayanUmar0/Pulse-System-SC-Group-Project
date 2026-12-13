package pulse.model.repository;

import pulse.model.DatabaseConnection;
import pulse.model.entity.Domain.Profile;
import pulse.model.entity.Domain.Role;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/** Reads and saves patient/doctor profile data and its normalized location row. */
public final class ProfileRepository {
    public Profile load(long userId, Role role) throws SQLException {
        String sql;
        if (role == Role.PATIENT) {
            sql = "SELECT u.full_name,u.email,p.contact_number,p.date_of_birth,l.address_line,l.city,l.region "
                    + "FROM user_account u JOIN patient_profile p ON p.user_id=u.user_id "
                    + "LEFT JOIN location l ON l.location_id=p.location_id WHERE u.user_id=?";
        } else if (role == Role.DOCTOR) {
            sql = "SELECT u.full_name,u.email,d.contact_number,d.specialization,d.qualifications,d.experience_years, "
                    + "d.consultation_fee,l.address_line,l.city,l.region "
                    + "FROM user_account u JOIN doctor_profile d ON d.user_id=u.user_id "
                    + "LEFT JOIN location l ON l.location_id=d.location_id WHERE u.user_id=?";
        } else {
            throw new SQLException("This role does not have an editable profile.");
        }
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) return null;
                if (role == Role.PATIENT) {
                    Date dob = row.getDate("date_of_birth");
                    return new Profile(row.getString("full_name"), row.getString("email"),
                            row.getString("contact_number"), dob == null ? null : dob.toLocalDate(),
                            row.getString("address_line"), row.getString("city"), row.getString("region"),
                            "", "", null, BigDecimal.ZERO);
                }
                int years = row.getInt("experience_years");
                Integer experience = row.wasNull() ? null : years;
                return new Profile(row.getString("full_name"), row.getString("email"),
                        row.getString("contact_number"), null, row.getString("address_line"),
                        row.getString("city"), row.getString("region"), row.getString("specialization"),
                        row.getString("qualifications"), experience, row.getBigDecimal("consultation_fee"));
            }
        }
    }

    public void savePatient(long userId, String name, String contact, LocalDate dob,
                            String address, String city, String region) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                long locationId = findOrCreateLocation(connection, address, city, region);
                try (PreparedStatement account = connection.prepareStatement(
                        "UPDATE user_account SET full_name=? WHERE user_id=? AND role='PATIENT' AND account_status='ACTIVE'")) {
                    account.setString(1, name); account.setLong(2, userId);
                    if (account.executeUpdate() != 1) throw new SQLException("Active patient account was not found.");
                }
                try (PreparedStatement profile = connection.prepareStatement(
                        "UPDATE patient_profile SET contact_number=?,date_of_birth=?,location_id=? WHERE user_id=?")) {
                    profile.setString(1, contact); profile.setDate(2, Date.valueOf(dob));
                    profile.setLong(3, locationId); profile.setLong(4, userId);
                    profile.executeUpdate();
                }
                connection.commit();
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    public void saveDoctor(long userId, String name, String contact, String specialty,
                           String qualifications, int experience, BigDecimal fee,
                           String address, String city, String region) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                long locationId = findOrCreateLocation(connection, address, city, region);
                try (PreparedStatement account = connection.prepareStatement(
                        "UPDATE user_account SET full_name=? WHERE user_id=? AND role='DOCTOR' AND account_status='ACTIVE'")) {
                    account.setString(1, name); account.setLong(2, userId);
                    if (account.executeUpdate() != 1) throw new SQLException("Active doctor account was not found.");
                }
                try (PreparedStatement profile = connection.prepareStatement(
                        "UPDATE doctor_profile SET specialization=?,qualifications=?,experience_years=?,location_id=?, "
                                + "contact_number=?,consultation_fee=?,profile_active=TRUE WHERE user_id=?")) {
                    profile.setString(1, specialty); profile.setString(2, qualifications); profile.setInt(3, experience);
                    profile.setLong(4, locationId); profile.setString(5, contact); profile.setBigDecimal(6, fee);
                    profile.setLong(7, userId); profile.executeUpdate();
                }
                connection.commit();
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    private long findOrCreateLocation(Connection connection, String address, String city, String region) throws SQLException {
        String lookup = "SELECT location_id FROM location WHERE address_line=? AND city=? AND COALESCE(region,'')=? AND COALESCE(postal_code,'')='' LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(lookup)) {
            statement.setString(1, address); statement.setString(2, city); statement.setString(3, region);
            try (ResultSet rows = statement.executeQuery()) { if (rows.next()) return rows.getLong(1); }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO location(address_line,city,region,postal_code) VALUES (?,?,?,NULL)",
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, address); statement.setString(2, city); statement.setString(3, region);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) { if (keys.next()) return keys.getLong(1); }
        }
        throw new SQLException("Location record could not be saved.");
    }
}
