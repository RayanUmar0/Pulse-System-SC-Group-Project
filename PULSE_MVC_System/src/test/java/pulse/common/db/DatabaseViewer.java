package pulse.common.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * ./db-view.sh            -> every table with its row count
 * ./db-view.sh users      -> all user accounts (id, name, email, role, status) - the password hash is never shown
 * ./db-view.sh <table>    -> the newest 50 rows of one table, e.g. ./db-view.sh doctor_appointment
 * READ ONLY: it only runs SELECT, so it can never change or delete data.
 * It uses the same config/db.properties as the app, so no password is typed or printed.
 */
public final class DatabaseViewer {
    /** Only these names are accepted, so nothing typed on the command line becomes SQL. */
    private static final List<String> TABLES = Arrays.asList("user_account", "location", "specialty", "test_category",
            "payment_method", "patient_profile", "doctor_profile", "laboratory", "lab_technician_profile", "lab_test",
            "doctor_schedule", "doctor_appointment", "lab_test_record", "lab_test_result", "payment", "disease",
            "consultation", "consultation_disease", "prescription", "account_change_log", "schema_migration");
    /** Secret or huge columns are replaced by a short note. */
    private static final List<String> HIDDEN = Arrays.asList("password_hash", "file_content");

    private DatabaseViewer() { }

    public static void main(String[] args) throws Exception {
        String what = args.length == 0 ? "" : args[0].trim().toLowerCase();
        try (Connection connection = DatabaseConnection.open()) {
            if (what.isEmpty()) {
                List<String> parts = new ArrayList<>();
                for (String table : TABLES) parts.add("SELECT '" + table + "' AS table_name, COUNT(*) AS row_count FROM " + table);
                print(connection, String.join(" UNION ALL ", parts));
                System.out.println("\nShow one table:  ./db-view.sh users   or   ./db-view.sh doctor_appointment");
            } else if (what.equals("users")) {
                print(connection, "SELECT user_id, full_name, email, role, account_status, created_at "
                        + "FROM user_account ORDER BY user_id");
            } else if (TABLES.contains(what)) {
                print(connection, "SELECT * FROM " + what + " ORDER BY 1 DESC LIMIT 50");
            } else {
                System.out.println("Unknown table \"" + what + "\". Choose one of: users, " + String.join(", ", TABLES));
            }
        }
    }

    /** Runs one SELECT and prints it as a simple text table. */
    private static void print(Connection connection, String sql) throws Exception {
        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement query = connection.prepareStatement(sql); ResultSet result = query.executeQuery()) {
            ResultSetMetaData meta = result.getMetaData();
            int columns = meta.getColumnCount();
            String[] header = new String[columns];
            for (int c = 0; c < columns; c++) header[c] = meta.getColumnLabel(c + 1);
            rows.add(header);
            while (result.next()) {
                String[] row = new String[columns];
                for (int c = 0; c < columns; c++) {
                    if (HIDDEN.contains(header[c])) { row[c] = "(hidden)"; continue; }
                    String value = result.getString(c + 1);
                    value = value == null ? "NULL" : value.replace('\n', ' ');
                    row[c] = value.length() > 40 ? value.substring(0, 37) + "..." : value;
                }
                rows.add(row);
            }
        }
        int[] width = new int[rows.get(0).length];
        for (String[] row : rows) for (int c = 0; c < row.length; c++) width[c] = Math.max(width[c], row[c].length());
        for (int r = 0; r < rows.size(); r++) {
            StringBuilder line = new StringBuilder();
            for (int c = 0; c < width.length; c++) line.append(String.format("%-" + width[c] + "s  ", rows.get(r)[c]));
            System.out.println(line.toString().stripTrailing());
            if (r == 0) System.out.println("-".repeat(line.toString().stripTrailing().length()));
        }
        if (rows.size() > 2) System.out.println("(" + (rows.size() - 1) + " rows)\n");
    }
}
