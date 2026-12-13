package pulse.model.repository;

import pulse.model.DatabaseConnection;
import pulse.model.entity.Domain.Doctor;
import pulse.model.entity.Domain.ScheduleSlot;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** SQL queries for doctor search and schedule management. */
public final class DoctorRepository {
    public List<Doctor> search(String name, String specialty, String city, String symptoms,
                               BigDecimal minFee, BigDecimal maxFee, boolean availableOnly) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT u.user_id,u.full_name,u.email,d.specialization,d.qualifications, "
                + "d.experience_years,l.city,d.consultation_fee, EXISTS(SELECT 1 FROM doctor_schedule s "
                + "WHERE s.doctor_id=d.user_id AND s.slot_date>=CURRENT_DATE AND s.slot_status='AVAILABLE') AS has_slot "
                + "FROM doctor_profile d JOIN user_account u ON u.user_id=d.user_id "
                + "LEFT JOIN location l ON l.location_id=d.location_id "
                + "WHERE u.role='DOCTOR' AND u.account_status='ACTIVE' AND d.profile_active=TRUE "
                + "AND d.specialization<>'' AND d.qualifications<>''");
        List<Object> parameters = new ArrayList<>();
        addLike(sql, parameters, "u.full_name", name);
        addLike(sql, parameters, "d.specialization", specialty);
        addLike(sql, parameters, "l.city", city);
        if (symptoms != null && !symptoms.isBlank()) {
            sql.append(" AND EXISTS (SELECT 1 FROM disease x WHERE x.related_specialty=d.specialization AND x.symptoms LIKE ?)");
            parameters.add("%" + symptoms + "%");
        }
        if (minFee != null) { sql.append(" AND d.consultation_fee>=?"); parameters.add(minFee); }
        if (maxFee != null) { sql.append(" AND d.consultation_fee<=?"); parameters.add(maxFee); }
        if (availableOnly) sql.append(" AND EXISTS (SELECT 1 FROM doctor_schedule s2 WHERE s2.doctor_id=d.user_id AND s2.slot_date>=CURRENT_DATE AND s2.slot_status='AVAILABLE')");
        sql.append(" ORDER BY has_slot DESC,u.full_name LIMIT 250");

        List<Doctor> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bind(statement, parameters);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    int yearsValue = rows.getInt("experience_years");
                    Integer years = rows.wasNull() ? null : yearsValue;
                    result.add(new Doctor(rows.getLong("user_id"), rows.getString("full_name"), rows.getString("email"),
                            rows.getString("specialization"), rows.getString("qualifications"), years,
                            rows.getString("city"), rows.getBigDecimal("consultation_fee"), rows.getBoolean("has_slot")));
                }
            }
        }
        return result;
    }

    public Doctor findDoctor(long userId) throws SQLException {
        List<Doctor> found = search("", "", "", "", null, null, false);
        for (Doctor doctor : found) if (doctor.userId() == userId) return doctor;
        return null;
    }

    public List<String> specialties() throws SQLException {
        return strings("SELECT DISTINCT specialization FROM doctor_profile d JOIN user_account u ON u.user_id=d.user_id "
                + "WHERE u.account_status='ACTIVE' AND d.profile_active=TRUE AND specialization<>'' ORDER BY specialization");
    }

    public List<String> cities() throws SQLException {
        return strings("SELECT DISTINCT l.city FROM doctor_profile d JOIN user_account u ON u.user_id=d.user_id "
                + "JOIN location l ON l.location_id=d.location_id WHERE u.account_status='ACTIVE' ORDER BY l.city");
    }

    public List<ScheduleSlot> availableSlots(long doctorId) throws SQLException {
        String sql = "SELECT s.schedule_id,s.doctor_id,u.full_name,s.slot_date,s.start_time,s.end_time,s.slot_status "
                + "FROM doctor_schedule s JOIN user_account u ON u.user_id=s.doctor_id "
                + "WHERE s.doctor_id=? AND s.slot_status='AVAILABLE' AND s.slot_date>=CURRENT_DATE "
                + "AND u.account_status='ACTIVE' ORDER BY s.slot_date,s.start_time";
        List<ScheduleSlot> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, doctorId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(readSlot(rows));
            }
        }
        return result;
    }

    public List<ScheduleSlot> schedules(long doctorId, boolean includePast) throws SQLException {
        String sql = "SELECT s.schedule_id,s.doctor_id,u.full_name,s.slot_date,s.start_time,s.end_time,s.slot_status "
                + "FROM doctor_schedule s JOIN user_account u ON u.user_id=s.doctor_id WHERE s.doctor_id=? "
                + (includePast ? "" : "AND s.slot_date>=CURRENT_DATE ")
                + "ORDER BY s.slot_date,s.start_time";
        List<ScheduleSlot> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, doctorId);
            try (ResultSet rows = statement.executeQuery()) { while (rows.next()) result.add(readSlot(rows)); }
        }
        return result;
    }

    public long addSchedule(long doctorId, LocalDate date, LocalTime start, LocalTime end) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                ensureNoOverlap(connection, doctorId, date, start, end, null);
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO doctor_schedule(doctor_id,slot_date,start_time,end_time,slot_status) VALUES (?,?,?,?,'AVAILABLE')",
                        Statement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1, doctorId); statement.setDate(2, Date.valueOf(date));
                    statement.setTime(3, Time.valueOf(start)); statement.setTime(4, Time.valueOf(end));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) { if (keys.next()) { connection.commit(); return keys.getLong(1); } }
                }
                throw new SQLException("Schedule slot could not be saved.");
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    /** Creates one separately bookable schedule row for each appointment interval in a window. */
    public int addScheduleWindow(long doctorId, LocalDate date, LocalTime start, LocalTime end,
                                 int slotMinutes) throws SQLException {
        int count = validateSlotCount(start, end, slotMinutes);
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                LocalTime slotStart = start;
                for (int i = 0; i < count; i++) {
                    LocalTime slotEnd = slotStart.plusMinutes(slotMinutes);
                    ensureNoOverlap(connection, doctorId, date, slotStart, slotEnd, null);
                    insertScheduleSlot(connection, doctorId, date, slotStart, slotEnd);
                    slotStart = slotEnd;
                }
                connection.commit();
                return count;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    /** Splits an existing, never-booked availability row while preserving its schedule ID for the first slot. */
    public int splitScheduleWindow(long doctorId, long scheduleId, LocalDate date, LocalTime start,
                                   LocalTime end, int slotMinutes) throws SQLException {
        int count = validateSlotCount(start, end, slotMinutes);
        if (count < 2) throw new SQLException("Choose a shorter appointment duration to split this window.");
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                String status = null;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT slot_status FROM doctor_schedule WHERE schedule_id=? AND doctor_id=? FOR UPDATE")) {
                    statement.setLong(1, scheduleId);
                    statement.setLong(2, doctorId);
                    try (ResultSet row = statement.executeQuery()) {
                        if (row.next()) status = row.getString("slot_status");
                    }
                }
                if (status == null) throw new SQLException("Select one of your schedule slots.");
                if (!"AVAILABLE".equals(status)) throw new SQLException("Only an available, unbooked schedule window can be split.");
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT 1 FROM doctor_appointment WHERE schedule_id=? LIMIT 1")) {
                    statement.setLong(1, scheduleId);
                    try (ResultSet row = statement.executeQuery()) {
                        if (row.next()) throw new SQLException("This slot has appointment history and cannot be split.");
                    }
                }

                LocalTime slotStart = start;
                for (int i = 0; i < count; i++) {
                    LocalTime slotEnd = slotStart.plusMinutes(slotMinutes);
                    ensureNoOverlap(connection, doctorId, date, slotStart, slotEnd, scheduleId);
                    slotStart = slotEnd;
                }

                LocalTime firstEnd = start.plusMinutes(slotMinutes);
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE doctor_schedule SET slot_date=?,start_time=?,end_time=? "
                                + "WHERE schedule_id=? AND doctor_id=? AND slot_status='AVAILABLE'")) {
                    statement.setDate(1, Date.valueOf(date));
                    statement.setTime(2, Time.valueOf(start));
                    statement.setTime(3, Time.valueOf(firstEnd));
                    statement.setLong(4, scheduleId);
                    statement.setLong(5, doctorId);
                    if (statement.executeUpdate() != 1) throw new SQLException("The selected slot changed. Refresh and try again.");
                }

                slotStart = firstEnd;
                for (int i = 1; i < count; i++) {
                    LocalTime slotEnd = slotStart.plusMinutes(slotMinutes);
                    insertScheduleSlot(connection, doctorId, date, slotStart, slotEnd);
                    slotStart = slotEnd;
                }
                connection.commit();
                return count;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void updateSchedule(long doctorId, long scheduleId, LocalDate date, LocalTime start,
                               LocalTime end, String status) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                String currentStatus = null;
                try (PreparedStatement check = connection.prepareStatement(
                        "SELECT slot_status FROM doctor_schedule WHERE schedule_id=? AND doctor_id=? FOR UPDATE")) {
                    check.setLong(1, scheduleId); check.setLong(2, doctorId);
                    try (ResultSet rows = check.executeQuery()) { if (rows.next()) currentStatus = rows.getString(1); }
                }
                if (currentStatus == null) throw new SQLException("Select one of your schedule slots.");
                if ("BOOKED".equals(currentStatus)) throw new SQLException("A booked slot cannot be moved or closed.");
                ensureNoOverlap(connection, doctorId, date, start, end, scheduleId);
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE doctor_schedule SET slot_date=?,start_time=?,end_time=?,slot_status=? WHERE schedule_id=? AND doctor_id=?")) {
                    update.setDate(1, Date.valueOf(date)); update.setTime(2, Time.valueOf(start));
                    update.setTime(3, Time.valueOf(end)); update.setString(4, status);
                    update.setLong(5, scheduleId); update.setLong(6, doctorId); update.executeUpdate();
                }
                connection.commit();
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    private void ensureNoOverlap(Connection connection, long doctorId, LocalDate date,
                                 LocalTime start, LocalTime end, Long exceptId) throws SQLException {
        String sql = "SELECT schedule_id FROM doctor_schedule WHERE doctor_id=? AND slot_date=? "
                + "AND start_time<? AND end_time>? "
                + (exceptId == null ? "" : "AND schedule_id<>? ") + "FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, doctorId); statement.setDate(2, Date.valueOf(date));
            statement.setTime(3, Time.valueOf(end)); statement.setTime(4, Time.valueOf(start));
            if (exceptId != null) statement.setLong(5, exceptId);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) throw new SQLException("This time overlaps another schedule for the selected day.");
            }
        }
    }

    private static int validateSlotCount(LocalTime start, LocalTime end, int slotMinutes) throws SQLException {
        if (slotMinutes <= 0 || !start.isBefore(end)) throw new SQLException("Choose an end time after the start time.");
        long windowMinutes = java.time.Duration.between(start, end).toMinutes();
        if (windowMinutes % slotMinutes != 0) {
            throw new SQLException("The available time window must divide evenly into the chosen appointment duration.");
        }
        return Math.toIntExact(windowMinutes / slotMinutes);
    }

    private static void insertScheduleSlot(Connection connection, long doctorId, LocalDate date,
                                           LocalTime start, LocalTime end) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO doctor_schedule(doctor_id,slot_date,start_time,end_time,slot_status) VALUES (?,?,?,?,'AVAILABLE')")) {
            statement.setLong(1, doctorId);
            statement.setDate(2, Date.valueOf(date));
            statement.setTime(3, Time.valueOf(start));
            statement.setTime(4, Time.valueOf(end));
            statement.executeUpdate();
        }
    }

    private List<String> strings(String sql) throws SQLException {
        List<String> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) { while (rows.next()) result.add(rows.getString(1)); }
        return result;
    }

    private static ScheduleSlot readSlot(ResultSet rows) throws SQLException {
        return new ScheduleSlot(rows.getLong("schedule_id"), rows.getLong("doctor_id"), rows.getString("full_name"),
                rows.getDate("slot_date").toLocalDate(), rows.getTime("start_time").toLocalTime(),
                rows.getTime("end_time").toLocalTime(), rows.getString("slot_status"));
    }

    private static void addLike(StringBuilder sql, List<Object> parameters, String column, String value) {
        if (value != null && !value.isBlank()) { sql.append(" AND ").append(column).append(" LIKE ?"); parameters.add("%" + value + "%"); }
    }

    private static void bind(PreparedStatement statement, List<Object> parameters) throws SQLException {
        for (int i = 0; i < parameters.size(); i++) statement.setObject(i + 1, parameters.get(i));
    }
}
