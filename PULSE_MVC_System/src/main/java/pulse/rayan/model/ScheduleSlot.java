package pulse.rayan.model;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;

/** Domain class Doctor Schedule slot (table doctor_schedule). Use cases: Define/Update Schedule, Make Appointment (Rayan). */
public class ScheduleSlot {

    private long id;
    private long doctorId;
    private LocalDate date;
    private LocalTime start;
    private LocalTime end;
    private String status;   // AVAILABLE / UNAVAILABLE / BOOKED

    public ScheduleSlot(long id, long doctorId, LocalDate date, LocalTime start, LocalTime end, String status) {
        this.id = id;
        this.doctorId = doctorId;
        this.date = date;
        this.start = start;
        this.end = end;
        this.status = status;
    }

    public long getId() { return id; }
    public long getDoctorId() { return doctorId; }
    public LocalDate getDate() { return date; }
    public LocalTime getStart() { return start; }
    public LocalTime getEnd() { return end; }
    public String getStatus() { return status; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as ScheduleSlot.method(...)
    // Rayan - SQL for Define/Update Schedule. Table: doctor_schedule (one row = one bookable slot).
    // ======================================================================================

    /** The doctor's slots from 7 days ago onwards, in date/time order. */
    public static List<ScheduleSlot> findByDoctor(long doctorId) throws SQLException {
        String sql = "SELECT schedule_id, doctor_id, slot_date, start_time, end_time, slot_status FROM doctor_schedule "
                + "WHERE doctor_id = ? AND slot_date >= CURDATE() - INTERVAL 7 DAY ORDER BY slot_date, start_time";
        List<ScheduleSlot> slots = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, doctorId);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) slots.add(read(rows));
            }
        }
        return slots;
    }

    /** One slot or null. */
    public static ScheduleSlot findById(long slotId) throws SQLException {
        String sql = "SELECT schedule_id, doctor_id, slot_date, start_time, end_time, slot_status FROM doctor_schedule WHERE schedule_id = ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, slotId);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next() ? read(rows) : null;
            }
        }
    }

    /** Alternate scenario 2 (conflict): does any other slot of this doctor overlap start..end on that date? */
    public static boolean hasOverlap(long doctorId, LocalDate date, LocalTime start, LocalTime end, long ignoreSlotId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM doctor_schedule WHERE doctor_id = ? AND slot_date = ? "
                + "AND start_time < ? AND end_time > ? AND schedule_id <> ?";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, doctorId);
            query.setDate(2, Date.valueOf(date));
            query.setTime(3, Time.valueOf(end));
            query.setTime(4, Time.valueOf(start));
            query.setLong(5, ignoreSlotId);
            try (ResultSet rows = query.executeQuery()) {
                rows.next();
                return rows.getLong(1) > 0;
            }
        }
    }

    /** Saves all slots of one availability window in ONE transaction (all or nothing). */
    public static void insertSlots(long doctorId, LocalDate date, List<LocalTime[]> slots, String status) throws SQLException {
        String sql = "INSERT INTO doctor_schedule (doctor_id, slot_date, start_time, end_time, slot_status) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                for (LocalTime[] slot : slots) {
                    insert.setLong(1, doctorId);
                    insert.setDate(2, Date.valueOf(date));
                    insert.setTime(3, Time.valueOf(slot[0]));
                    insert.setTime(4, Time.valueOf(slot[1]));
                    insert.setString(5, status);
                    insert.addBatch();
                }
                insert.executeBatch();
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    /** UPDATE one slot that is not booked (the WHERE clause also protects booked slots). Returns rows changed. */
    public static int updateSlot(long slotId, LocalDate date, LocalTime start, LocalTime end, String status) throws SQLException {
        String sql = "UPDATE doctor_schedule SET slot_date = ?, start_time = ?, end_time = ?, slot_status = ? "
                + "WHERE schedule_id = ? AND slot_status <> 'BOOKED'";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement update = connection.prepareStatement(sql)) {
            update.setDate(1, Date.valueOf(date));
            update.setTime(2, Time.valueOf(start));
            update.setTime(3, Time.valueOf(end));
            update.setString(4, status);
            update.setLong(5, slotId);
            return update.executeUpdate();
        }
    }

    /** DELETE a slot that is not booked and was never used by any appointment. Returns rows deleted. */
    public static int deleteSlot(long slotId) throws SQLException {
        String sql = "DELETE FROM doctor_schedule WHERE schedule_id = ? AND slot_status <> 'BOOKED' "
                + "AND NOT EXISTS (SELECT 1 FROM doctor_appointment a WHERE a.schedule_id = ?)";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement delete = connection.prepareStatement(sql)) {
            delete.setLong(1, slotId);
            delete.setLong(2, slotId);
            return delete.executeUpdate();
        }
    }

    private static ScheduleSlot read(ResultSet rows) throws SQLException {
        return new ScheduleSlot(rows.getLong("schedule_id"), rows.getLong("doctor_id"), rows.getDate("slot_date").toLocalDate(),
                rows.getTime("start_time").toLocalTime(), rows.getTime("end_time").toLocalTime(), rows.getString("slot_status"));
    }
}
