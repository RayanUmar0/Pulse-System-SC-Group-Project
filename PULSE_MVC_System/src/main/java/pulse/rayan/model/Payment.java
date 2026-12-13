package pulse.rayan.model;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import pulse.common.db.DatabaseConnection;

/** Domain class Payment (table payment). DEMO only: no real money is charged, no card numbers are stored. Rayan. */
public class Payment {

    private final long id;
    private final String description;
    private final String method;
    private final BigDecimal amount;
    private final String status;
    private final String receiptNumber;
    private final String createdAt;

    public Payment(long id, String description, String method, BigDecimal amount, String status, String receiptNumber,
                   String createdAt) {
        this.id = id;
        this.description = description;
        this.method = method;
        this.amount = amount;
        this.status = status;
        this.receiptNumber = receiptNumber;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public String getDescription() { return description; }
    public String getMethod() { return method; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public String getReceiptNumber() { return receiptNumber; }
    public String getCreatedAt() { return createdAt; }

    // ======================================================================================
    // SQL functions of this domain class (Model). Controllers call them as Payment.method(...)
    // Rayan - SQL for Make Payment (DEMO). Tables: payment, doctor_appointment, doctor_schedule, doctor_profile,
    // lab_test_record, lab_test, user_account. Only a masked wallet number and a demo reference are stored.
    // ======================================================================================

    /** Everything the patient may pay for: not-cancelled appointments and lab tests, with a "paid" flag. */
    public static List<BillItem> findBillItems(long patientId) throws SQLException {
        String appointments = "SELECT 'APPOINTMENT', a.appointment_id, "
                + "CONCAT('Appointment #', a.appointment_id, ' - Dr. ', u.full_name, ' on ', s.slot_date, ' ', TIME_FORMAT(s.start_time, '%H:%i')), "
                + "d.consultation_fee, EXISTS (SELECT 1 FROM payment p WHERE p.appointment_id = a.appointment_id AND p.payment_status = 'SUCCESS') "
                + "FROM doctor_appointment a JOIN doctor_schedule s ON s.schedule_id = a.schedule_id "
                + "JOIN user_account u ON u.user_id = s.doctor_id JOIN doctor_profile d ON d.user_id = s.doctor_id "
                + "WHERE a.patient_id = ? AND a.appointment_status <> 'CANCELLED'";
        String labTests = "SELECT 'LAB_TEST', r.record_id, "
                + "CONCAT('Lab test #', r.record_id, ' - ', t.test_name, ' on ', r.appointment_date), t.price, "
                + "EXISTS (SELECT 1 FROM payment p WHERE p.lab_record_id = r.record_id AND p.payment_status = 'SUCCESS') "
                + "FROM lab_test_record r JOIN lab_test t ON t.test_id = r.test_id "
                + "WHERE r.patient_id = ? AND r.record_status <> 'CANCELLED'";
        List<BillItem> items = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(appointments + " UNION ALL " + labTests + " ORDER BY 3")) {
            query.setLong(1, patientId);
            query.setLong(2, patientId);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    items.add(new BillItem(rows.getString(1), rows.getLong(2), rows.getString(3), rows.getBigDecimal(4), rows.getBoolean(5)));
                }
            }
        }
        return items;
    }

    /** INSERT one payment attempt (SUCCESS or FAILED). Returns the new payment id. */
    public static long insert(long patientId, BillItem item, String method, String maskedAccount, String reference,
                       BigDecimal amount, String status, String receipt) throws SQLException {
        String sql = "INSERT INTO payment (patient_id, appointment_id, lab_record_id, payment_method, account_or_mobile, "
                + "transaction_reference, amount, payment_status, receipt_number) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement insert = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            insert.setLong(1, patientId);
            if (BillItem.APPOINTMENT.equals(item.getType())) {
                insert.setLong(2, item.getTargetId());
                insert.setNull(3, java.sql.Types.BIGINT);
            } else {
                insert.setNull(2, java.sql.Types.BIGINT);
                insert.setLong(3, item.getTargetId());
            }
            insert.setString(4, method);
            insert.setString(5, maskedAccount);
            insert.setString(6, reference);
            insert.setBigDecimal(7, amount);
            insert.setString(8, status);
            insert.setString(9, receipt);
            insert.executeUpdate();
            try (ResultSet keys = insert.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    /** The patient's payment history with receipts. */
    public static List<Payment> findByPatient(long patientId) throws SQLException {
        String sql = "SELECT p.payment_id, CASE WHEN p.appointment_id IS NOT NULL THEN CONCAT('Appointment #', p.appointment_id) "
                + "ELSE CONCAT('Lab test #', p.lab_record_id) END, p.payment_method, p.amount, p.payment_status, p.receipt_number, "
                + "p.created_at FROM payment p WHERE p.patient_id = ? ORDER BY p.created_at DESC, p.payment_id DESC";
        List<Payment> payments = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, patientId);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    payments.add(new Payment(rows.getLong(1), rows.getString(2), rows.getString(3), rows.getBigDecimal(4),
                            rows.getString(5), rows.getString(6), rows.getTimestamp(7).toLocalDateTime().toString().replace('T', ' ')));
                }
            }
        }
        return payments;
    }
}
