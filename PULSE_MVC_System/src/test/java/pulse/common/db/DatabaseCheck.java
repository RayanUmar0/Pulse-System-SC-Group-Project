package pulse.common.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/** ./db-check.sh : opens a real JDBC connection and counts the rows of every PULSE table. */
public final class DatabaseCheck {
    private static final String[] TABLES = { "user_account", "location", "specialty", "test_category", "payment_method", "patient_profile",
            "doctor_profile", "laboratory", "lab_technician_profile", "lab_test", "doctor_schedule", "doctor_appointment",
            "lab_test_record", "lab_test_result", "payment", "disease", "consultation", "consultation_disease",
            "prescription", "account_change_log", "schema_migration" };

    private DatabaseCheck() { }

    public static void main(String[] args) {
        try (Connection connection = DatabaseConnection.open()) {
            for (String table : TABLES) {
                try (PreparedStatement query = connection.prepareStatement("SELECT COUNT(*) FROM " + table);
                     ResultSet rows = query.executeQuery()) {
                    rows.next();
                    System.out.printf("  %-24s %6d rows%n", table, rows.getLong(1));
                }
            }
            System.out.println("Database connection verified; all " + TABLES.length + " PULSE tables are readable.");
        } catch (Exception exception) {
            System.out.println("Database check FAILED: " + exception.getMessage());
            System.out.println("If a table is missing, run ./migrate.sh (it never deletes data).");
            System.exit(1);
        }
    }
}
