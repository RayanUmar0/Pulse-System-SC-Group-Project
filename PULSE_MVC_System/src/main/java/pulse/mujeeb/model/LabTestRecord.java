package pulse.mujeeb.model;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;

/** Domain class Lab Test Record (table lab_test_record): one patient booking of one lab test. Mujeeb. */
public class LabTestRecord {

    private long id;
    private long patientId;
    private String patientName;
    private String testName;
    private String labName;
    private LocalDate testDate;
    private LocalTime testTime;
    private String status;
    private boolean resultUploaded;

    public LabTestRecord(long id, long patientId, String patientName, String testName, String labName) {
        this.id = id;
        this.patientId = patientId;
        this.patientName = patientName;
        this.testName = testName;
        this.labName = labName;
    }

    public long getId() { return id; }
    public long getPatientId() { return patientId; }
    public String getPatientName() { return patientName; }
    public String getTestName() { return testName; }
    public String getLabName() { return labName; }
    public LocalDate getTestDate() { return testDate; }
    public void setTestDate(LocalDate testDate) { this.testDate = testDate; }
    public LocalTime getTestTime() { return testTime; }
    public void setTestTime(LocalTime testTime) { this.testTime = testTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isResultUploaded() { return resultUploaded; }
    public void setResultUploaded(boolean resultUploaded) { this.resultUploaded = resultUploaded; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as LabTestRecord.method(...)
    // Mujeeb - SQL for booking a lab test (from Search for Lab Test) and for choosing the record to upload.
    // Tables: lab_test_record, lab_test, laboratory, user_account, patient_profile, lab_test_result, lab_technician_profile.
    // ======================================================================================

    private static final String SELECT =
            "SELECT r.record_id, r.patient_id, u.full_name, t.test_name, l.lab_name, r.appointment_date, r.appointment_time, "
            + "r.record_status, (SELECT COUNT(*) FROM lab_test_result x WHERE x.record_id = r.record_id) AS has_result "
            + "FROM lab_test_record r JOIN lab_test t ON t.test_id = r.test_id JOIN laboratory l ON l.lab_id = t.lab_id "
            + "JOIN user_account u ON u.user_id = r.patient_id ";

    /**
     * Books a lab test: makes sure the patient_profile row exists, then INSERT lab_test_record (status BOOKED).
     * Returns the new record id.
     */
    public static long book(long patientId, long testId, LocalDate date, LocalTime time) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try (PreparedStatement ensure = connection.prepareStatement("INSERT IGNORE INTO patient_profile (user_id) VALUES (?)");
                 PreparedStatement insert = connection.prepareStatement(
                         "INSERT INTO lab_test_record (patient_id, test_id, appointment_date, appointment_time, record_status) "
                                 + "VALUES (?, ?, ?, ?, 'BOOKED')", Statement.RETURN_GENERATED_KEYS)) {
                ensure.setLong(1, patientId);
                ensure.executeUpdate();
                insert.setLong(1, patientId);
                insert.setLong(2, testId);
                insert.setDate(3, Date.valueOf(date));
                insert.setTime(4, Time.valueOf(time));
                insert.executeUpdate();
                long id;
                try (ResultSet keys = insert.getGeneratedKeys()) {
                    keys.next();
                    id = keys.getLong(1);
                }
                connection.commit();
                return id;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    /** True when the patient already booked this test on this date (not cancelled). */
    public static boolean existsBooking(long patientId, long testId, LocalDate date) throws SQLException {
        String sql = "SELECT COUNT(*) FROM lab_test_record WHERE patient_id = ? AND test_id = ? AND appointment_date = ? "
                + "AND record_status <> 'CANCELLED'";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, patientId);
            query.setLong(2, testId);
            query.setDate(3, Date.valueOf(date));
            try (ResultSet rows = query.executeQuery()) {
                rows.next();
                return rows.getLong(1) > 0;
            }
        }
    }

    /** The patient's own lab bookings (shown under the search). */
    public static List<LabTestRecord> findByPatient(long patientId) throws SQLException {
        return list(SELECT + "WHERE r.patient_id = ? ORDER BY r.appointment_date DESC", patientId, 0);
    }

    /**
     * Upload step 2-4: records of THIS patient, for tests of THE TECHNICIAN'S laboratory, that are booked
     * and have no result yet.
     */
    public static List<LabTestRecord> findUploadable(long patientId, long labId) throws SQLException {
        return list(SELECT + "WHERE r.patient_id = ? AND t.lab_id = ? AND r.record_status = 'BOOKED' "
                + "AND NOT EXISTS (SELECT 1 FROM lab_test_result x WHERE x.record_id = r.record_id) "
                + "ORDER BY r.appointment_date", patientId, labId);
    }

    /** Every booked record of the technician's laboratory still waiting for a report (to help find patient IDs). */
    public static List<LabTestRecord> findWaitingForLab(long labId) throws SQLException {
        return list(SELECT + "WHERE t.lab_id = ? AND r.record_status = 'BOOKED' "
                + "AND NOT EXISTS (SELECT 1 FROM lab_test_result x WHERE x.record_id = r.record_id) "
                + "ORDER BY r.appointment_date", labId, 0);
    }

    /** The laboratory a technician works at (0 when not assigned). */
    public static long findLabOfTechnician(long technicianId) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(
                     "SELECT lab_id FROM lab_technician_profile WHERE user_id = ?")) {
            query.setLong(1, technicianId);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? rows.getLong(1) : 0;
            }
        }
    }

    private static List<LabTestRecord> list(String sql, long first, long second) throws SQLException {
        List<LabTestRecord> records = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, first);
            if (second > 0) query.setLong(2, second);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    LabTestRecord record = new LabTestRecord(rows.getLong("record_id"), rows.getLong("patient_id"),
                            rows.getString("full_name"), rows.getString("test_name"), rows.getString("lab_name"));
                    record.setTestDate(rows.getDate("appointment_date").toLocalDate());
                    record.setTestTime(rows.getTime("appointment_time").toLocalTime());
                    record.setStatus(rows.getString("record_status"));
                    record.setResultUploaded(rows.getLong("has_result") > 0);
                    records.add(record);
                }
            }
        }
        return records;
    }
}
