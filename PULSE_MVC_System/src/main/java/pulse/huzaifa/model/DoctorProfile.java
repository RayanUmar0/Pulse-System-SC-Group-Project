package pulse.huzaifa.model;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;

/**
 * Domain class Doctor (tables doctor_profile + user_account + specialty + location).
 * Use cases: Manage Doctor Profile, Search for Doctor (Huzaifa).
 */
public class DoctorProfile {

    private long userId;
    private String fullName;
    private String email;
    private long specialtyId;
    private String specialtyName;
    private String qualifications;
    private Integer experienceYears;
    private String addressLine;
    private String city;
    private String contactNumber;
    private BigDecimal consultationFee;
    private int freeSlots;
    private String nextFreeSlot;

    public DoctorProfile(long userId, String fullName, String email) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
    }

    public long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public long getSpecialtyId() { return specialtyId; }
    public void setSpecialtyId(long specialtyId) { this.specialtyId = specialtyId; }
    public String getSpecialtyName() { return specialtyName; }
    public void setSpecialtyName(String specialtyName) { this.specialtyName = specialtyName; }
    public String getQualifications() { return qualifications; }
    public void setQualifications(String qualifications) { this.qualifications = qualifications; }
    public Integer getExperienceYears() { return experienceYears; }
    public void setExperienceYears(Integer experienceYears) { this.experienceYears = experienceYears; }
    public String getAddressLine() { return addressLine; }
    public void setAddressLine(String addressLine) { this.addressLine = addressLine; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal consultationFee) { this.consultationFee = consultationFee; }
    public int getFreeSlots() { return freeSlots; }
    public void setFreeSlots(int freeSlots) { this.freeSlots = freeSlots; }
    public String getNextFreeSlot() { return nextFreeSlot; }
    public void setNextFreeSlot(String nextFreeSlot) { this.nextFreeSlot = nextFreeSlot; }

    /** A profile is complete when patients can find and book it. */
    public boolean isComplete() {
        return specialtyId > 0 && consultationFee != null && consultationFee.signum() > 0 && city != null && !city.isBlank();
    }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as DoctorProfile.method(...)
    // Huzaifa - SQL for Manage Doctor Profile and Search for Doctor.
    // Tables: doctor_profile, user_account, specialty, location, doctor_schedule.
    // ======================================================================================

    private static final String SELECT_DOCTOR =
            "SELECT u.user_id, u.full_name, u.email, d.specialty_id, s.specialty_name, d.qualifications, "
            + "d.experience_years, loc.address_line, loc.city, d.contact_number, d.consultation_fee, "
            + "(SELECT COUNT(*) FROM doctor_schedule x WHERE x.doctor_id = d.user_id AND x.slot_status = 'AVAILABLE' "
            + "   AND (x.slot_date > CURDATE() OR (x.slot_date = CURDATE() AND x.start_time > CURTIME()))) AS free_slots, "
            + "(SELECT CONCAT(x.slot_date, ' ', TIME_FORMAT(x.start_time, '%H:%i')) FROM doctor_schedule x "
            + "   WHERE x.doctor_id = d.user_id AND x.slot_status = 'AVAILABLE' "
            + "   AND (x.slot_date > CURDATE() OR (x.slot_date = CURDATE() AND x.start_time > CURTIME())) "
            + "   ORDER BY x.slot_date, x.start_time LIMIT 1) AS next_slot "
            + "FROM doctor_profile d JOIN user_account u ON u.user_id = d.user_id "
            + "LEFT JOIN specialty s ON s.specialty_id = d.specialty_id "
            + "LEFT JOIN location loc ON loc.location_id = d.location_id ";

    /** Manage Doctor Profile: SELECT the doctor's saved profile (null when the row is missing). */
    public static DoctorProfile findByUserId(long doctorId) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(SELECT_DOCTOR + "WHERE d.user_id = ?")) {
            query.setLong(1, doctorId);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? read(rows) : null;
            }
        }
    }

    /**
     * Manage Doctor Profile: UPDATE doctor_profile with the validated values.
     * INSERT IGNORE first makes sure the row exists (accounts created before profiles existed).
     */
    public static void update(DoctorProfile profile, long locationId) throws SQLException {
        String ensure = "INSERT IGNORE INTO doctor_profile (user_id) VALUES (?)";
        String update = "UPDATE doctor_profile SET specialty_id = ?, qualifications = ?, experience_years = ?, "
                + "location_id = ?, contact_number = ?, consultation_fee = ?, profile_active = TRUE WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try (PreparedStatement first = connection.prepareStatement(ensure);
                 PreparedStatement second = connection.prepareStatement(update)) {
                first.setLong(1, profile.getUserId());
                first.executeUpdate();
                second.setLong(1, profile.getSpecialtyId());
                second.setString(2, profile.getQualifications());
                second.setInt(3, profile.getExperienceYears());
                second.setLong(4, locationId);
                second.setString(5, profile.getContactNumber());
                second.setBigDecimal(6, profile.getConsultationFee());
                second.setLong(7, profile.getUserId());
                second.executeUpdate();
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();   // the earlier saved profile stays unchanged (alternate scenario 4)
                throw exception;
            }
        }
    }

    /**
     * Search for Doctor: active doctors with a complete profile matching the filters.
     * Any filter that is 0 / empty / null is ignored, so blank filters list every doctor.
     */
    public static List<DoctorProfile> search(long specialtyId, String city, String name, BigDecimal maxFee,
                                      boolean onlyWithFreeSlots) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_DOCTOR)
                .append("WHERE u.account_status = 'ACTIVE' AND d.profile_active = TRUE ")
                .append("AND d.specialty_id IS NOT NULL AND d.consultation_fee > 0 AND d.location_id IS NOT NULL ");
        List<Object> values = new ArrayList<>();
        if (specialtyId > 0) { sql.append("AND d.specialty_id = ? "); values.add(specialtyId); }
        if (!city.isEmpty()) { sql.append("AND loc.city = ? "); values.add(city); }
        if (!name.isEmpty()) { sql.append("AND u.full_name LIKE ? "); values.add("%" + name + "%"); }
        if (maxFee != null) { sql.append("AND d.consultation_fee <= ? "); values.add(maxFee); }
        if (onlyWithFreeSlots) {
            sql.append("AND EXISTS (SELECT 1 FROM doctor_schedule x WHERE x.doctor_id = d.user_id AND x.slot_status = 'AVAILABLE' ")
               .append("AND (x.slot_date > CURDATE() OR (x.slot_date = CURDATE() AND x.start_time > CURTIME()))) ");
        }
        sql.append("ORDER BY u.full_name");
        List<DoctorProfile> doctors = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < values.size(); i++) query.setObject(i + 1, values.get(i));
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) doctors.add(read(rows));
            }
        }
        return doctors;
    }

    private static DoctorProfile read(ResultSet rows) throws SQLException {
        DoctorProfile doctor = new DoctorProfile(rows.getLong("user_id"), rows.getString("full_name"), rows.getString("email"));
        doctor.setSpecialtyId(rows.getLong("specialty_id"));
        doctor.setSpecialtyName(rows.getString("specialty_name"));
        doctor.setQualifications(rows.getString("qualifications"));
        int years = rows.getInt("experience_years");
        doctor.setExperienceYears(rows.wasNull() ? null : years);
        doctor.setAddressLine(rows.getString("address_line"));
        doctor.setCity(rows.getString("city"));
        doctor.setContactNumber(rows.getString("contact_number"));
        doctor.setConsultationFee(rows.getBigDecimal("consultation_fee"));
        doctor.setFreeSlots(rows.getInt("free_slots"));
        doctor.setNextFreeSlot(rows.getString("next_slot"));
        return doctor;
    }
}
