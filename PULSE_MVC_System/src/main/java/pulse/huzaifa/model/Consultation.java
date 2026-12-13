package pulse.huzaifa.model;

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

/**
 * Domain class Consultation (tables consultation + consultation_disease + prescription, linked to an appointment).
 * Use cases: Online Diagnosis, consultation history (Huzaifa).
 * Also used for the doctor's appointment list: then consultationId is 0 until a consultation is saved.
 */
public class Consultation {

    private long consultationId;
    private long appointmentId;
    private LocalDate date;
    private LocalTime time;
    private String patientName;
    private String doctorName;
    private String appointmentType;
    private String appointmentStatus;
    private String attendance;      // PRESENT / ABSENT
    private String symptoms;
    private String diagnosis;
    private String advice;
    private long diseaseId;
    private String diseaseName;
    private String medicine;
    private String instructions;
    private String status;          // COMPLETED / INCOMPLETE / "" (not started)

    public long getConsultationId() { return consultationId; }
    public void setConsultationId(long consultationId) { this.consultationId = consultationId; }
    public long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(long appointmentId) { this.appointmentId = appointmentId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) { this.time = time; }
    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }
    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
    public String getAppointmentType() { return appointmentType; }
    public void setAppointmentType(String appointmentType) { this.appointmentType = appointmentType; }
    public String getAppointmentStatus() { return appointmentStatus; }
    public void setAppointmentStatus(String appointmentStatus) { this.appointmentStatus = appointmentStatus; }
    public String getAttendance() { return attendance; }
    public void setAttendance(String attendance) { this.attendance = attendance; }
    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getAdvice() { return advice; }
    public void setAdvice(String advice) { this.advice = advice; }
    public long getDiseaseId() { return diseaseId; }
    public void setDiseaseId(long diseaseId) { this.diseaseId = diseaseId; }
    public String getDiseaseName() { return diseaseName; }
    public void setDiseaseName(String diseaseName) { this.diseaseName = diseaseName; }
    public String getMedicine() { return medicine; }
    public void setMedicine(String medicine) { this.medicine = medicine; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as Consultation.method(...)
    // Huzaifa - SQL for Online Diagnosis and consultation history.
    // Tables: doctor_appointment, doctor_schedule, user_account, consultation, consultation_disease, disease, prescription.
    // ======================================================================================

    private static final String SELECT =
            "SELECT a.appointment_id, s.slot_date, s.start_time, pu.full_name AS patient_name, du.full_name AS doctor_name, "
            + "a.appointment_type, a.appointment_status, s.doctor_id, a.patient_id, "
            + "c.consultation_id, c.attendance_status, c.symptoms, c.diagnosis_notes, c.doctor_advice, c.consultation_status, "
            + "cd.disease_id, dis.disease_name, pr.medicine_name, pr.instructions "
            + "FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
            + "JOIN user_account pu ON pu.user_id = a.patient_id JOIN user_account du ON du.user_id = s.doctor_id "
            + "LEFT JOIN consultation c ON c.appointment_id = a.appointment_id "
            + "LEFT JOIN consultation_disease cd ON cd.consultation_id = c.consultation_id "
            + "LEFT JOIN disease dis ON dis.disease_id = cd.disease_id "
            + "LEFT JOIN prescription pr ON pr.consultation_id = c.consultation_id ";

    /** Online Diagnosis list: the doctor's ONLINE appointments that are not cancelled, newest first. */
    public static List<Consultation> findOnlineAppointmentsOfDoctor(long doctorId) throws SQLException {
        return list(SELECT + "WHERE s.doctor_id = ? AND a.appointment_type = 'ONLINE' AND a.appointment_status <> 'CANCELLED' "
                + "ORDER BY s.slot_date DESC, s.start_time DESC", doctorId);
    }

    /** One appointment with its consultation (if any). Also returns the doctor id for the ownership check. */
    public static Consultation findByAppointment(long appointmentId, long[] ownerIds) throws SQLException {
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(SELECT + "WHERE a.appointment_id = ?")) {
            query.setLong(1, appointmentId);
            try (ResultSet rows = query.executeQuery()) {
                if (!rows.next()) return null;
                ownerIds[0] = rows.getLong("doctor_id");
                ownerIds[1] = rows.getLong("patient_id");
                return read(rows);
            }
        }
    }

    /** History: consultations saved for a patient (patient view) ... */
    public static List<Consultation> findHistoryOfPatient(long patientId) throws SQLException {
        return list(SELECT + "WHERE a.patient_id = ? AND c.consultation_id IS NOT NULL ORDER BY s.slot_date DESC", patientId);
    }

    /** ... or recorded by a doctor (doctor view). */
    public static List<Consultation> findHistoryOfDoctor(long doctorId) throws SQLException {
        return list(SELECT + "WHERE s.doctor_id = ? AND c.consultation_id IS NOT NULL ORDER BY s.slot_date DESC", doctorId);
    }

    /**
     * Save and Complete, in ONE transaction:
     *   1. INSERT consultation, or UPDATE it when an INCOMPLETE one exists
     *   2. replace the linked disease row (consultation_disease)
     *   3. replace the prescription row (optional)
     *   4. PRESENT -> UPDATE doctor_appointment SET appointment_status = 'COMPLETED'
     */
    public static void save(Consultation consultation) throws SQLException {
        boolean present = "PRESENT".equals(consultation.getAttendance());
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                long consultationId = consultation.getConsultationId();
                if (consultationId == 0) {
                    try (PreparedStatement insert = connection.prepareStatement(
                            "INSERT INTO consultation (appointment_id, attendance_status, symptoms, diagnosis_notes, doctor_advice, consultation_status) "
                                    + "VALUES (?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                        insert.setLong(1, consultation.getAppointmentId());
                        fillDetails(insert, 2, consultation, present);
                        insert.executeUpdate();
                        try (ResultSet keys = insert.getGeneratedKeys()) {
                            keys.next();
                            consultationId = keys.getLong(1);
                        }
                    }
                } else {
                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE consultation SET attendance_status = ?, symptoms = ?, diagnosis_notes = ?, doctor_advice = ?, "
                                    + "consultation_status = ?, completed_at = CURRENT_TIMESTAMP WHERE consultation_id = ?")) {
                        fillDetails(update, 1, consultation, present);
                        update.setLong(6, consultationId);
                        update.executeUpdate();
                    }
                }
                execute(connection, "DELETE FROM consultation_disease WHERE consultation_id = ?", consultationId);
                execute(connection, "DELETE FROM prescription WHERE consultation_id = ?", consultationId);
                if (present && consultation.getDiseaseId() > 0) {
                    try (PreparedStatement link = connection.prepareStatement(
                            "INSERT INTO consultation_disease (consultation_id, disease_id) VALUES (?, ?)")) {
                        link.setLong(1, consultationId);
                        link.setLong(2, consultation.getDiseaseId());
                        link.executeUpdate();
                    }
                }
                if (present && !consultation.getMedicine().isEmpty()) {
                    try (PreparedStatement prescription = connection.prepareStatement(
                            "INSERT INTO prescription (consultation_id, medicine_name, instructions) VALUES (?, ?, ?)")) {
                        prescription.setLong(1, consultationId);
                        prescription.setString(2, consultation.getMedicine());
                        prescription.setString(3, consultation.getInstructions());
                        prescription.executeUpdate();
                    }
                }
                if (present) {
                    execute(connection, "UPDATE doctor_appointment SET appointment_status = 'COMPLETED' WHERE appointment_id = ?",
                            consultation.getAppointmentId());
                }
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private static void fillDetails(PreparedStatement statement, int start, Consultation c, boolean present) throws SQLException {
        statement.setString(start, c.getAttendance());
        statement.setString(start + 1, present ? c.getSymptoms() : "");
        statement.setString(start + 2, present ? c.getDiagnosis() : "");
        statement.setString(start + 3, present ? c.getAdvice() : "");
        statement.setString(start + 4, present ? "COMPLETED" : "INCOMPLETE");
    }

    private static void execute(Connection connection, String sql, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }

    private static List<Consultation> list(String sql, long id) throws SQLException {
        List<Consultation> items = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, id);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) items.add(read(rows));
            }
        }
        return items;
    }

    private static Consultation read(ResultSet rows) throws SQLException {
        Consultation c = new Consultation();
        c.setAppointmentId(rows.getLong("appointment_id"));
        Date date = rows.getDate("slot_date");
        Time time = rows.getTime("start_time");
        c.setDate(date.toLocalDate());
        c.setTime(time.toLocalTime());
        c.setPatientName(rows.getString("patient_name"));
        c.setDoctorName(rows.getString("doctor_name"));
        c.setAppointmentType(rows.getString("appointment_type"));
        c.setAppointmentStatus(rows.getString("appointment_status"));
        c.setConsultationId(rows.getLong("consultation_id"));
        c.setAttendance(text(rows, "attendance_status"));
        c.setSymptoms(text(rows, "symptoms"));
        c.setDiagnosis(text(rows, "diagnosis_notes"));
        c.setAdvice(text(rows, "doctor_advice"));
        c.setStatus(text(rows, "consultation_status"));
        c.setDiseaseId(rows.getLong("disease_id"));
        c.setDiseaseName(text(rows, "disease_name"));
        c.setMedicine(text(rows, "medicine_name"));
        c.setInstructions(text(rows, "instructions"));
        return c;
    }

    private static String text(ResultSet rows, String column) throws SQLException {
        String value = rows.getString(column);
        return value == null ? "" : value;
    }
}
