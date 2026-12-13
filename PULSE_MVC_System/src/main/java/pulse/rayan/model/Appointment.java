package pulse.rayan.model;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;

/**
 * Domain class Appointment (table doctor_appointment, one booked doctor_schedule slot).
 * Status lifecycle: CONFIRMED -> COMPLETED (doctor saves the consultation) or CANCELLED (patient/doctor before start).
 * Use cases: Make Appointment, My Appointments (Rayan).
 */
public class Appointment {

    private long id;
    private String patientName;
    private String doctorName;
    private String specialty;
    private LocalDate date;
    private LocalTime start;
    private LocalTime end;
    private String type;      // ONLINE / PHYSICAL
    private String reason;
    private String status;
    private BigDecimal fee;
    private boolean paid;

    public Appointment(long id) { this.id = id; }

    public long getId() { return id; }
    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }
    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getStart() { return start; }
    public void setStart(LocalTime start) { this.start = start; }
    public LocalTime getEnd() { return end; }
    public void setEnd(LocalTime end) { this.end = end; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getFee() { return fee; }
    public void setFee(BigDecimal fee) { this.fee = fee; }
    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as Appointment.method(...)
    // Rayan - SQL for Make Appointment and My Appointments.
    // Tables: doctor_appointment, doctor_schedule, user_account, doctor_profile, specialty, payment, patient_profile.
    // ======================================================================================

    private static final String SELECT =
            "SELECT a.appointment_id, pu.full_name AS patient_name, du.full_name AS doctor_name, s.slot_date, s.start_time, "
            + "s.end_time, a.appointment_type, a.reason, a.appointment_status, d.consultation_fee, sp.specialty_name, "
            + "EXISTS (SELECT 1 FROM payment p WHERE p.appointment_id = a.appointment_id AND p.payment_status = 'SUCCESS') AS paid "
            + "FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
            + "JOIN user_account pu ON pu.user_id = a.patient_id JOIN user_account du ON du.user_id = s.doctor_id "
            + "JOIN doctor_profile d ON d.user_id = s.doctor_id LEFT JOIN specialty sp ON sp.specialty_id = d.specialty_id ";

    /** Step 6: the doctor's free slots that are still in the future. */
    public static List<ScheduleSlot> findFreeSlots(long doctorId) throws SQLException {
        String sql = "SELECT schedule_id, doctor_id, slot_date, start_time, end_time, slot_status FROM doctor_schedule "
                + "WHERE doctor_id = ? AND slot_status = 'AVAILABLE' "
                + "AND (slot_date > CURDATE() OR (slot_date = CURDATE() AND start_time > CURTIME())) "
                + "ORDER BY slot_date, start_time LIMIT 200";
        List<ScheduleSlot> slots = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, doctorId);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    slots.add(new ScheduleSlot(rows.getLong(1), rows.getLong(2), rows.getDate(3).toLocalDate(),
                            rows.getTime(4).toLocalTime(), rows.getTime(5).toLocalTime(), rows.getString(6)));
                }
            }
        }
        return slots;
    }

    /** Alternate 2: other doctors (same specialty when given) that still have free slots. */
    public static List<String> findOtherDoctorsWithFreeSlots(long exceptDoctorId, long specialtyId) throws SQLException {
        String sql = "SELECT DISTINCT CONCAT('Dr. ', u.full_name) FROM doctor_schedule s JOIN user_account u ON u.user_id = s.doctor_id "
                + "JOIN doctor_profile d ON d.user_id = s.doctor_id WHERE s.slot_status = 'AVAILABLE' AND u.account_status = 'ACTIVE' "
                + "AND (s.slot_date > CURDATE() OR (s.slot_date = CURDATE() AND s.start_time > CURTIME())) "
                + "AND s.doctor_id <> ? AND (? = 0 OR d.specialty_id = ?) ORDER BY 1 LIMIT 5";
        List<String> names = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, exceptDoctorId);
            query.setLong(2, specialtyId);
            query.setLong(3, specialtyId);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) names.add(rows.getString(1));
            }
        }
        return names;
    }

    /**
     * Step 9 "save the appointment", ONE transaction:
     *   1. SELECT the slot ... FOR UPDATE (locks it, so two patients cannot take it at the same moment)
     *   2. if it is no longer AVAILABLE -> return 0 (alternate 1: "This time slot is no longer available")
     *   3. INSERT doctor_appointment (status CONFIRMED)
     *   4. UPDATE doctor_schedule SET slot_status = 'BOOKED'
     * The UNIQUE key on active_schedule_id is a second guard against double booking.
     */
    public static long book(long patientId, long slotId, String type, String reason) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement lock = connection.prepareStatement(
                        "SELECT slot_status FROM doctor_schedule WHERE schedule_id = ? "
                                + "AND (slot_date > CURDATE() OR (slot_date = CURDATE() AND start_time > CURTIME())) FOR UPDATE")) {
                    lock.setLong(1, slotId);
                    try (ResultSet rows = lock.executeQuery()) {
                        if (!rows.next() || !"AVAILABLE".equals(rows.getString(1))) {
                            connection.rollback();
                            return 0;
                        }
                    }
                }
                try (PreparedStatement ensure = connection.prepareStatement("INSERT IGNORE INTO patient_profile (user_id) VALUES (?)")) {
                    ensure.setLong(1, patientId);
                    ensure.executeUpdate();
                }
                long appointmentId;
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO doctor_appointment (patient_id, schedule_id, appointment_type, reason, appointment_status) "
                                + "VALUES (?, ?, ?, ?, 'CONFIRMED')", Statement.RETURN_GENERATED_KEYS)) {
                    insert.setLong(1, patientId);
                    insert.setLong(2, slotId);
                    insert.setString(3, type);
                    insert.setString(4, reason);
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        keys.next();
                        appointmentId = keys.getLong(1);
                    }
                }
                try (PreparedStatement mark = connection.prepareStatement(
                        "UPDATE doctor_schedule SET slot_status = 'BOOKED' WHERE schedule_id = ?")) {
                    mark.setLong(1, slotId);
                    mark.executeUpdate();
                }
                connection.commit();
                return appointmentId;
            } catch (SQLException exception) {
                connection.rollback();
                if (exception.getErrorCode() == 1062) return 0;
                throw exception;
            }
        }
    }

    /** A patient's appointments, newest first. */
    public static List<Appointment> findByPatient(long patientId) throws SQLException {
        return list(SELECT + "WHERE a.patient_id = ? ORDER BY s.slot_date DESC, s.start_time DESC", patientId);
    }

    /** A doctor's appointments, newest first. */
    public static List<Appointment> findByDoctor(long doctorId) throws SQLException {
        return list(SELECT + "WHERE s.doctor_id = ? ORDER BY s.slot_date DESC, s.start_time DESC", doctorId);
    }

    /** Owner ids of an appointment: [patientId, doctorId], or null when it does not exist. */
    public static long[] findOwners(long appointmentId) throws SQLException {
        String sql = "SELECT a.patient_id, s.doctor_id FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
                + "WHERE a.appointment_id = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, appointmentId);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? new long[] { rows.getLong(1), rows.getLong(2) } : null;
            }
        }
    }

    /**
     * Cancel, ONE transaction: appointment -> CANCELLED, its slot -> AVAILABLE again,
     * a successful DEMO payment -> REFUNDED. Only a CONFIRMED appointment whose time has not started is changed.
     * Returns rows changed (0 = not allowed any more).
     */
    public static int cancel(long appointmentId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                int changed;
                try (PreparedStatement cancel = connection.prepareStatement(
                        "UPDATE doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
                                + "SET a.appointment_status = 'CANCELLED', s.slot_status = 'AVAILABLE' "
                                + "WHERE a.appointment_id = ? AND a.appointment_status = 'CONFIRMED' "
                                + "AND (s.slot_date > CURDATE() OR (s.slot_date = CURDATE() AND s.start_time > CURTIME()))")) {
                    cancel.setLong(1, appointmentId);
                    changed = cancel.executeUpdate();
                }
                if (changed > 0) {
                    try (PreparedStatement refund = connection.prepareStatement(
                            "UPDATE payment SET payment_status = 'REFUNDED' WHERE appointment_id = ? AND payment_status = 'SUCCESS'")) {
                        refund.setLong(1, appointmentId);
                        refund.executeUpdate();
                    }
                }
                connection.commit();
                return changed;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private static List<Appointment> list(String sql, long id) throws SQLException {
        List<Appointment> appointments = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, id);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    Appointment a = new Appointment(rows.getLong("appointment_id"));
                    a.setPatientName(rows.getString("patient_name"));
                    a.setDoctorName(rows.getString("doctor_name"));
                    a.setSpecialty(rows.getString("specialty_name") == null ? "-" : rows.getString("specialty_name"));
                    a.setDate(rows.getDate("slot_date").toLocalDate());
                    a.setStart(rows.getTime("start_time").toLocalTime());
                    a.setEnd(rows.getTime("end_time").toLocalTime());
                    a.setType(rows.getString("appointment_type"));
                    a.setReason(rows.getString("reason"));
                    a.setStatus(rows.getString("appointment_status"));
                    a.setFee(rows.getBigDecimal("consultation_fee"));
                    a.setPaid(rows.getBoolean("paid"));
                    appointments.add(a);
                }
            }
        }
        return appointments;
    }
}
