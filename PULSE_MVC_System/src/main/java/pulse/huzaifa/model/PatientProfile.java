package pulse.huzaifa.model;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import pulse.common.db.DatabaseConnection;

/** Domain class Patient (tables patient_profile + user_account + location). Use case: Manage Patient Profile (Huzaifa). */
public class PatientProfile {

    private long userId;
    private String fullName;
    private String email;
    private String contactNumber;
    private LocalDate dateOfBirth;
    private String addressLine;
    private String city;

    public PatientProfile(long userId, String fullName, String email) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
    }

    public long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public String getAddressLine() { return addressLine; }
    public void setAddressLine(String addressLine) { this.addressLine = addressLine; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as PatientProfile.method(...)
    // Huzaifa - SQL for Manage Patient Profile. Tables: user_account, patient_profile, location.
    // ======================================================================================

    /** SELECT the patient's name, email, contact, date of birth and address. */
    public static PatientProfile findByUserId(long patientId) throws SQLException {
        String sql = "SELECT u.user_id, u.full_name, u.email, p.contact_number, p.date_of_birth, loc.address_line, loc.city "
                + "FROM user_account u LEFT JOIN patient_profile p ON p.user_id = u.user_id "
                + "LEFT JOIN location loc ON loc.location_id = p.location_id WHERE u.user_id = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, patientId);
            try (ResultSet rows = query.executeQuery()) {
                if (!rows.next()) return null;
                PatientProfile profile = new PatientProfile(rows.getLong("user_id"), rows.getString("full_name"), rows.getString("email"));
                profile.setContactNumber(rows.getString("contact_number"));
                Date dob = rows.getDate("date_of_birth");
                profile.setDateOfBirth(dob == null ? null : dob.toLocalDate());
                profile.setAddressLine(rows.getString("address_line"));
                profile.setCity(rows.getString("city"));
                return profile;
            }
        }
    }

    /**
     * Saves the profile in ONE transaction:
     *   UPDATE user_account SET full_name
     *   INSERT patient_profile ... ON DUPLICATE KEY UPDATE contact, date of birth, location
     */
    public static void update(PatientProfile profile, long locationId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try (PreparedStatement name = connection.prepareStatement(
                         "UPDATE user_account SET full_name = ? WHERE user_id = ?");
                 PreparedStatement details = connection.prepareStatement(
                         "INSERT INTO patient_profile (user_id, contact_number, date_of_birth, location_id) VALUES (?, ?, ?, ?) "
                                 + "ON DUPLICATE KEY UPDATE contact_number = VALUES(contact_number), "
                                 + "date_of_birth = VALUES(date_of_birth), location_id = VALUES(location_id)")) {
                name.setString(1, profile.getFullName());
                name.setLong(2, profile.getUserId());
                name.executeUpdate();
                details.setLong(1, profile.getUserId());
                details.setString(2, profile.getContactNumber());
                details.setDate(3, Date.valueOf(profile.getDateOfBirth()));
                details.setLong(4, locationId);
                details.executeUpdate();
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }
}
