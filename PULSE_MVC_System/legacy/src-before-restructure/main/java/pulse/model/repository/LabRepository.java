package pulse.model.repository;

import pulse.model.DatabaseConnection;
import pulse.model.entity.Domain.LabOffering;
import pulse.model.entity.Domain.LabRecord;
import pulse.model.entity.Domain.LabResult;
import pulse.model.entity.Domain.ResultFile;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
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

/** SQL operations for test search, bookings, technician uploads and report access. */
public final class LabRepository {
    public List<LabOffering> searchTests(long patientId, String name, String category,
                                         String lab, String city) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT t.test_id,t.test_name,t.category,l.lab_name,loc.city,t.price, "
                + "t.preparation,t.available,EXISTS(SELECT 1 FROM lab_test_record r JOIN lab_test_result rr ON rr.record_id=r.record_id "
                + "WHERE r.patient_id=? AND r.test_id=t.test_id) AS has_past_result "
                + "FROM lab_test t JOIN laboratory l ON l.lab_id=t.lab_id JOIN location loc ON loc.location_id=l.location_id "
                + "WHERE l.active=TRUE");
        List<String> parameters = new ArrayList<>();
        if (!name.isBlank()) { sql.append(" AND t.test_name LIKE ?"); parameters.add("%"+name+"%"); }
        if (!category.isBlank()) { sql.append(" AND t.category LIKE ?"); parameters.add("%"+category+"%"); }
        if (!lab.isBlank()) { sql.append(" AND l.lab_name LIKE ?"); parameters.add("%"+lab+"%"); }
        if (!city.isBlank()) { sql.append(" AND loc.city LIKE ?"); parameters.add("%"+city+"%"); }
        sql.append(" ORDER BY t.available DESC,t.test_name,l.lab_name LIMIT 250");
        List<LabOffering> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            statement.setLong(1, patientId);
            for (int i=0;i<parameters.size();i++) statement.setString(i+2,parameters.get(i));
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(new LabOffering(rows.getLong("test_id"), rows.getString("test_name"),
                        rows.getString("category"), rows.getString("lab_name"), rows.getString("city"),
                        rows.getBigDecimal("price"), rows.getString("preparation"), rows.getBoolean("available"),
                        rows.getBoolean("has_past_result")));
            }
        }
        return result;
    }

    public List<String> distinctValues(String field) throws SQLException {
        String sql = switch (field) {
            case "test_name" -> "SELECT DISTINCT test_name FROM lab_test ORDER BY test_name";
            case "category" -> "SELECT DISTINCT category FROM lab_test ORDER BY category";
            case "lab_name" -> "SELECT DISTINCT lab_name FROM laboratory WHERE active=TRUE ORDER BY lab_name";
            case "city" -> "SELECT DISTINCT loc.city FROM location loc JOIN laboratory l ON l.location_id=loc.location_id WHERE l.active=TRUE ORDER BY loc.city";
            default -> throw new IllegalArgumentException("Unsupported test-search filter.");
        };
        List<String> values = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) { while (rows.next()) values.add(rows.getString(1)); }
        return values;
    }

    public long bookTest(long patientId, long testId, LocalDate date, LocalTime time) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement check = connection.prepareStatement(
                        "SELECT available FROM lab_test WHERE test_id=? FOR UPDATE")) {
                    check.setLong(1, testId);
                    try (ResultSet row = check.executeQuery()) {
                        if (!row.next()) throw new SQLException("The selected lab test is no longer available.");
                        if (!row.getBoolean(1)) throw new SQLException("This test is currently unavailable for booking.");
                    }
                }
                long recordId;
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO lab_test_record(patient_id,test_id,appointment_date,appointment_time,record_status) "
                                + "VALUES (?,?,?,?,'BOOKED')", Statement.RETURN_GENERATED_KEYS)) {
                    insert.setLong(1, patientId); insert.setLong(2, testId);
                    insert.setDate(3, Date.valueOf(date)); insert.setTime(4, Time.valueOf(time));
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Lab booking ID was not returned.");
                        recordId = keys.getLong(1);
                    }
                }
                connection.commit();
                return recordId;
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    public List<LabRecord> patientLabRecords(long patientId) throws SQLException {
        String sql = labRecordQuery() + " WHERE r.patient_id=? ORDER BY r.appointment_date DESC,r.appointment_time DESC";
        return labRecords(sql, patientId);
    }

    public List<LabRecord> uploadQueue(long technicianId) throws SQLException {
        String sql = "SELECT r.record_id,r.patient_id,u.full_name AS patient_name,t.test_id,t.test_name,l.lab_name, "
                + "r.appointment_date,r.appointment_time,r.record_status, "
                + "EXISTS(SELECT 1 FROM lab_test_result z WHERE z.record_id=r.record_id) AS result_uploaded, "
                + "t.price,COALESCE((SELECT payment_status FROM payment p WHERE p.lab_record_id=r.record_id AND p.payment_status='SUCCESS' LIMIT 1),'UNPAID') AS payment_status "
                + "FROM lab_test_record r JOIN user_account u ON u.user_id=r.patient_id JOIN lab_test t ON t.test_id=r.test_id "
                + "JOIN laboratory l ON l.lab_id=t.lab_id JOIN lab_technician_profile tech ON tech.lab_id=l.lab_id "
                + "WHERE tech.user_id=? AND r.record_status='BOOKED' AND NOT EXISTS(SELECT 1 FROM lab_test_result z WHERE z.record_id=r.record_id) "
                + "ORDER BY r.appointment_date,r.appointment_time";
        return labRecords(sql, technicianId);
    }

    public void uploadResult(long technicianId, long recordId, LocalDate reportDate,
                             String fileName, String mimeType, byte[] content) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                LocalDate testDate;
                try (PreparedStatement check = connection.prepareStatement(
                        "SELECT r.appointment_date,r.record_status,tech.lab_id,t.lab_id AS test_lab "
                                + "FROM lab_test_record r JOIN lab_test t ON t.test_id=r.test_id "
                                + "JOIN lab_technician_profile tech ON tech.user_id=? "
                                + "WHERE r.record_id=? FOR UPDATE")) {
                    check.setLong(1, technicianId); check.setLong(2, recordId);
                    try (ResultSet row = check.executeQuery()) {
                        if (!row.next()) throw new SQLException("Patient test record was not found.");
                        if (row.getLong("lab_id") != row.getLong("test_lab")) throw new SQLException("You can upload only for your assigned laboratory.");
                        if (!"BOOKED".equals(row.getString("record_status"))) throw new SQLException("This test record is not awaiting a result.");
                        testDate = row.getDate("appointment_date").toLocalDate();
                    }
                }
                if (reportDate.isBefore(testDate) || reportDate.isAfter(LocalDate.now()))
                    throw new SQLException("Report date must be on or after the test date and cannot be in the future.");
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO lab_test_result(record_id,report_date,file_name,mime_type,file_content,uploaded_by) VALUES (?,?,?,?,?,?)")) {
                    insert.setLong(1, recordId); insert.setDate(2, Date.valueOf(reportDate));
                    insert.setString(3, fileName); insert.setString(4, mimeType);
                    insert.setBinaryStream(5, new ByteArrayInputStream(content), content.length);
                    insert.setLong(6, technicianId); insert.executeUpdate();
                }
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE lab_test_record SET record_status='COMPLETED' WHERE record_id=?")) {
                    update.setLong(1, recordId); update.executeUpdate();
                }
                connection.commit();
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    public List<LabResult> patientResults(long patientId) throws SQLException {
        String sql = resultQuery() + " WHERE r.patient_id=? ORDER BY x.report_date DESC";
        return results(sql, patientId, 0);
    }

    public List<LabResult> doctorResults(long doctorId, long patientId) throws SQLException {
        String sql = resultQuery() + " WHERE r.patient_id=? AND EXISTS (SELECT 1 FROM doctor_appointment a "
                + "JOIN doctor_schedule s ON s.schedule_id=a.schedule_id WHERE a.patient_id=r.patient_id AND s.doctor_id=?) "
                + "ORDER BY x.report_date DESC";
        return results(sql, patientId, doctorId);
    }

    public boolean doctorHasPatientAccess(long doctorId, long patientId) throws SQLException {
        String sql = "SELECT 1 FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id=a.schedule_id "
                + "WHERE s.doctor_id=? AND a.patient_id=? LIMIT 1";
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1,doctorId); statement.setLong(2,patientId);
            try (ResultSet rows = statement.executeQuery()) { return rows.next(); }
        }
    }

    public List<String[]> doctorPatients(long doctorId) throws SQLException {
        String sql = "SELECT DISTINCT p.user_id,p.full_name FROM doctor_appointment a "
                + "JOIN doctor_schedule s ON s.schedule_id=a.schedule_id JOIN user_account p ON p.user_id=a.patient_id "
                + "WHERE s.doctor_id=? ORDER BY p.full_name";
        List<String[]> patients = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1,doctorId);
            try (ResultSet rows = statement.executeQuery()) { while (rows.next()) patients.add(new String[]{rows.getString(1),rows.getString(2)}); }
        }
        return patients;
    }

    public ResultFile openPatientResult(long patientId, long resultId) throws SQLException {
        return openResult("r.patient_id=?", patientId, resultId, 0);
    }

    public ResultFile openDoctorResult(long doctorId, long patientId, long resultId) throws SQLException {
        String condition = "r.patient_id=? AND EXISTS (SELECT 1 FROM doctor_appointment a JOIN doctor_schedule s "
                + "ON s.schedule_id=a.schedule_id WHERE a.patient_id=r.patient_id AND s.doctor_id=?)";
        return openResult(condition, patientId, resultId, doctorId);
    }

    public long patientIdForRecord(long recordId) throws SQLException {
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(
                "SELECT patient_id FROM lab_test_record WHERE record_id=?")) {
            statement.setLong(1, recordId);
            try (ResultSet rows = statement.executeQuery()) { if (rows.next()) return rows.getLong(1); }
        }
        return 0;
    }

    private ResultFile openResult(String accessCondition, long patientId, long resultId, long doctorId) throws SQLException {
        String sql = "SELECT x.result_id,x.record_id,r.patient_id,p.full_name AS patient_name,t.test_name,l.lab_name, "
                + "x.report_date,x.file_name,x.mime_type,x.file_content FROM lab_test_result x "
                + "JOIN lab_test_record r ON r.record_id=x.record_id JOIN user_account p ON p.user_id=r.patient_id "
                + "JOIN lab_test t ON t.test_id=r.test_id JOIN laboratory l ON l.lab_id=t.lab_id WHERE "
                + accessCondition + " AND x.result_id=?";
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, patientId);
            int index = 2;
            if (doctorId > 0) statement.setLong(index++, doctorId);
            statement.setLong(index, resultId);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) throw new SQLException("This report is unavailable or you are not allowed to view it.");
                LabResult result = readResult(row);
                return new ResultFile(result, row.getBytes("file_content"));
            }
        }
    }

    private List<LabResult> results(String sql, long patientId, long doctorId) throws SQLException {
        List<LabResult> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, patientId);
            if (doctorId > 0) statement.setLong(2, doctorId);
            try (ResultSet rows = statement.executeQuery()) { while (rows.next()) result.add(readResult(rows)); }
        }
        return result;
    }

    private List<LabRecord> labRecords(String sql, long id) throws SQLException {
        List<LabRecord> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(new LabRecord(rows.getLong("record_id"), rows.getLong("patient_id"),
                        rows.getString("patient_name"), rows.getLong("test_id"), rows.getString("test_name"),
                        rows.getString("lab_name"), rows.getDate("appointment_date").toLocalDate(),
                        rows.getTime("appointment_time").toLocalTime(), rows.getString("record_status"),
                        rows.getBoolean("result_uploaded"), rows.getBigDecimal("price"), rows.getString("payment_status")));
            }
        }
        return result;
    }

    private String labRecordQuery() {
        return "SELECT r.record_id,r.patient_id,u.full_name AS patient_name,t.test_id,t.test_name,l.lab_name, "
                + "r.appointment_date,r.appointment_time,r.record_status, "
                + "EXISTS(SELECT 1 FROM lab_test_result x WHERE x.record_id=r.record_id) AS result_uploaded, "
                + "t.price,COALESCE((SELECT payment_status FROM payment p WHERE p.lab_record_id=r.record_id AND p.payment_status='SUCCESS' LIMIT 1),'UNPAID') AS payment_status "
                + "FROM lab_test_record r JOIN user_account u ON u.user_id=r.patient_id "
                + "JOIN lab_test t ON t.test_id=r.test_id JOIN laboratory l ON l.lab_id=t.lab_id";
    }

    private String resultQuery() {
        return "SELECT x.result_id,x.record_id,r.patient_id,p.full_name AS patient_name,t.test_name,l.lab_name, "
                + "x.report_date,x.file_name,x.mime_type FROM lab_test_result x "
                + "JOIN lab_test_record r ON r.record_id=x.record_id JOIN user_account p ON p.user_id=r.patient_id "
                + "JOIN lab_test t ON t.test_id=r.test_id JOIN laboratory l ON l.lab_id=t.lab_id";
    }

    private LabResult readResult(ResultSet rows) throws SQLException {
        return new LabResult(rows.getLong("result_id"), rows.getLong("record_id"), rows.getLong("patient_id"),
                rows.getString("patient_name"), rows.getString("test_name"), rows.getString("lab_name"),
                rows.getDate("report_date").toLocalDate(), rows.getString("file_name"), rows.getString("mime_type"));
    }
}
