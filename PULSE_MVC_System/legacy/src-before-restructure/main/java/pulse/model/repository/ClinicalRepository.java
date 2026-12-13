package pulse.model.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import pulse.model.DatabaseConnection;
import pulse.model.entity.Domain.Consultation;

/** SQL transactions for doctor assessments and patient consultation records. */
public final class ClinicalRepository {
    public List<Consultation> appointmentsReadyForDoctor(long doctorId) throws SQLException {
        String sql = "SELECT a.appointment_id,a.patient_id,p.full_name AS patient_name,d.full_name AS doctor_name, "
                + "s.slot_date,s.start_time,s.end_time,a.appointment_type,a.appointment_status "
                + "FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id=a.schedule_id "
                + "JOIN user_account p ON p.user_id=a.patient_id JOIN user_account d ON d.user_id=s.doctor_id "
                + "WHERE s.doctor_id=? AND a.appointment_type='ONLINE' AND a.appointment_status='CONFIRMED' "
                + "AND TIMESTAMP(s.slot_date,s.start_time)<=CURRENT_TIMESTAMP "
                + "AND NOT EXISTS(SELECT 1 FROM consultation c WHERE c.appointment_id=a.appointment_id) "
                + "ORDER BY s.slot_date,s.start_time";
        List<Consultation> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, doctorId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(new Consultation(0, rows.getLong("appointment_id"), rows.getLong("patient_id"),
                        rows.getString("patient_name"), rows.getString("doctor_name"), rows.getDate("slot_date").toLocalDate(),
                        "SCHEDULED", "", "", "", "", "", "INCOMPLETE"));
            }
        }
        return result;
    }

    public void save(long doctorId, long appointmentId, String attendance, String symptoms,
                     String diagnosis, String advice, Long diseaseId, String medicine,
                     String instructions) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                long patientId;
                LocalDate date;
                try (PreparedStatement check = connection.prepareStatement(
                        "SELECT a.patient_id,s.slot_date,s.start_time,a.appointment_type,a.appointment_status "
                                + "FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id=a.schedule_id "
                                + "WHERE a.appointment_id=? AND s.doctor_id=? FOR UPDATE")) {
                    check.setLong(1, appointmentId); check.setLong(2, doctorId);
                    try (ResultSet row = check.executeQuery()) {
                        if (!row.next()) throw new SQLException("This appointment is not assigned to your account.");
                        patientId = row.getLong("patient_id"); date = row.getDate("slot_date").toLocalDate();
                        if (!"ONLINE".equals(row.getString("appointment_type"))) throw new SQLException("Only online appointments use this diagnosis screen.");
                        if (!"CONFIRMED".equals(row.getString("appointment_status"))) throw new SQLException("This appointment is no longer open for assessment.");
                        if (date.isAfter(LocalDate.now())) throw new SQLException("The appointment time has not arrived yet.");
                    }
                }
                boolean present = "PRESENT".equals(attendance);
                String status = present ? "COMPLETED" : "INCOMPLETE";
                long consultationId;
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO consultation(appointment_id,attendance_status,symptoms,diagnosis_notes,doctor_advice,consultation_status) "
                                + "VALUES (?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    insert.setLong(1, appointmentId); insert.setString(2, attendance);
                    insert.setString(3, present ? symptoms : "Patient did not join the online appointment.");
                    insert.setString(4, present ? diagnosis : ""); insert.setString(5, present ? advice : ""); insert.setString(6, status);
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Consultation ID was not returned.");
                        consultationId = keys.getLong(1);
                    }
                }
                if (present && diseaseId != null) {
                    try (PreparedStatement link = connection.prepareStatement(
                            "INSERT INTO consultation_disease(consultation_id,disease_id) VALUES (?,?)")) {
                        link.setLong(1, consultationId); link.setLong(2, diseaseId); link.executeUpdate();
                    }
                }
                if (present && !medicine.isBlank()) {
                    try (PreparedStatement prescription = connection.prepareStatement(
                            "INSERT INTO prescription(consultation_id,medicine_name,instructions) VALUES (?,?,?)")) {
                        prescription.setLong(1, consultationId); prescription.setString(2, medicine);
                        prescription.setString(3, instructions); prescription.executeUpdate();
                    }
                }
                if (present) {
                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE doctor_appointment SET appointment_status='COMPLETED' WHERE appointment_id=?")) {
                        update.setLong(1, appointmentId); update.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    public List<Consultation> patientHistory(long patientId) throws SQLException {
        String sql = consultationQuery() + " WHERE a.patient_id=? ORDER BY s.slot_date DESC";
        return query(sql, patientId);
    }

    public List<Consultation> doctorHistory(long doctorId) throws SQLException {
        String sql = consultationQuery() + " WHERE s.doctor_id=? ORDER BY s.slot_date DESC";
        return query(sql, doctorId);
    }

    private List<Consultation> query(String sql, long id) throws SQLException {
        List<Consultation> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(new Consultation(rows.getLong("consultation_id"), rows.getLong("appointment_id"),
                        rows.getLong("patient_id"), rows.getString("patient_name"), rows.getString("doctor_name"),
                        rows.getDate("slot_date").toLocalDate(), rows.getString("attendance_status"), rows.getString("symptoms"),
                        rows.getString("diagnosis_notes"), rows.getString("doctor_advice"), rows.getString("disease_names"),
                        rows.getString("prescription_text"), rows.getString("consultation_status")));
            }
        } catch (SQLException exception) {
            // Keep database/vendor SQL details out of the visible screen status.
            throw new SQLException("Unable to load consultation history. Please refresh and try again.", exception);
        }
        return result;
    }

    private String consultationQuery() {
        return "SELECT c.consultation_id,a.appointment_id,a.patient_id,p.full_name AS patient_name,d.full_name AS doctor_name, "
                + "s.slot_date,c.attendance_status,c.symptoms,c.diagnosis_notes,c.doctor_advice, "
                + "COALESCE(disease_list.disease_names,'') AS disease_names, "
                + "COALESCE(rx.medicine_name,'') AS prescription_text,c.consultation_status "
                + "FROM consultation c JOIN doctor_appointment a ON a.appointment_id=c.appointment_id "
                + "JOIN doctor_schedule s ON s.schedule_id=a.schedule_id JOIN user_account p ON p.user_id=a.patient_id "
                + "JOIN user_account d ON d.user_id=s.doctor_id "
                + "LEFT JOIN (SELECT cd.consultation_id, "
                + "GROUP_CONCAT(DISTINCT dis.disease_name ORDER BY dis.disease_name SEPARATOR ', ') AS disease_names "
                + "FROM consultation_disease cd JOIN disease dis ON dis.disease_id=cd.disease_id "
                + "GROUP BY cd.consultation_id) disease_list ON disease_list.consultation_id=c.consultation_id "
                + "LEFT JOIN prescription rx ON rx.consultation_id=c.consultation_id";
    }
}
