package pulse.model.repository;

import pulse.model.DatabaseConnection;
import pulse.model.entity.Domain.BillableItem;
import pulse.model.entity.Domain.PaymentRecord;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** SQL-backed demo payment records. This repository does not contact a real payment provider. */
public final class PaymentRepository {
    public String recordSuccess(long patientId, BillableItem item, String method,
                                String accountOrMobile, String reference) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                BigDecimal amount;
                String status;
                if ("DOCTOR".equals(item.targetType())) {
                    try (PreparedStatement check = connection.prepareStatement(
                            "SELECT d.consultation_fee,a.appointment_status FROM doctor_appointment a "
                                    + "JOIN doctor_schedule s ON s.schedule_id=a.schedule_id "
                                    + "JOIN doctor_profile d ON d.user_id=s.doctor_id "
                                    + "WHERE a.appointment_id=? AND a.patient_id=? FOR UPDATE")) {
                        check.setLong(1, item.targetId()); check.setLong(2, patientId);
                        try (ResultSet row = check.executeQuery()) {
                            if (!row.next()) throw new SQLException("Select one of your appointments.");
                            amount = row.getBigDecimal("consultation_fee"); status = row.getString("appointment_status");
                        }
                    }
                    if (!"CONFIRMED".equals(status)) throw new SQLException("Only confirmed appointments can be paid.");
                    ensureNoSuccessfulPayment(connection, "appointment_id", item.targetId());
                } else if ("LAB".equals(item.targetType())) {
                    try (PreparedStatement check = connection.prepareStatement(
                            "SELECT t.price,r.record_status FROM lab_test_record r JOIN lab_test t ON t.test_id=r.test_id "
                                    + "WHERE r.record_id=? AND r.patient_id=? FOR UPDATE")) {
                        check.setLong(1, item.targetId()); check.setLong(2, patientId);
                        try (ResultSet row = check.executeQuery()) {
                            if (!row.next()) throw new SQLException("Select one of your lab bookings.");
                            amount = row.getBigDecimal("price"); status = row.getString("record_status");
                        }
                    }
                    if (!"BOOKED".equals(status)) throw new SQLException("Only booked lab tests can be paid.");
                    ensureNoSuccessfulPayment(connection, "lab_record_id", item.targetId());
                } else throw new SQLException("Unsupported payment item.");

                String receipt = "PULSE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                String sql = "INSERT INTO payment(patient_id,appointment_id,lab_record_id,payment_method,account_or_mobile, "
                        + "transaction_reference,amount,payment_status,receipt_number) VALUES (?,?,?,?,?,?,?,'SUCCESS',?)";
                try (PreparedStatement insert = connection.prepareStatement(sql)) {
                    insert.setLong(1, patientId);
                    if ("DOCTOR".equals(item.targetType())) { insert.setLong(2, item.targetId()); insert.setNull(3, java.sql.Types.BIGINT); }
                    else { insert.setNull(2, java.sql.Types.BIGINT); insert.setLong(3, item.targetId()); }
                    insert.setString(4, method); insert.setString(5, emptyToNull(accountOrMobile));
                    insert.setString(6, emptyToNull(reference)); insert.setBigDecimal(7, amount); insert.setString(8, receipt);
                    insert.executeUpdate();
                }
                connection.commit();
                return receipt;
            } catch (SQLException exception) { connection.rollback(); throw exception; }
            finally { connection.setAutoCommit(true); }
        }
    }

    public List<PaymentRecord> history(long patientId) throws SQLException {
        String sql = "SELECT p.payment_id,CONCAT('Doctor visit · ',d.full_name) AS description,p.payment_method, "
                + "p.amount,p.payment_status,p.receipt_number,DATE_FORMAT(p.created_at,'%Y-%m-%d %H:%i') AS created_at "
                + "FROM payment p JOIN doctor_appointment a ON a.appointment_id=p.appointment_id "
                + "JOIN doctor_schedule s ON s.schedule_id=a.schedule_id JOIN user_account d ON d.user_id=s.doctor_id "
                + "WHERE p.patient_id=? UNION ALL "
                + "SELECT p.payment_id,CONCAT(t.test_name,' · ',l.lab_name),p.payment_method,p.amount,p.payment_status, "
                + "p.receipt_number,DATE_FORMAT(p.created_at,'%Y-%m-%d %H:%i') FROM payment p "
                + "JOIN lab_test_record r ON r.record_id=p.lab_record_id JOIN lab_test t ON t.test_id=r.test_id "
                + "JOIN laboratory l ON l.lab_id=t.lab_id WHERE p.patient_id=? ORDER BY created_at DESC";
        List<PaymentRecord> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, patientId); statement.setLong(2, patientId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.add(new PaymentRecord(rows.getLong("payment_id"), rows.getString("description"),
                        rows.getString("payment_method"), rows.getBigDecimal("amount"), rows.getString("payment_status"),
                        rows.getString("receipt_number"), rows.getString("created_at")));
            }
        }
        return result;
    }

    private void ensureNoSuccessfulPayment(Connection connection, String foreignKey, long targetId) throws SQLException {
        // foreignKey is selected by a fixed controller branch, never by user input.
        String sql = "SELECT payment_id FROM payment WHERE " + foreignKey + "=? AND payment_status='SUCCESS' FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, targetId);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) throw new SQLException("This booking already has a successful payment.");
            }
        }
    }

    private static String emptyToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
