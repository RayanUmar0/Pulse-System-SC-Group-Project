package pulse.mujeeb.model;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;
import pulse.common.model.LookupItem;

/** Domain class Lab Test Result (table lab_test_result): the uploaded report of one test record. Mujeeb. */
public class LabResult {

    private long id;
    private long recordId;
    private String patientName;
    private String testName;
    private String labName;
    private LocalDate reportDate;
    private String fileName;
    private String mimeType;
    private byte[] content;   // only filled when the report is opened

    public LabResult(long id, long recordId, String patientName, String testName, String labName) {
        this.id = id;
        this.recordId = recordId;
        this.patientName = patientName;
        this.testName = testName;
        this.labName = labName;
    }

    public long getId() { return id; }
    public long getRecordId() { return recordId; }
    public String getPatientName() { return patientName; }
    public String getTestName() { return testName; }
    public String getLabName() { return labName; }
    public LocalDate getReportDate() { return reportDate; }
    public void setReportDate(LocalDate reportDate) { this.reportDate = reportDate; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public byte[] getContent() { return content; }
    public void setContent(byte[] content) { this.content = content; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as LabResult.method(...)
    // Mujeeb - SQL for Upload Lab Test Results and View Lab Test Results.
    // Tables: lab_test_result, lab_test_record, lab_test, laboratory, user_account, doctor_appointment, doctor_schedule.
    // ======================================================================================

    private static final String SELECT =
            "SELECT x.result_id, x.record_id, u.full_name, t.test_name, l.lab_name, x.report_date, x.file_name, x.mime_type, "
            + "r.patient_id FROM lab_test_result x JOIN lab_test_record r ON r.record_id = x.record_id "
            + "JOIN lab_test t ON t.test_id = r.test_id JOIN laboratory l ON l.lab_id = t.lab_id "
            + "JOIN user_account u ON u.user_id = r.patient_id ";

    /**
     * Upload: ONE transaction
     *   INSERT INTO lab_test_result (record, report date, file, uploading technician)
     *   UPDATE lab_test_record SET record_status = 'COMPLETED'
     * UNIQUE (record_id) means one report per test record.
     */
    public static void insert(long recordId, java.time.LocalDate reportDate, String fileName, String mimeType,
                       byte[] content, long technicianId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try (PreparedStatement insert = connection.prepareStatement(
                         "INSERT INTO lab_test_result (record_id, report_date, file_name, mime_type, file_content, uploaded_by) "
                                 + "VALUES (?, ?, ?, ?, ?, ?)");
                 PreparedStatement complete = connection.prepareStatement(
                         "UPDATE lab_test_record SET record_status = 'COMPLETED' WHERE record_id = ?")) {
                insert.setLong(1, recordId);
                insert.setDate(2, Date.valueOf(reportDate));
                insert.setString(3, fileName);
                insert.setString(4, mimeType);
                insert.setBytes(5, content);
                insert.setLong(6, technicianId);
                insert.executeUpdate();
                complete.setLong(1, recordId);
                complete.executeUpdate();
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    /** View: all results of one patient (without the file bytes). */
    public static List<LabResult> findByPatient(long patientId) throws SQLException {
        List<LabResult> results = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(SELECT + "WHERE r.patient_id = ? ORDER BY x.report_date DESC")) {
            query.setLong(1, patientId);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) results.add(read(rows));
            }
        }
        return results;
    }

    /** One result WITH its file bytes; also returns the owner patient id in ownerId[0] for the permission check. */
    public static LabResult findWithFile(long resultId, long[] ownerId) throws SQLException {
        String sql = SELECT.replace("SELECT x.result_id", "SELECT x.file_content, x.result_id") + "WHERE x.result_id = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, resultId);
            try (ResultSet rows = query.executeQuery()) {
                if (!rows.next()) return null;
                ownerId[0] = rows.getLong("patient_id");
                LabResult result = read(rows);
                result.setContent(rows.getBytes("file_content"));
                return result;
            }
        }
    }

    /**
     * Doctor permission rule: a doctor may see a patient's results only when that patient has
     * a (not cancelled) appointment with this doctor.
     */
    public static boolean doctorMayView(long doctorId, long patientId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
                + "WHERE s.doctor_id = ? AND a.patient_id = ? AND a.appointment_status <> 'CANCELLED'";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, doctorId);
            query.setLong(2, patientId);
            try (ResultSet rows = query.executeQuery()) {
                rows.next();
                return rows.getLong(1) > 0;
            }
        }
    }

    /** The doctor's patients (dropdown on the doctor's View Lab Test Results screen). */
    public static List<LookupItem> findPatientsOfDoctor(long doctorId) throws SQLException {
        String sql = "SELECT DISTINCT u.user_id, CONCAT(u.full_name, ' (ID ', u.user_id, ')') FROM doctor_appointment a "
                + "JOIN doctor_schedule s ON s.schedule_id = a.schedule_id JOIN user_account u ON u.user_id = a.patient_id "
                + "WHERE s.doctor_id = ? AND a.appointment_status <> 'CANCELLED' ORDER BY 2";
        List<LookupItem> patients = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, doctorId);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) patients.add(new LookupItem(rows.getLong(1), rows.getString(2)));
            }
        }
        return patients;
    }

    private static LabResult read(ResultSet rows) throws SQLException {
        LabResult result = new LabResult(rows.getLong("result_id"), rows.getLong("record_id"), rows.getString("full_name"),
                rows.getString("test_name"), rows.getString("lab_name"));
        result.setReportDate(rows.getDate("report_date").toLocalDate());
        result.setFileName(rows.getString("file_name"));
        result.setMimeType(rows.getString("mime_type"));
        return result;
    }
}
