package pulse.model.repository;

import pulse.model.DatabaseConnection;
import pulse.model.entity.Domain.Appointment;
import pulse.model.entity.Domain.AppointmentType;
import pulse.model.entity.Domain.BillableItem;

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

/** SQL transactions for doctor appointments and the patient's booking list. */
public final class BookingRepository {
    public long bookDoctor(long patientId, long scheduleId, AppointmentType type, String reason) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                long doctorId;
                LocalDate date;
                LocalTime start;
                String status;
                String sql = "SELECT s.doctor_id,s.slot_date,s.start_time,s.slot_status,u.account_status,d.profile_active "
                        + "FROM doctor_schedule s JOIN user_account u ON u.user_id=s.doctor_id "
                        + "JOIN doctor_profile d ON d.user_id=s.doctor_id WHERE s.schedule_id=? FOR UPDATE";
                try (PreparedStatement check = connection.prepareStatement(sql)) {
                    check.setLong(1, scheduleId);
                    try (ResultSet row = check.executeQuery()) {
                        if (!row.next()) throw new SQLException("The selected schedule slot no longer exists.");
                        doctorId = row.getLong("doctor_id"); date = row.getDate("slot_date").toLocalDate();
                        start = row.getTime("start_time").toLocalTime(); status = row.getString("slot_status");
                        if (!"ACTIVE".equals(row.getString("account_status")) || !row.getBoolean("profile_active"))
                            throw new SQLException("This doctor is not currently accepting appointments.");
                    }
                }
                if (!"AVAILABLE".equals(status)) throw new SQLException("This time slot has already been taken. Choose another slot.");
                if (date.isBefore(LocalDate.now()) || (date.equals(LocalDate.now()) && !start.isAfter(LocalTime.now())))
                    throw new SQLException("The selected appointment time has passed.");
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE doctor_schedule SET slot_status='BOOKED' WHERE schedule_id=? AND slot_status='AVAILABLE'")) {
                    update.setLong(1, scheduleId);
                    if (update.executeUpdate() != 1) throw new SQLException("This time slot has just been booked. Select another slot.");
                }
                long appointmentId;
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO doctor_appointment(patient_id,schedule_id,appointment_type,reason,appointment_status) "
                                + "VALUES (?,?,?,?, 'CONFIRMED')", Statement.RETURN_GENERATED_KEYS)) {
                    insert.setLong(1, patientId); insert.setLong(2, scheduleId); insert.setString(3, type.name());
                    insert.setString(4, reason); insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Appointment ID was not returned.");
                        appointmentId = keys.getLong(1);
                    }
                }
                connection.commit();
                return appointmentId;
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    public List<Appointment> patientAppointments(long patientId) throws SQLException {
        String sql = appointmentQuery() + " WHERE a.patient_id=? ORDER BY s.slot_date DESC,s.start_time DESC";
        return appointments(sql, patientId);
    }

    public List<Appointment> doctorAppointments(long doctorId, boolean upcomingOnly) throws SQLException {
        String sql = appointmentQuery() + " WHERE s.doctor_id=? "
                + (upcomingOnly ? "AND a.appointment_status='CONFIRMED' AND s.slot_date>=CURRENT_DATE " : "")
                + "ORDER BY s.slot_date,s.start_time";
        return appointments(sql, doctorId);
    }

    public void cancelAppointment(long patientId, long appointmentId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                long scheduleId;
                LocalDate date;
                String status;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT a.schedule_id,a.appointment_status,s.slot_date, "
                                + "EXISTS(SELECT 1 FROM payment p WHERE p.appointment_id=a.appointment_id AND p.payment_status='SUCCESS') AS paid "
                                + "FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id=a.schedule_id "
                                + "WHERE a.appointment_id=? AND a.patient_id=? FOR UPDATE")) {
                    statement.setLong(1, appointmentId); statement.setLong(2, patientId);
                    try (ResultSet row = statement.executeQuery()) {
                        if (!row.next()) throw new SQLException("Select one of your appointments.");
                        scheduleId = row.getLong("schedule_id"); date = row.getDate("slot_date").toLocalDate();
                        status = row.getString("appointment_status");
                        if (row.getBoolean("paid")) throw new SQLException("Paid appointments cannot be cancelled here; contact the clinic for a refund.");
                    }
                }
                if (!"CONFIRMED".equals(status)) throw new SQLException("Only confirmed appointments can be cancelled.");
                if (date.isBefore(LocalDate.now())) throw new SQLException("Past appointments cannot be cancelled.");
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE doctor_appointment SET appointment_status='CANCELLED' WHERE appointment_id=?")) {
                    update.setLong(1, appointmentId); update.executeUpdate();
                }
                try (PreparedStatement updateSlot = connection.prepareStatement(
                        "UPDATE doctor_schedule SET slot_status='AVAILABLE' WHERE schedule_id=? AND slot_status='BOOKED'")) {
                    updateSlot.setLong(1, scheduleId); updateSlot.executeUpdate();
                }
                connection.commit();
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    public List<BillableItem> billableItems(long patientId) throws SQLException {
        String sql = "SELECT 'DOCTOR' AS target_type,a.appointment_id AS target_id, "
                + "CONCAT('Doctor visit · ',u.full_name) AS description,s.slot_date AS target_date, "
                + "d.consultation_fee AS amount,a.appointment_status AS status "
                + "FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id=a.schedule_id "
                + "JOIN user_account u ON u.user_id=s.doctor_id JOIN doctor_profile d ON d.user_id=s.doctor_id "
                + "WHERE a.patient_id=? AND a.appointment_status='CONFIRMED' "
                + "AND d.consultation_fee>0 AND NOT EXISTS(SELECT 1 FROM payment p WHERE p.appointment_id=a.appointment_id AND p.payment_status='SUCCESS') "
                + "UNION ALL SELECT 'LAB',r.record_id,CONCAT(t.test_name,' · ',l.lab_name),r.appointment_date,t.price,r.record_status "
                + "FROM lab_test_record r JOIN lab_test t ON t.test_id=r.test_id JOIN laboratory l ON l.lab_id=t.lab_id "
                + "WHERE r.patient_id=? AND r.record_status='BOOKED' "
                + "AND t.price>0 AND NOT EXISTS(SELECT 1 FROM payment p WHERE p.lab_record_id=r.record_id AND p.payment_status='SUCCESS') "
                + "ORDER BY target_date";
        List<BillableItem> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, patientId); statement.setLong(2, patientId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(new BillableItem(rows.getString("target_type"), rows.getLong("target_id"),
                        rows.getString("description"), rows.getDate("target_date").toLocalDate(),
                        rows.getBigDecimal("amount"), rows.getString("status")));
            }
        }
        return result;
    }

    public BigDecimal appointmentPrice(long appointmentId) throws SQLException {
        String sql = "SELECT d.consultation_fee FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id=a.schedule_id "
                + "JOIN doctor_profile d ON d.user_id=s.doctor_id WHERE a.appointment_id=?";
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, appointmentId);
            try (ResultSet rows = statement.executeQuery()) { return rows.next() ? rows.getBigDecimal(1) : null; }
        }
    }

    private List<Appointment> appointments(String sql, long userId) throws SQLException {
        List<Appointment> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(new Appointment(rows.getLong("appointment_id"), rows.getLong("patient_id"),
                        rows.getString("patient_name"), rows.getLong("doctor_id"), rows.getString("doctor_name"),
                        rows.getDate("slot_date").toLocalDate(), rows.getTime("start_time").toLocalTime(),
                        rows.getTime("end_time").toLocalTime(), rows.getString("appointment_type"),
                        rows.getString("appointment_status"), rows.getBigDecimal("consultation_fee"), rows.getString("payment_status")));
            }
        }
        return result;
    }

    private String appointmentQuery() {
        return "SELECT a.appointment_id,a.patient_id,p.full_name AS patient_name,s.doctor_id,d.full_name AS doctor_name, "
                + "s.slot_date,s.start_time,s.end_time,a.appointment_type,a.appointment_status,dp.consultation_fee, "
                + "COALESCE((SELECT payment_status FROM payment py WHERE py.appointment_id=a.appointment_id "
                + "AND py.payment_status='SUCCESS' LIMIT 1),'UNPAID') AS payment_status "
                + "FROM doctor_appointment a JOIN patient_profile pp ON pp.user_id=a.patient_id "
                + "JOIN user_account p ON p.user_id=pp.user_id JOIN doctor_schedule s ON s.schedule_id=a.schedule_id "
                + "JOIN doctor_profile dp ON dp.user_id=s.doctor_id JOIN user_account d ON d.user_id=s.doctor_id";
    }
}
