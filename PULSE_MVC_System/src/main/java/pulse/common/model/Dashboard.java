package pulse.common.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;

/**
 * Real numbers for the Home dashboard cards (no fake values). Each method runs one COUNT query.
 * Used by HomeController only.
 */
public final class Dashboard {
    private Dashboard() { }

    /** Runs "SELECT COUNT(*) ..." with up to two id parameters and returns the number. */
    public static long count(String sql, long... ids) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            for (int i = 0; i < ids.length; i++) query.setLong(i + 1, ids[i]);
            try (ResultSet rows = query.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        }
    }

    // ---- the queries, one per card ----
    public static final String PATIENT_UPCOMING =
            "SELECT COUNT(*) FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
            + "WHERE a.patient_id = ? AND a.appointment_status = 'CONFIRMED' AND s.slot_date >= CURDATE()";
    public static final String PATIENT_LAB_BOOKED =
            "SELECT COUNT(*) FROM lab_test_record WHERE patient_id = ? AND record_status = 'BOOKED'";
    public static final String PATIENT_RESULTS =
            "SELECT COUNT(*) FROM lab_test_result r JOIN lab_test_record t ON t.record_id = r.record_id WHERE t.patient_id = ?";
    public static final String PATIENT_UNPAID =
            "SELECT (SELECT COUNT(*) FROM doctor_appointment a WHERE a.patient_id = ? AND a.appointment_status <> 'CANCELLED' "
            + " AND NOT EXISTS (SELECT 1 FROM payment p WHERE p.appointment_id = a.appointment_id AND p.payment_status = 'SUCCESS')) "
            + "+ (SELECT COUNT(*) FROM lab_test_record r WHERE r.patient_id = ? AND r.record_status <> 'CANCELLED' "
            + " AND NOT EXISTS (SELECT 1 FROM payment p WHERE p.lab_record_id = r.record_id AND p.payment_status = 'SUCCESS'))";

    public static final String DOCTOR_UPCOMING =
            "SELECT COUNT(*) FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
            + "WHERE s.doctor_id = ? AND a.appointment_status = 'CONFIRMED' AND s.slot_date >= CURDATE()";
    public static final String DOCTOR_FREE_SLOTS =
            "SELECT COUNT(*) FROM doctor_schedule WHERE doctor_id = ? AND slot_status = 'AVAILABLE' AND slot_date >= CURDATE()";
    public static final String DOCTOR_CONSULTATIONS =
            "SELECT COUNT(*) FROM consultation c JOIN doctor_appointment a ON a.appointment_id = c.appointment_id "
            + "JOIN doctor_schedule s ON s.schedule_id = a.schedule_id WHERE s.doctor_id = ? AND c.consultation_status = 'COMPLETED'";
    public static final String DOCTOR_PATIENTS =
            "SELECT COUNT(DISTINCT a.patient_id) FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
            + "WHERE s.doctor_id = ? AND a.appointment_status <> 'CANCELLED'";

    public static final String TECH_WAITING =
            "SELECT COUNT(*) FROM lab_test_record r JOIN lab_test t ON t.test_id = r.test_id "
            + "JOIN lab_technician_profile p ON p.lab_id = t.lab_id WHERE p.user_id = ? AND r.record_status = 'BOOKED' "
            + "AND NOT EXISTS (SELECT 1 FROM lab_test_result x WHERE x.record_id = r.record_id)";
    public static final String TECH_UPLOADED = "SELECT COUNT(*) FROM lab_test_result WHERE uploaded_by = ?";

    public static final String ADMIN_ACTIVE_USERS = "SELECT COUNT(*) FROM user_account WHERE account_status = 'ACTIVE'";
    public static final String ADMIN_DOCTORS = "SELECT COUNT(*) FROM user_account WHERE role = 'DOCTOR' AND account_status = 'ACTIVE'";
    public static final String ADMIN_LABS = "SELECT COUNT(*) FROM laboratory WHERE active = TRUE";
    public static final String ADMIN_TESTS = "SELECT COUNT(*) FROM lab_test WHERE available = TRUE";
    public static final String ADMIN_DISEASES = "SELECT COUNT(*) FROM disease";
    public static final String ADMIN_SPECIALTIES = "SELECT COUNT(*) FROM specialty WHERE active = TRUE";

    /** Runs one "agenda" query (columns: when, title, detail, status) and returns at most 6 rows. */
    public static List<String[]> agenda(String sql, long... ids) throws SQLException {
        List<String[]> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            for (int i = 0; i < ids.length; i++) query.setLong(i + 1, ids[i]);
            try (ResultSet result = query.executeQuery()) {
                while (result.next() && rows.size() < 6) {
                    rows.add(new String[] { result.getString(1), result.getString(2), result.getString(3), result.getString(4) });
                }
            }
        }
        return rows;
    }

    // ---- "Up next" lists on Home, one per role ----
    public static final String PATIENT_AGENDA =
            "SELECT CONCAT(DATE_FORMAT(s.slot_date, '%a %d %b'), ', ', TIME_FORMAT(s.start_time, '%H:%i')), "
            + " CONCAT('Dr. ', u.full_name), CONCAT(LOWER(a.appointment_type), ' appointment'), a.appointment_status, "
            + " TIMESTAMP(s.slot_date, s.start_time) AS sort_key "
            + "FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
            + "JOIN user_account u ON u.user_id = s.doctor_id "
            + "WHERE a.patient_id = ? AND a.appointment_status = 'CONFIRMED' AND s.slot_date >= CURDATE() "
            + "UNION ALL "
            + "SELECT CONCAT(DATE_FORMAT(r.appointment_date, '%a %d %b'), ', ', TIME_FORMAT(r.appointment_time, '%H:%i')), "
            + " t.test_name, CONCAT('lab test at ', l.lab_name), r.record_status, TIMESTAMP(r.appointment_date, r.appointment_time) "
            + "FROM lab_test_record r JOIN lab_test t ON t.test_id = r.test_id JOIN laboratory l ON l.lab_id = t.lab_id "
            + "WHERE r.patient_id = ? AND r.record_status = 'BOOKED' AND r.appointment_date >= CURDATE() "
            + "ORDER BY sort_key";
    public static final String DOCTOR_AGENDA =
            "SELECT CONCAT(DATE_FORMAT(s.slot_date, '%a %d %b'), ', ', TIME_FORMAT(s.start_time, '%H:%i')), u.full_name, "
            + " CONCAT(LOWER(a.appointment_type), ' appointment'), a.appointment_status "
            + "FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
            + "JOIN user_account u ON u.user_id = a.patient_id "
            + "WHERE s.doctor_id = ? AND a.appointment_status = 'CONFIRMED' AND s.slot_date >= CURDATE() "
            + "ORDER BY s.slot_date, s.start_time";
    public static final String TECH_AGENDA =
            "SELECT CONCAT(DATE_FORMAT(r.appointment_date, '%a %d %b'), ', ', TIME_FORMAT(r.appointment_time, '%H:%i')), "
            + " t.test_name, CONCAT('patient ', u.full_name, ' (ID ', r.patient_id, ')'), 'WAITING' "
            + "FROM lab_test_record r JOIN lab_test t ON t.test_id = r.test_id "
            + "JOIN lab_technician_profile p ON p.lab_id = t.lab_id JOIN user_account u ON u.user_id = r.patient_id "
            + "WHERE p.user_id = ? AND r.record_status = 'BOOKED' "
            + "AND NOT EXISTS (SELECT 1 FROM lab_test_result x WHERE x.record_id = r.record_id) "
            + "ORDER BY r.appointment_date, r.appointment_time";
    public static final String ADMIN_AGENDA =
            "SELECT DATE_FORMAT(l.changed_at, '%a %d %b, %H:%i'), REPLACE(l.action_name, '_', ' '), "
            + " CONCAT(t.full_name, ' by ', a.full_name), t.account_status "
            + "FROM account_change_log l JOIN user_account t ON t.user_id = l.target_user_id "
            + "JOIN user_account a ON a.user_id = l.admin_id ORDER BY l.changed_at DESC, l.log_id DESC";
}
